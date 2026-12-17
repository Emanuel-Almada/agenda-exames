package br.com.agendaexames.agendamento;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

@RestController
public class AgendamentoController {

    private final AgendamentoService service;

    public AgendamentoController(AgendamentoService service) {
        this.service = service;
    }

    @GetMapping("/tipos-exame")
    public List<TipoExameResponse> tiposDeExame() {
        return Arrays.stream(TipoExame.values()).map(TipoExameResponse::de).toList();
    }

    @GetMapping("/agendamentos")
    public List<AgendamentoResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) StatusAgendamento status,
            @RequestParam(required = false) Long pacienteId) {
        return service.listar(data, status, pacienteId);
    }

    @GetMapping("/agendamentos/horarios-disponiveis")
    public List<LocalTime> horariosDisponiveis(
            @RequestParam TipoExame tipoExame,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.horariosDisponiveis(tipoExame, data);
    }

    @GetMapping("/agendamentos/{id}")
    public AgendamentoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping("/agendamentos")
    public ResponseEntity<AgendamentoResponse> agendar(@RequestBody @Valid AgendamentoRequest dados) {
        AgendamentoResponse criado = service.agendar(dados);
        var uri = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/agendamentos/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(uri).body(criado);
    }

    @PatchMapping("/agendamentos/{id}/confirmar")
    public AgendamentoResponse confirmar(@PathVariable Long id) {
        return service.confirmar(id);
    }

    @PatchMapping("/agendamentos/{id}/realizar")
    public AgendamentoResponse realizar(@PathVariable Long id) {
        return service.marcarComoRealizado(id);
    }

    @PatchMapping("/agendamentos/{id}/cancelar")
    public AgendamentoResponse cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }
}
