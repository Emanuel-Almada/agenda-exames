import { HttpErrorResponse } from '@angular/common/http';
import { mensagemDeErro } from './erro';

describe('mensagemDeErro', () => {
  it('mostra a mensagem da API', () => {
    const erro = new HttpErrorResponse({ status: 422, error: { mensagem: 'Já existe um paciente com este CPF.', campos: [] } });
    expect(mensagemDeErro(erro)).toBe('Já existe um paciente com este CPF.');
  });

  it('junta as mensagens dos campos inválidos', () => {
    const erro = new HttpErrorResponse({
      status: 400,
      error: { mensagem: 'Há campos inválidos', campos: [{ campo: 'cpf', mensagem: 'CPF inválido' }, { campo: 'nome', mensagem: 'Informe o nome' }] },
    });
    expect(mensagemDeErro(erro)).toBe('CPF inválido. Informe o nome.');
  });

  it('avisa quando a API está fora do ar', () => {
    expect(mensagemDeErro(new HttpErrorResponse({ status: 0 }))).toContain('API');
  });
});
