package br.com.agendaexames.agendamento;

import br.com.agendaexames.erro.RegraDeNegocioException;
import br.com.agendaexames.paciente.Paciente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testes da entidade Agendamento: mudanças de status e cálculo de conflito de horário. */
class AgendamentoTest {

    private static final LocalDateTime OITO_HORAS = LocalDateTime.of(2026, 12, 15, 8, 0);

    private Agendamento ressonanciaAs8() {
        Paciente p = new Paciente("Maria", "52601815906", LocalDate.of(1985, 3, 12), null, null);
        return new Agendamento(p, TipoExame.RESSONANCIA_MAGNETICA, OITO_HORAS, false, null);
    }

    @Test
    @DisplayName("Novo agendamento começa com status AGENDADO e termina após a duração do exame")
    void novoAgendamento() {
        Agendamento a = ressonanciaAs8();
        assertThat(a.getStatus()).isEqualTo(StatusAgendamento.AGENDADO);
        assertThat(a.getDataHoraFim()).isEqualTo(OITO_HORAS.plusMinutes(45));
    }

    @Test
    @DisplayName("Fluxo normal: agendado → confirmado → realizado")
    void fluxoNormal() {
        Agendamento a = ressonanciaAs8();
        a.confirmar();
        assertThat(a.getStatus()).isEqualTo(StatusAgendamento.CONFIRMADO);
        a.marcarComoRealizado();
        assertThat(a.getStatus()).isEqualTo(StatusAgendamento.REALIZADO);
    }

    @Test
    @DisplayName("Não cancela exame já realizado nem cancela duas vezes")
    void regrasDeCancelamento() {
        Agendamento realizado = ressonanciaAs8();
        realizado.marcarComoRealizado();
        assertThatThrownBy(realizado::cancelar).isInstanceOf(RegraDeNegocioException.class);

        Agendamento cancelado = ressonanciaAs8();
        cancelado.cancelar();
        assertThatThrownBy(cancelado::cancelar).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(cancelado::confirmar).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("Conflito: horários que se sobrepõem conflitam; horários encostados não")
    void conflitoDeHorario() {
        Agendamento a = ressonanciaAs8(); // 08:00 às 08:45
        assertThat(a.conflitaCom(OITO_HORAS.plusMinutes(30), OITO_HORAS.plusMinutes(60))).isTrue();
        assertThat(a.conflitaCom(OITO_HORAS.minusMinutes(15), OITO_HORAS.plusMinutes(15))).isTrue();
        assertThat(a.conflitaCom(OITO_HORAS.plusMinutes(45), OITO_HORAS.plusMinutes(90))).isFalse();
        assertThat(a.conflitaCom(OITO_HORAS.minusMinutes(30), OITO_HORAS)).isFalse();
    }

    @Test
    @DisplayName("Exame cancelado libera o horário")
    void canceladoNaoConflita() {
        Agendamento a = ressonanciaAs8();
        a.cancelar();
        assertThat(a.conflitaCom(OITO_HORAS, OITO_HORAS.plusMinutes(45))).isFalse();
    }
}
