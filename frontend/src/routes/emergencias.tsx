import { createFileRoute } from '@tanstack/react-router'
import { useEffect, useState } from 'react'
import { hospitalApi } from '../api/client'
import type { AtendimentoDto, PrioridadeAtendimento } from '../api/types'
import {
  formatDate,
  Modal,
  PageHeading,
  SearchInput,
  StatusBadge,
  useHospital,
} from '../hospital'

export const Route = createFileRoute('/emergencias')({ component: Emergencias })

const priorities: { value: PrioridadeAtendimento; label: string }[] = [
  { value: 'CRITICA', label: 'Crítica' },
  { value: 'ALTA', label: 'Alta' },
  { value: 'MODERADA', label: 'Moderada' },
  { value: 'BAIXA', label: 'Baixa' },
]
const priorityOrder: Record<PrioridadeAtendimento, number> = {
  CRITICA: 0,
  ALTA: 1,
  MODERADA: 2,
  BAIXA: 3,
}
const statusLabel: Record<string, string> = {
  AGUARDANDO: 'Aguardando',
  EM_ATENDIMENTO: 'Em atendimento',
  CONCLUIDO: 'Concluído',
}
const filters = ['Todas', 'Aguardando', 'Em atendimento', 'Concluído'] as const

const now = () => {
  const date = new Date()
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

function priorityLabel(value: PrioridadeAtendimento | null) {
  return priorities.find((item) => item.value === value)?.label ?? '—'
}

function Emergencias() {
  const { data, loading } = useHospital()
  const [emergencies, setEmergencies] = useState<AtendimentoDto[]>([])
  const [loadingList, setLoadingList] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState<(typeof filters)[number]>('Todas')
  const [open, setOpen] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    hospitalApi.emergencias
      .listar()
      .then(setEmergencies)
      .catch((err) =>
        setLoadError(
          err instanceof Error
            ? err.message
            : 'Não foi possível carregar as emergências.',
        ),
      )
      .finally(() => setLoadingList(false))
  }, [])

  const list = [...emergencies]
    .filter(
      (item) => filter === 'Todas' || statusLabel[item.situacao] === filter,
    )
    .filter((item) =>
      `${item.paciente.nome} ${item.profissional.nome}`
        .toLowerCase()
        .includes(query.toLowerCase()),
    )
    .sort((a, b) => {
      const aDone = a.situacao === 'CONCLUIDO' ? 1 : 0
      const bDone = b.situacao === 'CONCLUIDO' ? 1 : 0
      if (aDone !== bDone) return aDone - bDone
      if (aDone) return b.dataHora.localeCompare(a.dataHora)
      const byPriority =
        priorityOrder[a.prioridade ?? 'BAIXA'] -
        priorityOrder[b.prioridade ?? 'BAIXA']
      return byPriority || a.dataHora.localeCompare(b.dataHora)
    })
  const waiting = emergencies.filter((item) => item.situacao === 'AGUARDANDO')
  const inProgress = emergencies.filter(
    (item) => item.situacao === 'EM_ATENDIMENTO',
  ).length
  const urgentWaiting = waiting.filter(
    (item) => item.prioridade === 'CRITICA' || item.prioridade === 'ALTA',
  ).length
  const finished = emergencies.filter(
    (item) => item.situacao === 'CONCLUIDO',
  ).length

  function openForm() {
    setError('')
    setOpen(true)
  }

  async function handleSave(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSubmitting(true)
    setError('')
    try {
      const saved = await hospitalApi.emergencias.criar({
        pacienteId: String(form.get('patientId')),
        profissionalId: String(form.get('professionalId')),
        dataHoraChegada: `${String(form.get('arrivedAt'))}:00`,
        prioridade: String(form.get('priority')) as PrioridadeAtendimento,
      })
      setEmergencies((current) => [saved, ...current])
      setNotice('Emergência registrada na fila de atendimento.')
      setOpen(false)
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Erro ao registrar emergência.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function changeStatus(
    emergency: AtendimentoDto,
    acao: 'iniciar' | 'concluir',
  ) {
    try {
      const saved = await hospitalApi.emergencias.alterarSituacao(
        emergency.id,
        acao,
      )
      setEmergencies((current) =>
        current.map((item) => (item.id === saved.id ? saved : item)),
      )
      setNotice(
        acao === 'iniciar'
          ? `Atendimento de ${emergency.paciente.nome} iniciado.`
          : `Atendimento de ${emergency.paciente.nome} concluído.`,
      )
    } catch (err) {
      setNotice(
        err instanceof Error ? err.message : 'Erro ao atualizar emergência.',
      )
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="PRONTO-SOCORRO"
        title="Emergências"
        description="Registre chegadas e acompanhe a fila de atendimento por prioridade."
        action={
          <button className="button" onClick={() => openForm()}>
            <span className="button-plus">+</span> Nova emergência
          </button>
        }
      />
      <section className="metric-grid compact-metrics">
        <article className="metric-card">
          <div className="metric-icon gold">◷</div>
          <div className="metric-copy">
            <span>Aguardando</span>
            <strong>{waiting.length}</strong>
            <small>Pacientes na fila</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon violet">!</div>
          <div className="metric-copy">
            <span>Alta prioridade</span>
            <strong>{urgentWaiting}</strong>
            <small>Críticas ou altas aguardando</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon blue">✚</div>
          <div className="metric-copy">
            <span>Em atendimento</span>
            <strong>{inProgress}</strong>
            <small>Avaliações em andamento</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon">✓</div>
          <div className="metric-copy">
            <span>Concluídas</span>
            <strong>{finished}</strong>
            <small>Histórico preservado</small>
          </div>
        </article>
      </section>
      {loadError && <div className="inline-notice error">{loadError}</div>}
      {notice && (
        <div className="inline-notice">
          {notice}
          <button
            className="notice-close"
            onClick={() => setNotice('')}
            aria-label="Fechar aviso"
          >
            ×
          </button>
        </div>
      )}
      {!loading &&
        (data.patients.length === 0 || data.professionals.length === 0) && (
          <div className="inline-notice error">
            Cadastre ao menos um paciente e um profissional antes de registrar
            uma emergência.
          </div>
        )}
      <section className="panel records-panel">
        <div className="panel-header records-header">
          <div>
            <h2>Fila de emergências</h2>
            <p>Ordenada por prioridade e horário de chegada.</p>
          </div>
          <SearchInput
            value={query}
            onChange={setQuery}
            placeholder="Buscar paciente ou profissional"
          />
        </div>
        <div className="list-toolbar">
          <div className="filter-tabs">
            {filters.map((value) => (
              <button
                key={value}
                className={`filter-tab ${filter === value ? 'active' : ''}`}
                onClick={() => setFilter(value)}
              >
                {value}
              </button>
            ))}
          </div>
          <span className="list-count">
            {list.length} {list.length === 1 ? 'registro' : 'registros'}
          </span>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Paciente</th>
                <th>Chegada</th>
                <th>Prioridade</th>
                <th>Profissional</th>
                <th>Status</th>
                <th aria-label="Ações" />
              </tr>
            </thead>
            <tbody>
              {list.map((item) => (
                <tr key={item.id}>
                  <td>
                    <strong className="table-primary">
                      {item.paciente.nome}
                    </strong>
                  </td>
                  <td>
                    {formatDate(item.dataHora.slice(0, 10))}{' '}
                    <span className="muted-separator">·</span>{' '}
                    {item.dataHora.slice(11, 16)}
                  </td>
                  <td>
                    <span
                      className={`status-badge ${
                        item.prioridade === 'CRITICA' ||
                        item.prioridade === 'ALTA'
                          ? 'warning'
                          : 'info'
                      }`}
                    >
                      {priorityLabel(item.prioridade)}
                    </span>
                  </td>
                  <td>{item.profissional.nome}</td>
                  <td>
                    <StatusBadge>
                      {statusLabel[item.situacao] ?? item.situacao}
                    </StatusBadge>
                  </td>
                  <td>
                    <div className="table-actions">
                      {item.situacao === 'AGUARDANDO' && (
                        <button
                          className="button ghost small complete-link"
                          onClick={() => void changeStatus(item, 'iniciar')}
                        >
                          Iniciar atendimento
                        </button>
                      )}
                      {item.situacao === 'EM_ATENDIMENTO' && (
                        <button
                          className="button ghost small complete-link"
                          onClick={() => void changeStatus(item, 'concluir')}
                        >
                          Concluir
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {!loadingList && list.length === 0 && (
                <tr>
                  <td colSpan={6}>
                    <div className="empty-state">
                      <strong>Nenhuma emergência nesta lista</strong>Novas
                      chegadas aparecerão aqui.
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="table-footer">
          <span>Críticas e altas são atendidas primeiro</span>
          <span>{waiting.length} aguardando agora</span>
        </div>
      </section>
      {open && (
        <Modal
          title="Registrar emergência"
          description="Informe o paciente, o profissional responsável e a prioridade da triagem."
          onClose={() => setOpen(false)}
        >
          <form onSubmit={(e) => void handleSave(e)}>
            <div className="form-grid">
              <label className="form-field full">
                <span>Paciente *</span>
                <select name="patientId" defaultValue="" required>
                  <option value="" disabled>
                    Selecione um paciente
                  </option>
                  {data.patients.map((patient) => (
                    <option key={patient.id} value={patient.id}>
                      {patient.name}
                    </option>
                  ))}
                </select>
              </label>
              <label className="form-field full">
                <span>Profissional responsável *</span>
                <select name="professionalId" defaultValue="" required>
                  <option value="" disabled>
                    Selecione um profissional
                  </option>
                  {data.professionals.map((person) => (
                    <option key={person.id} value={person.id}>
                      {person.name} · {person.specialty}
                    </option>
                  ))}
                </select>
              </label>
              <label className="form-field">
                <span>Chegada *</span>
                <input
                  type="datetime-local"
                  name="arrivedAt"
                  defaultValue={now()}
                  required
                />
              </label>
              <label className="form-field">
                <span>Prioridade *</span>
                <select name="priority" defaultValue="MODERADA" required>
                  {priorities.map((item) => (
                    <option key={item.value} value={item.value}>
                      {item.label}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            {error && <div className="inline-notice error">{error}</div>}
            <div className="form-actions">
              <button
                className="button secondary"
                type="button"
                onClick={() => setOpen(false)}
              >
                Cancelar
              </button>
              <button
                className="button"
                type="submit"
                disabled={
                  submitting ||
                  !data.patients.length ||
                  !data.professionals.length
                }
              >
                {submitting ? 'Salvando...' : 'Registrar emergência'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
