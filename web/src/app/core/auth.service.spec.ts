import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('faz login, guarda o token e reconhece o admin', () => {
    const daquiUmaHora = new Date(Date.now() + 3_600_000).toISOString();
    auth.login('admin@clinica.dev', 'admin123').subscribe();

    const req = http.expectOne('http://localhost:8080/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush({ token: 'abc', tipo: 'Bearer', expiraEm: daquiUmaHora, nome: 'Administrador', papel: 'ADMIN' });

    expect(auth.logado()).toBe(true);
    expect(auth.ehAdmin()).toBe(true);
    expect(auth.token()).toBe('abc');
    expect(localStorage.getItem('agenda-exames.sessao')).toContain('abc');
  });

  it('descarta token vencido', () => {
    auth.login('a@b.com', 'x').subscribe();
    http.expectOne('http://localhost:8080/auth/login').flush({
      token: 'velho', tipo: 'Bearer', expiraEm: new Date(Date.now() - 1000).toISOString(), nome: 'A', papel: 'RECEPCAO',
    });

    expect(auth.token()).toBeNull();
    expect(auth.logado()).toBe(false);
  });

  it('logout apaga a sessão', () => {
    auth.login('a@b.com', 'x').subscribe();
    http.expectOne('http://localhost:8080/auth/login').flush({
      token: 't', tipo: 'Bearer', expiraEm: new Date(Date.now() + 60_000).toISOString(), nome: 'A', papel: 'RECEPCAO',
    });
    auth.logout();

    expect(auth.logado()).toBe(false);
    expect(localStorage.getItem('agenda-exames.sessao')).toBeNull();
  });
});
