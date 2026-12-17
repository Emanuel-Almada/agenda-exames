/** Data de hoje no formato AAAA-MM-DD, no fuso do navegador. */
export function hojeISO(agora: Date = new Date()): string {
  return paraISO(agora);
}

export function paraISO(data: Date): string {
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${data.getFullYear()}-${mes}-${dia}`;
}

/** Soma dias a uma data AAAA-MM-DD. */
export function somarDias(dataISO: string, dias: number): string {
  const [a, m, d] = dataISO.split('-').map(Number);
  return paraISO(new Date(a, m - 1, d + dias));
}

/** Formata CPF "52601815906" como "526.018.159-06". */
export function formatarCpf(cpf: string): string {
  const d = cpf.replace(/\D/g, '');
  return d.length === 11 ? `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}` : cpf;
}
