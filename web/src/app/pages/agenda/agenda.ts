import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AcaoDeStatus, AgendamentosService } from '../../core/agendamentos.service';
import { hojeISO, somarDias } from '../../core/datas';
import { mensagemDeErro } from '../../core/erro';
import { Agendamento, StatusAgendamento } from '../../core/models';

@Component({
  selector: 'app-agenda',
  imports: [DatePipe, FormsModule, RouterLink],
  templateUrl: './agenda.html',
  styleUrl: './agenda.css',
})
export class Agenda {
  private readonly service = inject(AgendamentosService);

  // Abre no dia indicado em ?data=AAAA-MM-DD (usado depois de criar um agendamento) ou em hoje.
  protected readonly data = signal(
    inject(ActivatedRoute).snapshot.queryParamMap.get('data') ?? hojeISO(),
  );
  protected readonly filtroStatus = signal<StatusAgendamento | ''>('');
  protected readonly agendamentos = signal<Agendamento[]>([]);
  protected readonly carregando = signal(false);
  protected readonly erro = signal('');

  protected readonly resumo = computed(() => {
    const lista = this.agendamentos();
    return {
      total: lista.length,
      pendentes: lista.filter((a) => a.status === 'AGENDADO').length,
      confirmados: lista.filter((a) => a.status === 'CONFIRMADO').length,
      realizados: lista.filter((a) => a.status === 'REALIZADO').length,
    };
  });

  protected readonly todosStatus: StatusAgendamento[] = ['AGENDADO', 'CONFIRMADO', 'REALIZADO', 'CANCELADO'];

  protected readonly statusLegivel: Record<StatusAgendamento, string> = {
    AGENDADO: 'Agendado',
    CONFIRMADO: 'Confirmado',
    REALIZADO: 'Realizado',
    CANCELADO: 'Cancelado',
  };

  constructor() {
    this.carregar();
  }

  protected mudarDia(dias: number): void {
    this.data.set(somarDias(this.data(), dias));
    this.carregar();
  }

  protected irParaHoje(): void {
    this.data.set(hojeISO());
    this.carregar();
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set('');
    this.service.listarDoDia(this.data(), this.filtroStatus() || undefined).subscribe({
      next: (lista) => {
        this.agendamentos.set(lista);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected acao(agendamento: Agendamento, acao: AcaoDeStatus): void {
    if (acao === 'cancelar' && !confirm(`Cancelar o exame de ${agendamento.pacienteNome}?`)) {
      return;
    }
    this.service.mudarStatus(agendamento.id, acao).subscribe({
      next: (atualizado) =>
        this.agendamentos.update((lista) => lista.map((a) => (a.id === atualizado.id ? atualizado : a))),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
