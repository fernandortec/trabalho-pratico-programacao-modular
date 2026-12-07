import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from 'react'
import { hospitalApi } from './api/client'
import {
  mapAppointment,
  mapHospitalization,
  mapPatient,
  mapProfessional,
  mapRoom,
} from './api/mappers'
import type {
  Appointment,
  ConsultaRequisicaoDto,
  HospitalData,
  Hospitalization,
  InternacaoRequisicaoDto,
  PacienteRequisicaoDto,
  Patient,
  ProfissionalSaudeRequisicaoDto,
  Professional,
  QuartoRequisicaoDto,
  Room,
} from './api/types'

export type {
  Appointment,
  HospitalData,
  Hospitalization,
  Patient,
  Professional,
  Room,
}

const emptyData: HospitalData = {
  patients: [],
  professionals: [],
  appointments: [],
  rooms: [],
  hospitalizations: [],
}

type HospitalContextValue = {
  data: HospitalData
  loading: boolean
  error: string
  refresh: () => Promise<void>
  savePatient: (
    payload: PacienteRequisicaoDto,
    id?: string,
  ) => Promise<Patient>
  removePatient: (id: string) => Promise<void>
  saveProfessional: (
    payload: ProfissionalSaudeRequisicaoDto,
    id?: string,
  ) => Promise<Professional>
  removeProfessional: (id: string) => Promise<void>
  saveAppointment: (
    payload: ConsultaRequisicaoDto,
    id?: string,
  ) => Promise<Appointment>
  changeAppointmentStatus: (
    appointment: Appointment,
    status: 'Concluída' | 'Cancelada',
  ) => Promise<void>
  saveRoom: (payload: QuartoRequisicaoDto, id?: string) => Promise<Room>
  removeRoom: (id: string) => Promise<void>
  saveHospitalization: (
    payload: InternacaoRequisicaoDto,
    id?: string,
  ) => Promise<Hospitalization>
  dischargeHospitalization: (id: string, dataAlta: string) => Promise<void>
}

const HospitalContext = createContext<HospitalContextValue | null>(null)

export function HospitalProvider({ children }: { children: React.ReactNode }) {
  const [data, setData] = useState<HospitalData>(emptyData)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const refresh = useCallback(async () => {
    try {
      setError('')
      const [patients, professionals, appointments, rooms, hospitalizations] =
        await Promise.all([
          hospitalApi.pacientes.listar(),
          hospitalApi.profissionais.listar(),
          hospitalApi.consultas.listar(),
          hospitalApi.quartos.listar(),
          hospitalApi.internacoes.listar(),
        ])
      setData({
        patients: patients.map(mapPatient),
        professionals: professionals.map(mapProfessional),
        appointments: appointments.map(mapAppointment),
        rooms: rooms.map(mapRoom),
        hospitalizations: hospitalizations.map(mapHospitalization),
      })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Não foi possível conectar ao servidor.',
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void refresh()
  }, [refresh])

  const savePatient = useCallback(
    async (payload: PacienteRequisicaoDto, id?: string) => {
      const saved = mapPatient(
        id
          ? await hospitalApi.pacientes.atualizar(id, payload)
          : await hospitalApi.pacientes.criar(payload),
      )
      setData((current) => ({
        ...current,
        patients: id
          ? current.patients.map((item) => (item.id === id ? saved : item))
          : [saved, ...current.patients],
      }))
      return saved
    },
    [],
  )

  const removePatient = useCallback(async (id: string) => {
    await hospitalApi.pacientes.remover(id)
    setData((current) => ({
      ...current,
      patients: current.patients.filter((item) => item.id !== id),
    }))
  }, [])

  const saveProfessional = useCallback(
    async (payload: ProfissionalSaudeRequisicaoDto, id?: string) => {
      const saved = mapProfessional(
        id
          ? await hospitalApi.profissionais.atualizar(id, payload)
          : await hospitalApi.profissionais.criar(payload),
      )
      setData((current) => ({
        ...current,
        professionals: id
          ? current.professionals.map((item) =>
              item.id === id ? saved : item,
            )
          : [saved, ...current.professionals],
      }))
      return saved
    },
    [],
  )

  const removeProfessional = useCallback(async (id: string) => {
    await hospitalApi.profissionais.remover(id)
    setData((current) => ({
      ...current,
      professionals: current.professionals.filter((item) => item.id !== id),
    }))
  }, [])

  const saveAppointment = useCallback(
    async (payload: ConsultaRequisicaoDto, id?: string) => {
      const saved = mapAppointment(
        id
          ? await hospitalApi.consultas.atualizar(id, payload)
          : await hospitalApi.consultas.criar(payload),
      )
      setData((current) => ({
        ...current,
        appointments: id
          ? current.appointments.map((item) => (item.id === id ? saved : item))
          : [saved, ...current.appointments],
      }))
      return saved
    },
    [],
  )

  const changeAppointmentStatus = useCallback(
    async (appointment: Appointment, status: 'Concluída' | 'Cancelada') => {
      let updatedDto
      if (status === 'Cancelada') {
        updatedDto = await hospitalApi.consultas.alterarSituacao(
          appointment.id,
          'cancelar',
        )
      } else {
        if (
          appointment.backendStatus === 'AGENDADA' ||
          appointment.backendStatus === 'CONFIRMADA'
        ) {
          await hospitalApi.consultas.alterarSituacao(
            appointment.id,
            'iniciar',
          )
        }
        updatedDto = await hospitalApi.consultas.alterarSituacao(
          appointment.id,
          'concluir',
        )
      }
      const saved = mapAppointment(updatedDto)
      setData((current) => ({
        ...current,
        appointments: current.appointments.map((item) =>
          item.id === appointment.id ? saved : item,
        ),
      }))
    },
    [],
  )

  const saveRoom = useCallback(
    async (payload: QuartoRequisicaoDto, id?: string) => {
      const saved = mapRoom(
        id
          ? await hospitalApi.quartos.atualizar(id, payload)
          : await hospitalApi.quartos.criar(payload),
      )
      setData((current) => ({
        ...current,
        rooms: id
          ? current.rooms.map((item) => (item.id === id ? saved : item))
          : [...current.rooms, saved],
      }))
      return saved
    },
    [],
  )

  const removeRoom = useCallback(async (id: string) => {
    await hospitalApi.quartos.remover(id)
    setData((current) => ({
      ...current,
      rooms: current.rooms.filter((item) => item.id !== id),
    }))
  }, [])

  const saveHospitalization = useCallback(
    async (payload: InternacaoRequisicaoDto, id?: string) => {
      const saved = mapHospitalization(
        id
          ? await hospitalApi.internacoes.atualizar(id, payload)
          : await hospitalApi.internacoes.criar(payload),
      )
      const rooms = (await hospitalApi.quartos.listar()).map(mapRoom)
      setData((current) => ({
        ...current,
        rooms,
        hospitalizations: id
          ? current.hospitalizations.map((item) =>
              item.id === id ? saved : item,
            )
          : [saved, ...current.hospitalizations],
      }))
      return saved
    },
    [],
  )

  const dischargeHospitalization = useCallback(
    async (id: string, dataAlta: string) => {
      const saved = mapHospitalization(
        await hospitalApi.internacoes.darAlta(id, { dataAlta }),
      )
      const rooms = (await hospitalApi.quartos.listar()).map(mapRoom)
      setData((current) => ({
        ...current,
        rooms,
        hospitalizations: current.hospitalizations.map((item) =>
          item.id === id ? saved : item,
        ),
      }))
    },
    [],
  )

  return (
    <HospitalContext.Provider
      value={{
        data,
        loading,
        error,
        refresh,
        savePatient,
        removePatient,
        saveProfessional,
        removeProfessional,
        saveAppointment,
        changeAppointmentStatus,
        saveRoom,
        removeRoom,
        saveHospitalization,
        dischargeHospitalization,
      }}
    >
      {children}
    </HospitalContext.Provider>
  )
}

export function useHospital() {
  const value = useContext(HospitalContext)
  if (!value)
    throw new Error('useHospital precisa estar dentro de HospitalProvider')
  return value
}

export function formatDate(value: string) {
  if (!value) return '—'
  return new Date(`${value}T12:00:00`).toLocaleDateString('pt-BR')
}

export function patientName(data: HospitalData, id: string) {
  return (
    data.patients.find((patient) => patient.id === id)?.name ??
    'Paciente removido'
  )
}

export function professionalName(data: HospitalData, id: string) {
  return (
    data.professionals.find((person) => person.id === id)?.name ??
    'Profissional removido'
  )
}

export function roomName(data: HospitalData, id: string) {
  return data.rooms.find((room) => room.id === id)?.name ?? 'Quarto removido'
}

export function roomOccupancy(data: HospitalData, roomId: string) {
  return data.hospitalizations.filter(
    (stay) => stay.roomId === roomId && stay.status === 'Internado',
  ).length
}

export function PageHeading({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow: string
  title: string
  description: string
  action?: React.ReactNode
}) {
  return (
    <div className="page-heading">
      <div>
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        <p className="page-description">{description}</p>
      </div>
      {action}
    </div>
  )
}

export function MetricCard({
  label,
  value,
  note,
  icon,
  accent = '',
}: {
  label: string
  value: string | number
  note?: string
  icon: string
  accent?: string
}) {
  return (
    <article className="metric-card">
      <div className={`metric-icon ${accent}`}>{icon}</div>
      <div className="metric-copy">
        <span>{label}</span>
        <strong>{value}</strong>
        {note && <small>{note}</small>}
      </div>
    </article>
  )
}

export function SearchInput({
  value,
  onChange,
  placeholder,
}: {
  value: string
  onChange: (value: string) => void
  placeholder: string
}) {
  return (
    <label className="search-input">
      <span aria-hidden="true">⌕</span>
      <input
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        aria-label={placeholder}
      />
    </label>
  )
}

export function StatusBadge({ children }: { children: string }) {
  const tone =
    children === 'Concluída' || children === 'Concluído' || children === 'Alta'
      ? 'success'
      : children === 'Cancelada'
        ? 'muted'
        : children === 'Internado' ||
            children === 'Aguardando' ||
            children === 'Em andamento'
          ? 'warning'
          : 'info'
  return <span className={`status-badge ${tone}`}>{children}</span>
}

export function Modal({
  title,
  description,
  onClose,
  children,
}: {
  title: string
  description?: string
  onClose: () => void
  children: React.ReactNode
}) {
  return (
    <div
      className="modal-backdrop"
      onMouseDown={(event) =>
        event.target === event.currentTarget && onClose()
      }
    >
      <section
        className="modal-card"
        role="dialog"
        aria-modal="true"
        aria-labelledby="modal-title"
      >
        <div className="modal-heading">
          <div>
            <h2 id="modal-title">{title}</h2>
            {description && <p>{description}</p>}
          </div>
          <button
            className="icon-button"
            type="button"
            onClick={onClose}
            aria-label="Fechar"
          >
            ×
          </button>
        </div>
        {children}
      </section>
    </div>
  )
}

export function initials(name: string) {
  return name
    .split(' ')
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase()
}

export function dayLabel(value: string) {
  const target = new Date(`${value}T12:00:00`)
  const today = new Date()
  const tomorrow = new Date()
  today.setHours(12, 0, 0, 0)
  tomorrow.setHours(12, 0, 0, 0)
  tomorrow.setDate(today.getDate() + 1)
  if (target.toDateString() === today.toDateString()) return 'Hoje'
  if (target.toDateString() === tomorrow.toDateString()) return 'Amanhã'
  return target.toLocaleDateString('pt-BR', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
  })
}
