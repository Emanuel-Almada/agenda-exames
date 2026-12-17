export type Papel = 'ADMIN' | 'RECEPCAO';

export type StatusAgendamento = 'AGENDADO' | 'CONFIRMADO' | 'REALIZADO' | 'CANCELADO';

export type TipoExame =
  | 'RESSONANCIA_MAGNETICA'
  | 'TOMOGRAFIA'
  | 'RAIO_X'
  | 'ULTRASSONOGRAFIA'
  | 'MAMOGRAFIA'
  | 'DENSITOMETRIA';

export interface LoginResponse {
  token: string;
  tipo: string;
  expiraEm: string;
  nome: string;
  papel: Papel;
}

export interface Paciente {
  id: number;
  nome: string;
  cpf: string;
  dataNascimento: string;
  telefone: string | null;
  email: string | null;
}

export type PacienteForm = Omit<Paciente, 'id'>;

export interface TipoExameInfo {
  codigo: TipoExame;
  descricao: string;
  duracaoMinutos: number;
  permiteContraste: boolean;
}

export interface Agendamento {
  id: number;
  pacienteId: number;
  pacienteNome: string;
  tipoExame: TipoExame;
  tipoExameDescricao: string;
  dataHora: string;
  dataHoraFim: string;
  status: StatusAgendamento;
  comContraste: boolean;
  observacoes: string | null;
}

export interface NovoAgendamento {
  pacienteId: number;
  tipoExame: TipoExame;
  dataHora: string;
  comContraste: boolean;
  observacoes: string | null;
}

/** Formato de erro devolvido pela API (TratadorDeErros.java). */
export interface RespostaDeErro {
  status: number;
  mensagem: string;
  campos: { campo: string; mensagem: string }[];
}
