package br.com.agendaexames.agendamento;

public record TipoExameResponse(TipoExame codigo, String descricao, int duracaoMinutos, boolean permiteContraste) {

    public static TipoExameResponse de(TipoExame t) {
        return new TipoExameResponse(t, t.getDescricao(), t.getDuracaoMinutos(), AgendamentoService.permiteContraste(t));
    }
}
