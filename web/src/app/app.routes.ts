import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { Shell } from './layout/shell';

export const routes: Routes = [
  { path: 'login', title: 'Entrar · Agenda de Exames', loadComponent: () => import('./pages/login/login').then((m) => m.Login) },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      { path: 'agenda', title: 'Agenda · Agenda de Exames', loadComponent: () => import('./pages/agenda/agenda').then((m) => m.Agenda) },
      {
        path: 'agendamentos/novo',
        title: 'Novo agendamento · Agenda de Exames',
        loadComponent: () => import('./pages/novo-agendamento/novo-agendamento').then((m) => m.NovoAgendamentoPage),
      },
      { path: 'pacientes', title: 'Pacientes · Agenda de Exames', loadComponent: () => import('./pages/pacientes/pacientes').then((m) => m.Pacientes) },
      { path: '', pathMatch: 'full', redirectTo: 'agenda' },
    ],
  },
  { path: '**', redirectTo: '' },
];
