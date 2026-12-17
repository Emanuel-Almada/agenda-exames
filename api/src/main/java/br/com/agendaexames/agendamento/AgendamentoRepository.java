package br.com.agendaexames.agendamento;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    /* @EntityGraph carrega o paciente na mesma consulta (evita o problema "N+1"). */

    @EntityGraph(attributePaths = "paciente")
    List<Agendamento> findAllByOrderByDataHora();

    @EntityGraph(attributePaths = "paciente")
    List<Agendamento> findByDataHoraGreaterThanEqualAndDataHoraLessThanOrderByDataHora(
            LocalDateTime inicio, LocalDateTime fim);

    @EntityGraph(attributePaths = "paciente")
    List<Agendamento> findByPacienteIdOrderByDataHoraDesc(Long pacienteId);

    /** Exames do mesmo tipo (mesmo equipamento) que começam dentro de uma janela de tempo. */
    List<Agendamento> findByTipoExameAndStatusNotAndDataHoraBetween(
            TipoExame tipoExame, StatusAgendamento status, LocalDateTime de, LocalDateTime ate);

    /** Exames do mesmo paciente que começam dentro de uma janela de tempo. */
    List<Agendamento> findByPacienteIdAndStatusNotAndDataHoraBetween(
            Long pacienteId, StatusAgendamento status, LocalDateTime de, LocalDateTime ate);

    boolean existsByPacienteId(Long pacienteId);
}
