import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { formatarCpf } from '../../core/datas';
import { mensagemDeErro } from '../../core/erro';
import { Paciente, PacienteForm } from '../../core/models';
import { PacientesService } from '../../core/pacientes.service';

@Component({
  selector: 'app-pacientes',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './pacientes.html',
  styleUrl: './pacientes.css',
})
export class Pacientes {
  private readonly service = inject(PacientesService);
  protected readonly auth = inject(AuthService);
  protected readonly formatarCpf = formatarCpf;

  protected readonly pacientes = signal<Paciente[]>([]);
  protected readonly busca = signal('');
  protected readonly erro = signal('');
  protected readonly sucesso = signal('');
  protected readonly editando = signal<Paciente | null>(null);
  protected readonly formularioAberto = signal(false);
  protected readonly salvando = signal(false);

  protected readonly form = inject(FormBuilder).nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(120)]],
    cpf: ['', [Validators.required, Validators.pattern(/^\d{3}\.?\d{3}\.?\d{3}-?\d{2}$/)]],
    dataNascimento: ['', Validators.required],
    telefone: ['', Validators.pattern(/^\d{10,11}$/)],
    email: ['', Validators.email],
  });

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.service.listar(this.busca()).subscribe({
      next: (lista) => this.pacientes.set(lista),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected pesquisar(texto: string): void {
    this.busca.set(texto);
    this.carregar();
  }

  protected novo(): void {
    this.editando.set(null);
    this.form.reset();
    this.form.controls.cpf.enable();
    this.formularioAberto.set(true);
    this.limparMensagens();
  }

  protected editar(p: Paciente): void {
    this.editando.set(p);
    this.form.setValue({
      nome: p.nome,
      cpf: formatarCpf(p.cpf),
      dataNascimento: p.dataNascimento,
      telefone: p.telefone ?? '',
      email: p.email ?? '',
    });
    this.form.controls.cpf.disable(); // CPF não pode mudar
    this.formularioAberto.set(true);
    this.limparMensagens();
  }

  protected fechar(): void {
    this.formularioAberto.set(false);
  }

  protected salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const dados: PacienteForm = {
      nome: v.nome,
      cpf: v.cpf,
      dataNascimento: v.dataNascimento,
      telefone: v.telefone || null,
      email: v.email || null,
    };
    const atual = this.editando();
    const pedido = atual ? this.service.atualizar(atual.id, dados) : this.service.cadastrar(dados);
    this.salvando.set(true);
    this.limparMensagens();
    pedido.subscribe({
      next: (salvo) => {
        this.sucesso.set(atual ? `Dados de ${salvo.nome} atualizados.` : `${salvo.nome} cadastrado(a).`);
        this.formularioAberto.set(false);
        this.salvando.set(false);
        this.carregar();
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.salvando.set(false);
      },
    });
  }

  protected excluir(p: Paciente): void {
    if (!confirm(`Excluir ${p.nome}? Esta ação não pode ser desfeita.`)) return;
    this.limparMensagens();
    this.service.excluir(p.id).subscribe({
      next: () => {
        this.sucesso.set(`${p.nome} excluído(a).`);
        this.carregar();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && c.touched;
  }

  private limparMensagens(): void {
    this.erro.set('');
    this.sucesso.set('');
  }
}
