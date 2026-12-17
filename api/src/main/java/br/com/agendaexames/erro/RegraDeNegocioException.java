package br.com.agendaexames.erro;

/** Erro de regra de negócio: vira resposta HTTP 422 (Unprocessable Entity). */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
