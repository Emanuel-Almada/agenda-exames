package br.com.agendaexames.agendamento;

import br.com.agendaexames.erro.RecursoNaoEncontradoException;
import br.com.agendaexames.erro.RegraDeNegocioException;
import br.com.agendaexames.paciente.Paciente;
import br.com.agendaexames.paciente.PacienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Regras de agendamento:
 * 1. A clínica funciona de segunda a sábado, das 07:00 às 19:00 (o exame precisa terminar até 19:00).
 * 2. Os horários começam de 15 em 15 minutos (07:00, 07:15, 07:30...).
 * 3. Cada tipo de exame tem um equipamento: dois exames do mesmo tipo não podem se sobrepor.
 * 4. O mesmo paciente não pode ter dois exames ao mesmo tempo.
 * 5. Contraste só existe em ressonância e tomografia.
 * 6. Só se agenda com pelo menos 1 hora de antecedência.
 */
@Service
public class AgendamentoService {

    static final LocalTime ABERTURA = LocalTime.of(7, 0);
    static final LocalTime FECHAMENTO = LocalTime.of(19, 0);
    static final int INTERVALO_MINUTOS = 15;
    static final int ANTECEDENCIA_MINIMA_MINUTOS = 60;

    private final AgendamentoRepository agendamentos;
    private final PacienteRepository pacientes;
    private final Clock clock;

    public AgendamentoService(AgendamentoRepository agendamentos, PacienteRepository pacientes, Clock clock) {
        this.agendamentos = agendamentos;
        this.pacientes = pacientes;
        this.clock = clock;
    }

    static boolean permiteContraste(TipoExame tipo) {
        return tipo == TipoExame.RESSONANCIA_MAGNETICA || tipo == TipoExame.TOMOGRAFIA;
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listar(LocalDate data, StatusAgendamento status, Long pacienteId) {
        List<Agendamento> lista;
        if (pacienteId != null) {
            lista = agendamentos.findByPacienteIdOrderByDataHoraDesc(pacienteId);
        } else if (data != null) {
            lista = agendamentos.findByDataHoraGreaterThanEqualAndDataHoraLessThanOrderByDataHora(
                    data.atStartOfDay(), data.plusDays(1).atStartOfDay());
        } else {
            lista = agendamentos.findAllByOrderByDataHora();
        }
        return lista.stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> data == null || a.getDataHora().toLocalDate().equals(data))
                .map(AgendamentoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public AgendamentoResponse buscar(Long id) {
        return AgendamentoResponse.de(encontrar(id));
    }

    @Transactional
    public AgendamentoResponse agendar(AgendamentoRequest dados) {
        Paciente paciente = pacientes.findById(dados.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente " + dados.pacienteId() + " não encontrado."));
        TipoExame tipo = dados.tipoExame();
        LocalDateTime inicio = dados.dataHora().withSecond(0).withNano(0);
        LocalDateTime fim = inicio.plusMinutes(tipo.getDuracaoMinutos());

        validarAntecedencia(inicio);
        validarHorarioDeFuncionamento(inicio, fim);
        if (dados.usaContraste() && !permiteContraste(tipo)) {
            throw new RegraDeNegocioException(tipo.getDescricao() + " não é feito com contraste.");
        }
        if (equipamentoOcupado(tipo, inicio, fim)) {
            throw new RegraDeNegocioException("Já existe um exame de " + tipo.getDescricao().toLowerCase()
                    + " neste horário. Escolha outro horário.");
        }
        if (pacienteOcupado(paciente.getId(), inicio, fim)) {
            throw new RegraDeNegocioException("O paciente já tem outro exame neste horário.");
        }

        String observacoes = dados.observacoes() == null || dados.observacoes().isBlank() ? null : dados.observacoes().trim();
        Agendamento novo = new Agendamento(paciente, tipo, inicio, dados.usaContraste(), observacoes);
        return AgendamentoResponse.de(agendamentos.save(novo));
    }

    @Transactional
    public AgendamentoResponse confirmar(Long id) {
        Agendamento a = encontrar(id);
        a.confirmar();
        return AgendamentoResponse.de(a);
    }

    @Transactional
    public AgendamentoResponse marcarComoRealizado(Long id) {
        Agendamento a = encontrar(id);
        a.marcarComoRealizado();
        return AgendamentoResponse.de(a);
    }

    @Transactional
    public AgendamentoResponse cancelar(Long id) {
        Agendamento a = encontrar(id);
        a.cancelar();
        return AgendamentoResponse.de(a);
    }

    /** Lista os horários livres de um tipo de exame num dia (útil para a tela de agendamento). */
    @Transactional(readOnly = true)
    public List<LocalTime> horariosDisponiveis(TipoExame tipo, LocalDate data) {
        List<LocalTime> livres = new ArrayList<>();
        if (data.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return livres;
        }
        LocalDateTime limite = LocalDateTime.now(clock).plusMinutes(ANTECEDENCIA_MINIMA_MINUTOS);
        List<Agendamento> doDia = agendamentos.findByTipoExameAndStatusNotAndDataHoraBetween(
                tipo, StatusAgendamento.CANCELADO, data.atStartOfDay(), data.plusDays(1).atStartOfDay());
        for (LocalTime h = ABERTURA; !h.plusMinutes(tipo.getDuracaoMinutos()).isAfter(FECHAMENTO);
             h = h.plusMinutes(INTERVALO_MINUTOS)) {
            LocalDateTime inicio = data.atTime(h);
            LocalDateTime fim = inicio.plusMinutes(tipo.getDuracaoMinutos());
            boolean ocupado = doDia.stream().anyMatch(a -> a.conflitaCom(inicio, fim));
            if (!ocupado && !inicio.isBefore(limite)) {
                livres.add(h);
            }
        }
        return livres;
    }

    private void validarAntecedencia(LocalDateTime inicio) {
        LocalDateTime limite = LocalDateTime.now(clock).plusMinutes(ANTECEDENCIA_MINIMA_MINUTOS);
        if (inicio.isBefore(limite)) {
            throw new RegraDeNegocioException("O exame precisa ser agendado com pelo menos 1 hora de antecedência.");
        }
    }

    private void validarHorarioDeFuncionamento(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new RegraDeNegocioException("A clínica não funciona aos domingos.");
        }
        if (inicio.toLocalTime().isBefore(ABERTURA) || fim.toLocalTime().isAfter(FECHAMENTO)
                || !fim.toLocalDate().equals(inicio.toLocalDate())) {
            throw new RegraDeNegocioException("O exame precisa começar a partir das 07:00 e terminar até as 19:00.");
        }
        if (inicio.getMinute() % INTERVALO_MINUTOS != 0) {
            throw new RegraDeNegocioException("Os horários são de 15 em 15 minutos (ex.: 08:00, 08:15, 08:30).");
        }
    }

    private boolean equipamentoOcupado(TipoExame tipo, LocalDateTime inicio, LocalDateTime fim) {
        // Busca exames que começam até DURACAO_MAXIMA antes do início, pois eles ainda podem estar em andamento.
        return agendamentos.findByTipoExameAndStatusNotAndDataHoraBetween(tipo, StatusAgendamento.CANCELADO,
                        inicio.minusMinutes(TipoExame.DURACAO_MAXIMA_MINUTOS), fim)
                .stream().anyMatch(a -> a.conflitaCom(inicio, fim));
    }

    private boolean pacienteOcupado(Long pacienteId, LocalDateTime inicio, LocalDateTime fim) {
        return agendamentos.findByPacienteIdAndStatusNotAndDataHoraBetween(pacienteId, StatusAgendamento.CANCELADO,
                        inicio.minusMinutes(TipoExame.DURACAO_MAXIMA_MINUTOS), fim)
                .stream().anyMatch(a -> a.conflitaCom(inicio, fim));
    }

    private Agendamento encontrar(Long id) {
        return agendamentos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado."));
    }
}
