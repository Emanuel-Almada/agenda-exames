import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

/** Moldura das telas internas: cabeçalho com menu e botão de sair. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topo">
      <a class="marca" routerLink="/agenda"><span aria-hidden="true">◎</span> Agenda de Exames</a>
      <nav>
        <a routerLink="/agenda" routerLinkActive="ativo">Agenda</a>
        <a routerLink="/agendamentos/novo" routerLinkActive="ativo">Novo agendamento</a>
        <a routerLink="/pacientes" routerLinkActive="ativo">Pacientes</a>
      </nav>
      <div class="usuario">
        <span>{{ auth.usuario()?.nome }} <small>({{ auth.usuario()?.papel }})</small></span>
        <button type="button" class="secundario" (click)="sair()">Sair</button>
      </div>
    </header>
    <main class="conteudo">
      <router-outlet />
    </main>
  `,
  styles: `
    .topo {
      display: flex; align-items: center; gap: 1.5rem; flex-wrap: wrap;
      padding: 0.75rem 1.5rem; background: var(--cor-primaria-escura); color: #fff;
    }
    .marca { color: #fff; font-weight: 700; text-decoration: none; font-size: 1.05rem; }
    nav { display: flex; gap: 0.25rem; flex: 1; flex-wrap: wrap; }
    nav a { color: #d6ecee; text-decoration: none; padding: 0.4rem 0.75rem; border-radius: 6px; }
    nav a:hover { background: rgb(255 255 255 / 0.1); }
    nav a.ativo { background: rgb(255 255 255 / 0.18); color: #fff; }
    .usuario { display: flex; align-items: center; gap: 0.75rem; font-size: 0.9rem; }
    .usuario small { opacity: 0.75; }
    .conteudo { max-width: 1100px; margin: 0 auto; padding: 1.5rem; }
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected sair(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
