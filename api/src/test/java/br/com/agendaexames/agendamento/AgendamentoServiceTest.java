package br.com.agendaexames.agendamento;

import br.com.agendaexames.erro.RecursoNaoEncontradoException;
import br.com.agendaexames.erro.RegraDeNegocioException;
import br.com.agendaexames.paciente.Paciente;
import br.com.agendaexames.paciente.PacienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de agendamento, sem banco de dados (os repositórios são "mocks").
 * O relógio é fixo em segunda-feira, 14/12/2026, 08:00, para os testes darem sempre o mesmo resultado.
 */
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 14, 8, 0);
    private static final LocalDate TERCA = LocalDate.of(2026, 12, 15);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 12, 20);

    @Mock
    private AgendamentoRepository agendamentos;
    @Mock
    private PacienteRepository pacientes;

    private AgendamentoService service;
    private Paciente maria;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(AGORA.atZone(SP).toInstant(), SP);
        service = new AgendamentoService(agendamentos, pacientes, relogio);
        maria = new Paciente("Maria", "52601815906", LocalDate.of(1985, 3, 12), null, null);
        ReflectionTestUtils.setField(maria, "id", 1L);
        lenient().when(pacientes.findById(1L)).thenReturn(Optional.of(maria));
        lenient().when(agendamentos.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private AgendamentoRequest pedido(TipoExame tipo, LocalDateTime quando, boolean contraste) {
        return new AgendamentoRequest(1L, tipo, quando, contraste, null);
    }

    @Test
    @DisplayName("Agenda um exame válido")
    void agendaExameValido() {
        AgendamentoResponse r = service.agendar(pedido(TipoExame.TOMOGRAFIA, TERCA.atTime(10, 0), true));

        assertThat(r.status()).isEqualTo(StatusAgendamento.AGENDADO);
        assertThat(r.dataHoraFim()).isEqualTo(TERCA.atTime(10, 30));
        assertThat(r.pacienteNome()).isEqualTo("Maria");
        verify(agendamentos).save(any());
    }

    @Test
    @DisplayName("Paciente inexistente gera erro 404")
    void pacienteInexistente() {
        when(pacientes.findById(99L)).thenReturn(Optional.empty());
        var dados = new AgendamentoRequest(99L, TipoExame.RAIO_X, TERCA.atTime(10, 0), false, null);

        assertThatThrownBy(() -> service.agendar(dados)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("Recusa domingo")
    void recusaDomingo() {
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, DOMINGO.atTime(10, 0), false)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("domingo");
    }

    @Test
    @DisplayName("Recusa exame antes das 07:00 ou que termina depois das 19:00")
    void recusaForaDoHorario() {
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, TERCA.atTime(6, 45), false)))
                .isInstanceOf(RegraDeNegocioException.class);
        // Ressonância às 18:30 terminaria às 19:15
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RESSONANCIA_MAGNETICA, TERCA.atTime(18, 30), false)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("Recusa horário fora do intervalo de 15 minutos")
    void recusaMinutoQuebrado() {
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, TERCA.atTime(10, 10), false)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("15 em 15");
    }

    @Test
    @DisplayName("Recusa agendamento com menos de 1 hora de antecedência")
    void recusaSemAntecedencia() {
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, AGORA.plusMinutes(30), false)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("antecedência");
    }

    @Test
    @DisplayName("Recusa contraste em raio-X")
    void recusaContrasteEmRaioX() {
        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, TERCA.atTime(10, 0), true)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("contraste");
    }

    @Test
    @DisplayName("Recusa quando o equipamento já está ocupado")
    void recusaEquipamentoOcupado() {
        Paciente joao = new Paciente("João", "08301661305", LocalDate.of(1972, 11, 4), null, null);
        Agendamento existente = new Agendamento(joao, TipoExame.RESSONANCIA_MAGNETICA, TERCA.atTime(9, 45), false, null);
        when(agendamentos.findByTipoExameAndStatusNotAndDataHoraBetween(
                eq(TipoExame.RESSONANCIA_MAGNETICA), eq(StatusAgendamento.CANCELADO), any(), any()))
                .thenReturn(List.of(existente)); // 09:45 às 10:30

        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RESSONANCIA_MAGNETICA, TERCA.atTime(10, 0), false)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Escolha outro horário");
        verify(agendamentos, never()).save(any());
    }

    @Test
    @DisplayName("Recusa quando o paciente já tem outro exame no mesmo horário")
    void recusaPacienteOcupado() {
        Agendamento outroExame = new Agendamento(maria, TipoExame.ULTRASSONOGRAFIA, TERCA.atTime(10, 0), false, null);
        when(agendamentos.findByPacienteIdAndStatusNotAndDataHoraBetween(
                eq(1L), eq(StatusAgendamento.CANCELADO), any(), any()))
                .thenReturn(List.of(outroExame));

        assertThatThrownBy(() -> service.agendar(pedido(TipoExame.RAIO_X, TERCA.atTime(10, 15), false)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("paciente");
    }

    @Test
    @DisplayName("Horários disponíveis não incluem os ocupados e respeitam o fechamento")
    void horariosDisponiveis() {
        Agendamento existente = new Agendamento(maria, TipoExame.TOMOGRAFIA, TERCA.atTime(8, 0), false, null);
        when(agendamentos.findByTipoExameAndStatusNotAndDataHoraBetween(
                eq(TipoExame.TOMOGRAFIA), eq(StatusAgendamento.CANCELADO), any(), any()))
                .thenReturn(List.of(existente)); // 08:00 às 08:30

        List<LocalTime> livres = service.horariosDisponiveis(TipoExame.TOMOGRAFIA, TERCA);

        assertThat(livres).startsWith(LocalTime.of(7, 0), LocalTime.of(7, 15), LocalTime.of(7, 30), LocalTime.of(8, 30));
        assertThat(livres).doesNotContain(LocalTime.of(7, 45), LocalTime.of(8, 0), LocalTime.of(8, 15));
        assertThat(livres).last().isEqualTo(LocalTime.of(18, 30)); // 18:30 + 30 min = 19:00
    }

    @Test
    @DisplayName("Domingo não tem horários disponíveis")
    void domingoSemHorarios() {
        assertThat(service.horariosDisponiveis(TipoExame.RAIO_X, DOMINGO)).isEmpty();
    }
}
