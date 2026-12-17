package br.com.agendaexames.erro;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Transforma exceções em respostas JSON padronizadas, para o front-end
 * sempre receber o mesmo formato de erro.
 */
@RestControllerAdvice
public class TratadorDeErros {

    public record CampoInvalido(String campo, String mensagem) {
    }

    public record RespostaDeErro(int status, String erro, String mensagem,
                                 List<CampoInvalido> campos, LocalDateTime momento) {

        static RespostaDeErro de(HttpStatus status, String mensagem, List<CampoInvalido> campos) {
            return new RespostaDeErro(status.value(), status.getReasonPhrase(), mensagem, campos, LocalDateTime.now());
        }
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<RespostaDeErro> naoEncontrado(RecursoNaoEncontradoException ex) {
        return resposta(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<RespostaDeErro> regraDeNegocio(RegraDeNegocioException ex) {
        return resposta(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), List.of());
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<RespostaDeErro> credenciaisInvalidas(CredenciaisInvalidasException ex) {
        return resposta(HttpStatus.UNAUTHORIZED, ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespostaDeErro> validacao(MethodArgumentNotValidException ex) {
        List<CampoInvalido> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new CampoInvalido(e.getField(), e.getDefaultMessage()))
                .toList();
        return resposta(HttpStatus.BAD_REQUEST, "Há campos inválidos na requisição.", campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespostaDeErro> jsonInvalido(HttpMessageNotReadableException ex) {
        return resposta(HttpStatus.BAD_REQUEST,
                "O corpo da requisição não é um JSON válido ou tem valores em formato errado.", List.of());
    }

    private ResponseEntity<RespostaDeErro> resposta(HttpStatus status, String mensagem, List<CampoInvalido> campos) {
        return ResponseEntity.status(status).body(RespostaDeErro.de(status, mensagem, campos));
    }
}
