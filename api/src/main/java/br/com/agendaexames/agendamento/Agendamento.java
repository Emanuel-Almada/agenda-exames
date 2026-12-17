package br.com.agendaexames.agendamento;

import br.com.agendaexames.erro.RegraDeNegocioException;
import br.com.agendaexames.paciente.Paciente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "agendamentos")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoExame tipoExame;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAgendamento status;

    @Column(nullable = false)
    private boolean comContraste;

    @Column(length = 500)
    private String observacoes;

    protected Agendamento() {
        // exigido pelo JPA
    }

    public Agendamento(Paciente paciente, TipoExame tipoExame, LocalDateTime dataHora,
                       boolean comContraste, String observacoes) {
        this.paciente = paciente;
        this.tipoExame = tipoExame;
        this.dataHora = dataHora;
        this.comContraste = comContraste;
        this.observacoes = observacoes;
        this.status = StatusAgendamento.AGENDADO;
    }

    public LocalDateTime getDataHoraFim() {
        return dataHora.plusMinutes(tipoExame.getDuracaoMinutos());
    }

    /** Diz se este agendamento ocupa algum minuto do intervalo [inicio, fim). */
    public boolean conflitaCom(LocalDateTime inicio, LocalDateTime fim) {
        return status != StatusAgendamento.CANCELADO
                && dataHora.isBefore(fim)
                && getDataHoraFim().isAfter(inicio);
    }

    public void confirmar() {
        if (status != StatusAgendamento.AGENDADO) {
            throw new RegraDeNegocioException("Só é possível confirmar um exame com status AGENDADO.");
        }
        status = StatusAgendamento.CONFIRMADO;
    }

    public void marcarComoRealizado() {
        if (status == StatusAgendamento.CANCELADO || status == StatusAgendamento.REALIZADO) {
            throw new RegraDeNegocioException("Este exame já foi " + status.name().toLowerCase() + ".");
        }
        status = StatusAgendamento.REALIZADO;
    }

    public void cancelar() {
        if (status == StatusAgendamento.REALIZADO) {
            throw new RegraDeNegocioException("Não é possível cancelar um exame já realizado.");
        }
        if (status == StatusAgendamento.CANCELADO) {
            throw new RegraDeNegocioException("Este exame já está cancelado.");
        }
        status = StatusAgendamento.CANCELADO;
    }

    public Long getId() {
        return id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public TipoExame getTipoExame() {
        return tipoExame;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public StatusAgendamento getStatus() {
        return status;
    }

    public boolean isComContraste() {
        return comContraste;
    }

    public String getObservacoes() {
        return observacoes;
    }
}
