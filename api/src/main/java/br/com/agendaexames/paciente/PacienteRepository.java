package br.com.agendaexames.paciente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    List<Paciente> findByNomeContainingIgnoreCaseOrderByNome(String nome);

    List<Paciente> findAllByOrderByNome();

    boolean existsByCpf(String cpf);
}
