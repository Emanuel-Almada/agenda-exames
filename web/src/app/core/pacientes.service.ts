import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_URL } from './api-url';
import { Paciente, PacienteForm } from './models';

@Injectable({ providedIn: 'root' })
export class PacientesService {
  private readonly http = inject(HttpClient);
  private readonly url = `${inject(API_URL)}/pacientes`;

  listar(busca = '') {
    const params = busca ? new HttpParams().set('busca', busca) : undefined;
    return this.http.get<Paciente[]>(this.url, { params });
  }

  cadastrar(dados: PacienteForm) {
    return this.http.post<Paciente>(this.url, dados);
  }

  atualizar(id: number, dados: PacienteForm) {
    return this.http.put<Paciente>(`${this.url}/${id}`, dados);
  }

  excluir(id: number) {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
