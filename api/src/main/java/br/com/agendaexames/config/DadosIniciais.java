package br.com.agendaexames.config;

import br.com.agendaexames.agendamento.Agendamento;
import br.com.agendaexames.agendamento.AgendamentoRepository;
import br.com.agendaexames.agendamento.TipoExame;
import br.com.agendaexames.paciente.Paciente;
import br.com.agendaexames.paciente.PacienteRepository;
import br.com.agendaexames.usuario.Papel;
import br.com.agendaexames.usuario.Usuario;
import br.com.agendaexames.usuario.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Cria os usuários de teste e, se app.dados-exemplo=true, alguns pacientes e exames
 * para a tela já abrir com conteúdo.
 */
@Component
public class DadosIniciais implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final AgendamentoRepository agendamentos;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String adminEmail;
    private final String adminSenha;
    private final boolean dadosExemplo;

    public DadosIniciais(UsuarioRepository usuarios, PacienteRepository pacientes,
                         AgendamentoRepository agendamentos, PasswordEncoder passwordEncoder, Clock clock,
                         @Value("${app.admin.email}") String adminEmail,
                         @Value("${app.admin.senha}") String adminSenha,
                         @Value("${app.dados-exemplo:true}") boolean dadosExemplo) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.agendamentos = agendamentos;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.adminEmail = adminEmail;
        this.adminSenha = adminSenha;
        this.dadosExemplo = dadosExemplo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        criarUsuario("Administrador", adminEmail, adminSenha, Papel.ADMIN);
        criarUsuario("Recepção", "recepcao@clinica.dev", "recepcao123", Papel.RECEPCAO);

        if (!dadosExemplo || pacientes.count() > 0) {
            return;
        }
        Paciente maria = pacientes.save(new Paciente("Maria da Silva", "52601815906", LocalDate.of(1985, 3, 12), "99991234567", "maria@exemplo.com"));
        Paciente joao = pacientes.save(new Paciente("João Pereira", "08301661305", LocalDate.of(1972, 11, 4), "99998765432", null));
        Paciente ana = pacientes.save(new Paciente("Ana Souza", "18609139034", LocalDate.of(1990, 7, 25), null, "ana@exemplo.com"));

        LocalDate dia = proximoDiaUtil(LocalDate.now(clock).plusDays(1));
        agendamentos.save(new Agendamento(maria, TipoExame.RESSONANCIA_MAGNETICA, dia.atTime(LocalTime.of(8, 0)), true, "Paciente com claustrofobia leve"));
        agendamentos.save(new Agendamento(joao, TipoExame.TOMOGRAFIA, dia.atTime(LocalTime.of(9, 30)), false, null));
        agendamentos.save(new Agendamento(ana, TipoExame.ULTRASSONOGRAFIA, dia.atTime(LocalTime.of(10, 0)), false, "Jejum de 8 horas"));
        agendamentos.save(new Agendamento(joao, TipoExame.RAIO_X, dia.plusDays(1).atTime(LocalTime.of(14, 15)), false, null));
    }

    private void criarUsuario(String nome, String email, String senha, Papel papel) {
        if (!usuarios.existsByEmailIgnoreCase(email)) {
            usuarios.save(new Usuario(nome, email, passwordEncoder.encode(senha), papel));
        }
    }

    private static LocalDate proximoDiaUtil(LocalDate data) {
        while (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY) {
            data = data.plusDays(1);
        }
        return data;
    }
}
