import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from './api-url';
import { LoginResponse } from './models';

const CHAVE = 'agenda-exames.sessao';

/** Guarda o token JWT e os dados do usuário logado. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_URL);

  private readonly sessao = signal<LoginResponse | null>(this.lerSessaoSalva());

  readonly usuario = computed(() => this.sessao());
  readonly logado = computed(() => this.sessao() !== null);
  readonly ehAdmin = computed(() => this.sessao()?.papel === 'ADMIN');

  login(email: string, senha: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.api}/auth/login`, { email, senha }).pipe(
      tap((resposta) => {
        localStorage.setItem(CHAVE, JSON.stringify(resposta));
        this.sessao.set(resposta);
      }),
    );
  }

  logout(): void {
    localStorage.removeItem(CHAVE);
    this.sessao.set(null);
  }

  token(): string | null {
    const s = this.sessao();
    if (s && new Date(s.expiraEm).getTime() <= Date.now()) {
      this.logout();
      return null;
    }
    return s?.token ?? null;
  }

  private lerSessaoSalva(): LoginResponse | null {
    try {
      const salvo = localStorage.getItem(CHAVE);
      if (!salvo) return null;
      const sessao = JSON.parse(salvo) as LoginResponse;
      return new Date(sessao.expiraEm).getTime() > Date.now() ? sessao : null;
    } catch {
      return null;
    }
  }
}
