package br.com.agendaexames.agendamento;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AgendamentoRequest(
        @NotNull(message = "Informe o paciente") Long pacienteId,
        @NotNull(message = "Informe o tipo de exame") TipoExame tipoExame,
        @NotNull(message = "Informe a data e hora") @Future(message = "A data e hora devem estar no futuro") LocalDateTime dataHora,
        Boolean comContraste,
        @Size(max = 500, message = "Observações com no máximo 500 caracteres") String observacoes) {

    /** Se o campo não vier no JSON, considera "sem contraste". */
    public boolean usaContraste() {
        return Boolean.TRUE.equals(comContraste);
    }
}
