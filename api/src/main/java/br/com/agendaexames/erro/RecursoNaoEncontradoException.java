package br.com.agendaexames.erro;

/** Registro não encontrado: vira resposta HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
