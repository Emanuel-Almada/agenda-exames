package br.com.agendaexames.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração: sobem a aplicação inteira (com banco H2 em memória)
 * e fazem requisições HTTP de verdade, passando pela segurança JWT.
 */
@SpringBootTest(properties = "app.dados-exemplo=false")
@AutoConfigureMockMvc
class ApiIntegracaoTest {

    @Autowired
    private MockMvc mvc;

    private String login(String email, String senha) throws Exception {
        String resposta = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "senha": "%s"}""".formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(resposta, "$.token");
    }

    private Integer cadastrarPaciente(String token, String nome, String cpf) throws Exception {
        String resposta = mvc.perform(post("/pacientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "%s", "cpf": "%s", "dataNascimento": "1990-05-10", "telefone": "99991234567"}"""
                                .formatted(nome, cpf)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }

    private static LocalDate proximaSegunda() {
        return LocalDate.now().plusDays(2).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    @Test
    @DisplayName("Sem token a API responde 401")
    void semToken() throws Exception {
        mvc.perform(get("/pacientes")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login com senha errada responde 401")
    void loginInvalido() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@clinica.dev", "senha": "errada"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
    }

    @Test
    @DisplayName("Login correto devolve token e papel")
    void loginValido() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@clinica.dev", "senha": "admin123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.papel").value("ADMIN"));
    }

    @Test
    @DisplayName("CPF inválido responde 400 com o campo com erro")
    void cpfInvalido() throws Exception {
        String token = login("recepcao@clinica.dev", "recepcao123");
        mvc.perform(post("/pacientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Teste", "cpf": "11111111111", "dataNascimento": "1990-05-10"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("cpf"));
    }

    @Test
    @DisplayName("CPF repetido responde 422")
    void cpfRepetido() throws Exception {
        String token = login("recepcao@clinica.dev", "recepcao123");
        cadastrarPaciente(token, "Carlos Lima", "99603082430");
        mvc.perform(post("/pacientes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Outro", "cpf": "996.030.824-30", "dataNascimento": "1990-05-10"}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Já existe um paciente com este CPF."));
    }

    @Test
    @DisplayName("Fluxo completo: agendar, bloquear conflito, confirmar e cancelar")
    void fluxoDeAgendamento() throws Exception {
        String token = login("recepcao@clinica.dev", "recepcao123");
        Integer pacienteId = cadastrarPaciente(token, "Beatriz Costa", "62819482112");
        String quando = proximaSegunda().atTime(9, 0).toString();

        String criado = mvc.perform(post("/agendamentos")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pacienteId": %d, "tipoExame": "RESSONANCIA_MAGNETICA", "dataHora": "%s", "comContraste": true}"""
                                .formatted(pacienteId, quando)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AGENDADO"))
                .andExpect(jsonPath("$.pacienteNome").value("Beatriz Costa"))
                .andReturn().getResponse().getContentAsString();
        Integer agendamentoId = JsonPath.read(criado, "$.id");

        // Mesmo equipamento, horário sobreposto → 422
        mvc.perform(post("/agendamentos")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pacienteId": %d, "tipoExame": "RESSONANCIA_MAGNETICA", "dataHora": "%s"}"""
                                .formatted(pacienteId, proximaSegunda().atTime(9, 30))))
                .andExpect(status().isUnprocessableContent());

        // O horário das 09:00 some da lista de disponíveis
        mvc.perform(get("/agendamentos/horarios-disponiveis")
                        .header("Authorization", token)
                        .param("tipoExame", "RESSONANCIA_MAGNETICA")
                        .param("data", proximaSegunda().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@ == '09:00:00')]").isEmpty());

        mvc.perform(patch("/agendamentos/{id}/confirmar", agendamentoId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));

        mvc.perform(patch("/agendamentos/{id}/cancelar", agendamentoId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
    }

    @Test
    @DisplayName("Só ADMIN pode excluir paciente")
    void exclusaoSoParaAdmin() throws Exception {
        String recepcao = login("recepcao@clinica.dev", "recepcao123");
        String admin = login("admin@clinica.dev", "admin123");
        Integer id = cadastrarPaciente(recepcao, "Pedro Alves", "99351819019");

        mvc.perform(delete("/pacientes/{id}", id).header("Authorization", recepcao))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/pacientes/{id}", id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/pacientes/{id}", id).header("Authorization", admin))
                .andExpect(status().isNotFound());
    }
}
