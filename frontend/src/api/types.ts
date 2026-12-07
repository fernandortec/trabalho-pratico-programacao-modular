export type SituacaoConsulta =
  | 'AGENDADA'
  | 'CONFIRMADA'
  | 'EM_ATENDIMENTO'
  | 'CONCLUIDA'
  | 'CANCELADA'
  | 'NAO_COMPARECEU'

export type AreaAtuacao = 'CARDIOLOGIA' | 'NEUROLOGIA' | 'ORTOPEDIA'
export type TipoQuarto = 'INTERNACAO' | 'CIRURGIA'
export type PrioridadeAtendimento = 'BAIXA' | 'MODERADA' | 'ALTA' | 'CRITICA'
export type SituacaoEmergencia = 'AGUARDANDO' | 'EM_ATENDIMENTO' | 'CONCLUIDO'
export type SituacaoProcedimento = 'AGENDADO' | 'EM_ANDAMENTO' | 'CONCLUIDO' | 'CANCELADO'

export type ErroRespostaDto = {
  mensagem: string
  detalhes: string[]
}

export type PacienteDto = {
  id: string
  cpf: string
  dataNascimento: string
  nome: string
  telefone: string | null
  email: string | null
  tipoSanguineo: string | null
}

export type PacienteRequisicaoDto = {
  cpf: string
  dataNascimento: string
  nome: string
  telefone?: string
  email?: string
  tipoSanguineo?: string
}

export type ProfissionalSaudeDto = {
  id: string
  registro: string
  especialidade: string | null
  nome: string
  telefone: string | null
  email: string | null
  unidade: string | null
}

export type ProfissionalSaudeRequisicaoDto = {
  registro: string
  especialidade: string
  nome: string
  telefone?: string
  email?: string
  unidade?: string
}

export type QuartoDto = {
  numeroId: string
  nome: string | null
  setor: string | null
  andar: number
  capacidadeMax: number
  tipo: TipoQuarto
  disponivel: boolean
  ocupacaoAtual: number
}

export type QuartoRequisicaoDto = {
  nome: string
  setor: string
  andar?: number
  capacidadeMax: number
  tipo?: TipoQuarto
  disponivel?: boolean
}

export type QuartoFiltrosDto = {
  tipo?: TipoQuarto
  disponivel?: boolean
  dataHoraInicio?: string
  duracaoMinutos?: number
}

export type ConsultaDto = {
  id: string
  paciente: PacienteDto
  profissional: ProfissionalSaudeDto
  dataHora: string
  motivo: string | null
  tipo: string | null
  situacao: SituacaoConsulta
  area: AreaAtuacao | null
}

export type ConsultaRequisicaoDto = {
  pacienteId: string
  profissionalId: string
  dataHora: string
  motivo: string
  area?: AreaAtuacao | null
  tipo?: string
}

export type ConsultaFiltrosDto = {
  pacienteId?: string
  profissionalId?: string
  situacao?: SituacaoConsulta
  ordenarPor?: 'dataHora' | 'dataHoraDesc'
}

export type AtendimentoFiltrosDto = {
  pacienteId?: string
  profissionalId?: string
  situacao?: string
  ordenarPor?: 'dataHora' | 'dataHoraDesc' | 'prioridade'
}

export type CirurgiaDto = {
  id: string
  tipo: 'CIRURGIA'
  paciente: PacienteDto
  profissional: ProfissionalSaudeDto
  quarto: QuartoDto
  dataHora: string
  dataHoraFimPrevista: string
  duracaoMinutos: number
  tipoCirurgia: string
  descricao: string
  situacao: SituacaoProcedimento
  dataHoraEfetiva: string | null
}

export type CirurgiaRequisicaoDto = {
  pacienteId: string
  profissionalId: string
  quartoId: string
  tipoCirurgia: AreaAtuacaoCirurgica
  descricao: string
  dataHoraPrevista: string
  duracaoMinutos?: number
}

export type EmergenciaDto = {
  id: string
  tipo: 'EMERGENCIA'
  paciente: PacienteDto
  profissional: ProfissionalSaudeDto
  dataHora: string
  prioridade: PrioridadeAtendimento
  situacao: SituacaoEmergencia
}

export type InternacaoDto = {
  id: string
  paciente: PacienteDto
  profissional: ProfissionalSaudeDto
  quarto: QuartoDto
  dataEntrada: string
  dataPrevistaAlta: string
  dataEfetivaAlta: string | null
  motivo: string | null
}

export type InternacaoRequisicaoDto = {
  pacienteId: string
  profissionalId: string
  quartoId: string
  dataEntrada: string
  dataPrevistaAlta: string
  dataEfetivaAlta?: string | null
  motivo?: string
}

export type AltaRequisicaoDto = {
  dataAlta: string
}

export type ObservacaoRespostaDto = {
  id: string
  pacienteId: string
  autorId: string
  titulo: string
  descricao: string
  fase: string
  dataHora: string
  consultaId: string | null
  internacaoId: string | null
  atendimentoId: string | null
}

export type HistoricoRespostaDto = {
  pacienteId: string
  consultas: ConsultaDto[]
  internacoes: InternacaoDto[]
  atendimentos: unknown[]
  observacoes: ObservacaoRespostaDto[]
  encaminhamentos: unknown[]
}

export type AreaAtuacaoCirurgica =
  'CIRURGIA_GERAL' | 'CIRURGIA_CARDIOVASCULAR' | 'NEUROCIRURGIA'

export type AtendimentoDto = {
  id: string
  tipo: 'EMERGENCIA' | 'CIRURGIA'
  paciente: PacienteDto
  profissional: ProfissionalSaudeDto
  dataHora: string
  prioridade: PrioridadeAtendimento | null
  tipoCirurgia: AreaAtuacaoCirurgica | null
  descricao: string | null
  situacao: string
  dataHoraEfetiva: string | null
}

export type EmergenciaRequisicaoDto = {
  pacienteId: string
  profissionalId: string
  dataHoraChegada: string
  prioridade: PrioridadeAtendimento
}

export type AtendimentosProfissionalDto = {
  profissionalId: string
  nome: string
  especialidade: string | null
  consultas: number
  emergencias: number
  cirurgias: number
  total: number
}

export type IndicadoresDto = {
  inicio: string | null
  fim: string | null
  totalConsultas: number
  totalEmergencias: number
  totalCirurgias: number
  quartosDisponiveis: number
  quartosOcupados: number
  consultasPorModalidade: Record<string, number>
  consultasPorTipo: Record<string, number>
  atendimentosPorProfissional: AtendimentosProfissionalDto[]
}

export type Patient = {
  id: string
  name: string
  document: string
  birthDate: string
  phone: string
  email: string
  bloodType: string
}

export type Professional = {
  id: string
  name: string
  registration: string
  specialty: string
  unit: string
  phone: string
  email: string
}

export type Appointment = {
  id: string
  patientId: string
  professionalId: string
  date: string
  time: string
  type: string
  status: 'Agendada' | 'Concluída' | 'Cancelada'
  backendStatus: SituacaoConsulta
  notes: string
}

export type Room = {
  id: string
  name: string
  sector: string
  floor: number
  capacity: number
  type: TipoQuarto
  occupancy: number
  available: boolean
}

export type Hospitalization = {
  id: string
  patientId: string
  professionalId: string
  roomId: string
  admittedAt: string
  expectedDischargeAt: string
  reason: string
  status: 'Internado' | 'Alta'
  dischargedAt?: string
}

export type HospitalData = {
  patients: Patient[]
  professionals: Professional[]
  appointments: Appointment[]
  rooms: Room[]
  hospitalizations: Hospitalization[]
}
