import { HttpErrorResponse } from '@angular/common/http';
import { RespostaDeErro } from './models';

/** Transforma um erro HTTP numa frase para mostrar na tela. */
export function mensagemDeErro(erro: unknown): string {
  if (!(erro instanceof HttpErrorResponse)) {
    return 'Erro inesperado. Tente novamente.';
  }
  if (erro.status === 0) {
    return 'Não foi possível falar com a API. Ela está rodando em http://localhost:8080?';
  }
  const corpo = erro.error as Partial<RespostaDeErro> | null;
  if (corpo?.campos?.length) {
    return corpo.campos.map((c) => c.mensagem).join('. ') + '.';
  }
  if (corpo?.mensagem) {
    return corpo.mensagem;
  }
  if (erro.status === 403) {
    return 'Você não tem permissão para fazer isso.';
  }
  return `Erro ${erro.status}. Tente novamente.`;
}
