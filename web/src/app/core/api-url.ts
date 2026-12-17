import { InjectionToken } from '@angular/core';

/** Endereço da API Spring Boot. Em produção, troque pelo endereço do servidor. */
export const API_URL = new InjectionToken<string>('API_URL', {
  factory: () => 'http://localhost:8080',
});
