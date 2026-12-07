import type {
  Appointment,
  ConsultaDto,
  Hospitalization,
  InternacaoDto,
  PacienteDto,
  Patient,
  ProfissionalSaudeDto,
  Professional,
  QuartoDto,
  Room,
  SituacaoConsulta,
} from './types'

export function mapPatient(dto: PacienteDto): Patient {
  return {
    id: dto.id,
    name: dto.nome,
    document: dto.cpf,
    birthDate: dto.dataNascimento,
    phone: dto.telefone ?? '',
    email: dto.email ?? '',
    bloodType: dto.tipoSanguineo ?? '',
  }
}

export function mapProfessional(dto: ProfissionalSaudeDto): Professional {
  return {
    id: dto.id,
    name: dto.nome,
    registration: dto.registro,
    specialty: dto.especialidade ?? 'Clínica geral',
    unit: dto.unidade ?? 'Unidade central',
    phone: dto.telefone ?? '',
    email: dto.email ?? '',
  }
}

export function mapAppointmentStatus(
  situacao: SituacaoConsulta,
): Appointment['status'] {
  if (situacao === 'CONCLUIDA') return 'Concluída'
  if (situacao === 'CANCELADA' || situacao === 'NAO_COMPARECEU') {
    return 'Cancelada'
  }
  return 'Agendada'
}

export function mapAppointment(dto: ConsultaDto): Appointment {
  const [datePart = '', timeFull = '00:00'] = dto.dataHora.split('T')
  const timePart = timeFull.slice(0, 5)
  return {
    id: dto.id,
    patientId: dto.paciente.id,
    professionalId: dto.profissional.id,
    date: datePart,
    time: timePart,
    type: dto.tipo ?? 'Consulta',
    status: mapAppointmentStatus(dto.situacao),
    backendStatus: dto.situacao,
    notes: dto.motivo ?? '',
  }
}

export function mapRoom(dto: QuartoDto): Room {
  return {
    id: dto.numeroId,
    name: dto.nome ?? `Quarto ${dto.numeroId.slice(-4)}`,
    sector: dto.setor ?? `Andar ${dto.andar}`,
    floor: dto.andar,
    capacity: dto.capacidadeMax,
    type: dto.tipo,
    occupancy: dto.ocupacaoAtual ?? 0,
    available: dto.disponivel,
  }
}

export function mapHospitalization(dto: InternacaoDto): Hospitalization {
  return {
    id: dto.id,
    patientId: dto.paciente.id,
    professionalId: dto.profissional.id,
    roomId: dto.quarto.numeroId,
    admittedAt: dto.dataEntrada,
    expectedDischargeAt: dto.dataPrevistaAlta,
    reason: dto.motivo ?? 'Internação hospitalar',
    status: dto.dataEfetivaAlta ? 'Alta' : 'Internado',
    dischargedAt: dto.dataEfetivaAlta ?? undefined,
  }
}
