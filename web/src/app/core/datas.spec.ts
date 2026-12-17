import { formatarCpf, hojeISO, somarDias } from './datas';

describe('datas', () => {
  it('formata a data de hoje como AAAA-MM-DD', () => {
    expect(hojeISO(new Date(2026, 0, 5))).toBe('2026-01-05');
  });

  it('soma dias atravessando o fim do mês e do ano', () => {
    expect(somarDias('2026-12-31', 1)).toBe('2027-01-01');
    expect(somarDias('2026-03-01', -1)).toBe('2026-02-28');
  });

  it('formata CPF', () => {
    expect(formatarCpf('52601815906')).toBe('526.018.159-06');
  });
});
