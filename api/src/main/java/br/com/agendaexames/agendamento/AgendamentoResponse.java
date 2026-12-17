package br.com.agendaexames.agendamento;

import java.time.LocalDateTime;

public record AgendamentoResponse(
        Long id,
        Long pacienteId,
        String pacienteNome,
        TipoExame tipoExame,
        String tipoExameDescricao,
        LocalDateTime dataHora,
        LocalDateTime dataHoraFim,
        StatusAgendamento status,
        boolean comContraste,
        String observacoes) {

    public static AgendamentoResponse de(Agendamento a) {
        return new AgendamentoResponse(a.getId(), a.getPaciente().getId(), a.getPaciente().getNome(),
                a.getTipoExame(), a.getTipoExame().getDescricao(), a.getDataHora(), a.getDataHoraFim(),
                a.getStatus(), a.isComContraste(), a.getObservacoes());
    }
}
