package br.com.agendaexames.paciente;

import br.com.agendaexames.agendamento.AgendamentoRepository;
import br.com.agendaexames.erro.RecursoNaoEncontradoException;
import br.com.agendaexames.erro.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PacienteService {

    private final PacienteRepository pacientes;
    private final AgendamentoRepository agendamentos;

    public PacienteService(PacienteRepository pacientes, AgendamentoRepository agendamentos) {
        this.pacientes = pacientes;
        this.agendamentos = agendamentos;
    }

    @Transactional(readOnly = true)
    public List<PacienteResponse> listar(String busca) {
        List<Paciente> lista = (busca == null || busca.isBlank())
                ? pacientes.findAllByOrderByNome()
                : pacientes.findByNomeContainingIgnoreCaseOrderByNome(busca.trim());
        return lista.stream().map(PacienteResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PacienteResponse buscar(Long id) {
        return PacienteResponse.de(encontrar(id));
    }

    @Transactional
    public PacienteResponse cadastrar(PacienteRequest dados) {
        String cpf = dados.cpfSomenteDigitos();
        if (pacientes.existsByCpf(cpf)) {
            throw new RegraDeNegocioException("Já existe um paciente com este CPF.");
        }
        Paciente paciente = new Paciente(dados.nome().trim(), cpf, dados.dataNascimento(),
                vazioParaNulo(dados.telefone()), vazioParaNulo(dados.email()));
        return PacienteResponse.de(pacientes.save(paciente));
    }

    @Transactional
    public PacienteResponse atualizar(Long id, PacienteRequest dados) {
        Paciente paciente = encontrar(id);
        if (!paciente.getCpf().equals(dados.cpfSomenteDigitos())) {
            throw new RegraDeNegocioException("O CPF não pode ser alterado.");
        }
        paciente.atualizar(dados.nome().trim(), dados.dataNascimento(),
                vazioParaNulo(dados.telefone()), vazioParaNulo(dados.email()));
        return PacienteResponse.de(paciente);
    }

    @Transactional
    public void excluir(Long id) {
        Paciente paciente = encontrar(id);
        if (agendamentos.existsByPacienteId(id)) {
            throw new RegraDeNegocioException("Não é possível excluir um paciente que tem exames agendados.");
        }
        pacientes.delete(paciente);
    }

    Paciente encontrar(Long id) {
        return pacientes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente " + id + " não encontrado."));
    }

    private static String vazioParaNulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
