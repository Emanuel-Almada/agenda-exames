package br.com.agendaexames.erro;

/** E-mail ou senha errados no login: vira resposta HTTP 401. */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("E-mail ou senha inválidos.");
    }
}
