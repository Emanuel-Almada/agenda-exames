import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_URL } from './api-url';
import { Agendamento, NovoAgendamento, StatusAgendamento, TipoExame, TipoExameInfo } from './models';

export type AcaoDeStatus = 'confirmar' | 'realizar' | 'cancelar';

@Injectable({ providedIn: 'root' })
export class AgendamentosService {
  private readonly http = inject(HttpClient);
  private readonly api = inject(API_URL);

  tiposDeExame() {
    return this.http.get<TipoExameInfo[]>(`${this.api}/tipos-exame`);
  }

  listarDoDia(data: string, status?: StatusAgendamento) {
    let params = new HttpParams().set('data', data);
    if (status) params = params.set('status', status);
    return this.http.get<Agendamento[]>(`${this.api}/agendamentos`, { params });
  }

  horariosDisponiveis(tipoExame: TipoExame, data: string) {
    const params = new HttpParams().set('tipoExame', tipoExame).set('data', data);
    return this.http.get<string[]>(`${this.api}/agendamentos/horarios-disponiveis`, { params });
  }

  agendar(dados: NovoAgendamento) {
    return this.http.post<Agendamento>(`${this.api}/agendamentos`, dados);
  }

  mudarStatus(id: number, acao: AcaoDeStatus) {
    return this.http.patch<Agendamento>(`${this.api}/agendamentos/${id}/${acao}`, {});
  }
}
