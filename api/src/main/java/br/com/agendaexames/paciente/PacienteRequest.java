package br.com.agendaexames.paciente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.br.CPF;

import java.time.LocalDate;

public record PacienteRequest(
        @NotBlank(message = "Informe o nome") @Size(max = 120) String nome,
        @NotBlank(message = "Informe o CPF") @CPF(message = "CPF inválido") String cpf,
        @NotNull(message = "Informe a data de nascimento") @Past(message = "A data de nascimento deve estar no passado") LocalDate dataNascimento,
        @Pattern(regexp = "^$|^\\d{10,11}$", message = "Telefone deve ter DDD + número, só dígitos") String telefone,
        @Email(message = "E-mail inválido") String email) {

    /** CPF só com dígitos (aceita "123.456.789-09" ou "12345678909"). */
    public String cpfSomenteDigitos() {
        return cpf.replaceAll("\\D", "");
    }
}
