import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AgendamentosService } from '../../core/agendamentos.service';
import { hojeISO, somarDias } from '../../core/datas';
import { mensagemDeErro } from '../../core/erro';
import { Paciente, TipoExame, TipoExameInfo } from '../../core/models';
import { PacientesService } from '../../core/pacientes.service';

@Component({
  selector: 'app-novo-agendamento',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './novo-agendamento.html',
  styleUrl: './novo-agendamento.css',
})
export class NovoAgendamentoPage {
  private readonly agendamentos = inject(AgendamentosService);
  private readonly pacientesService = inject(PacientesService);
  private readonly router = inject(Router);

  protected readonly hoje = hojeISO();
  protected readonly pacientes = signal<Paciente[]>([]);
  protected readonly tipos = signal<TipoExameInfo[]>([]);
  protected readonly horarios = signal<string[] | null>(null);
  protected readonly erro = signal('');
  protected readonly salvando = signal(false);

  protected readonly form = inject(FormBuilder).group({
    pacienteId: [null as number | null, Validators.required],
    tipoExame: [null as TipoExame | null, Validators.required],
    data: [somarDias(hojeISO(), 1), Validators.required],
    hora: ['', Validators.required],
    comContraste: [false],
    observacoes: ['', Validators.maxLength(500)],
  });

  private readonly tipoSelecionado = signal<TipoExame | null>(null);
  protected readonly infoTipo = computed(() => this.tipos().find((t) => t.codigo === this.tipoSelecionado()));

  constructor() {
    this.pacientesService.listar().subscribe({
      next: (l) => this.pacientes.set(l),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.agendamentos.tiposDeExame().subscribe({ next: (t) => this.tipos.set(t) });

    this.form.controls.tipoExame.valueChanges.subscribe((tipo) => {
      this.tipoSelecionado.set(tipo);
      if (!this.infoTipo()?.permiteContraste) this.form.controls.comContraste.setValue(false);
      this.buscarHorarios();
    });
    this.form.controls.data.valueChanges.subscribe(() => this.buscarHorarios());
  }

  protected escolherHora(hora: string): void {
    this.form.controls.hora.setValue(hora);
  }

  protected salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.erro.set('Preencha paciente, exame, data e escolha um horário.');
      return;
    }
    const v = this.form.getRawValue();
    this.salvando.set(true);
    this.erro.set('');
    this.agendamentos
      .agendar({
        pacienteId: v.pacienteId!,
        tipoExame: v.tipoExame!,
        dataHora: `${v.data}T${v.hora}`,
        comContraste: !!v.comContraste,
        observacoes: v.observacoes || null,
      })
      .subscribe({
        next: () => this.router.navigate(['/agenda'], { queryParams: { data: v.data } }),
        error: (e) => {
          this.erro.set(mensagemDeErro(e));
          this.salvando.set(false);
          this.buscarHorarios(); // o horário pode ter sido ocupado por outra pessoa
        },
      });
  }

  private buscarHorarios(): void {
    const { tipoExame, data } = this.form.getRawValue();
    this.form.controls.hora.setValue('');
    if (!tipoExame || !data) {
      this.horarios.set(null);
      return;
    }
    this.agendamentos.horariosDisponiveis(tipoExame, data).subscribe({
      next: (h) => this.horarios.set(h.map((x) => x.slice(0, 5))),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}
