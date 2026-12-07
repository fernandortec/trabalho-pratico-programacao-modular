import { createFileRoute } from '@tanstack/react-router'
import { useEffect, useState } from 'react'
import { hospitalApi } from '../api/client'
import type { AreaAtuacaoCirurgica, AtendimentoDto } from '../api/types'
import {
  formatDate,
  Modal,
  PageHeading,
  SearchInput,
  StatusBadge,
  useHospital,
} from '../hospital'

export const Route = createFileRoute('/cirurgias')({ component: Cirurgias })

const surgeryTypes: { value: AreaAtuacaoCirurgica; label: string }[] = [
  { value: 'CIRURGIA_GERAL', label: 'Cirurgia geral' },
  { value: 'CIRURGIA_CARDIOVASCULAR', label: 'Cirurgia cardiovascular' },
  { value: 'NEUROCIRURGIA', label: 'Neurocirurgia' },
]
const statusLabel: Record<string, string> = {
  AGENDADO: 'Agendada',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDO: 'Concluída',
  CANCELADO: 'Cancelada',
}
const filters = [
  'Todas',
  'Agendada',
  'Em andamento',
  'Concluída',
  'Cancelada',
] as const

const tomorrowMorning = () => {
  const date = new Date()
  date.setDate(date.getDate() + 1)
  return `${date.toLocaleDateString('en-CA')}T08:00`
}

function normalize(value: string) {
  return value
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .trim()
    .toUpperCase()
    .replace(/[\s-]+/g, '_')
}

function typeLabel(value: AreaAtuacaoCirurgica | null) {
  return surgeryTypes.find((item) => item.value === value)?.label ?? '—'
}

function formatDateTime(value: string) {
  return `${formatDate(value.slice(0, 10))} · ${value.slice(11, 16)}`
}

function Cirurgias() {
  const { data, loading } = useHospital()
  const [surgeries, setSurgeries] = useState<AtendimentoDto[]>([])
  const [loadingList, setLoadingList] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState<(typeof filters)[number]>('Todas')
  const [open, setOpen] = useState(false)
  const [surgeryType, setSurgeryType] =
    useState<AreaAtuacaoCirurgica>('CIRURGIA_GERAL')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    hospitalApi.cirurgias
      .listar()
      .then(setSurgeries)
      .catch((err) =>
        setLoadError(
          err instanceof Error
            ? err.message
            : 'Não foi possível carregar as cirurgias.',
        ),
      )
      .finally(() => setLoadingList(false))
  }, [])

  const list = [...surgeries]
    .filter(
      (item) => filter === 'Todas' || statusLabel[item.situacao] === filter,
    )
    .filter((item) =>
      `${item.paciente.nome} ${item.profissional.nome} ${item.descricao ?? ''}`
        .toLowerCase()
        .includes(query.toLowerCase()),
    )
    .sort((a, b) => {
      const order: Record<string, number> = {
        EM_ANDAMENTO: 0,
        AGENDADO: 1,
        CONCLUIDO: 2,
        CANCELADO: 3,
      }
      const byStatus = (order[a.situacao] ?? 4) - (order[b.situacao] ?? 4)
      return (
        byStatus ||
        (a.situacao === 'AGENDADO'
          ? a.dataHora.localeCompare(b.dataHora)
          : b.dataHora.localeCompare(a.dataHora))
      )
    })
  const scheduled = surgeries.filter(
    (item) => item.situacao === 'AGENDADO',
  ).length
  const inProgress = surgeries.filter(
    (item) => item.situacao === 'EM_ANDAMENTO',
  ).length
  const finished = surgeries.filter(
    (item) => item.situacao === 'CONCLUIDO',
  ).length
  const surgeons = data.professionals.filter((person) =>
    surgeryTypes.some((type) => type.value === normalize(person.specialty)),
  )
  const availableSurgeons = surgeons.filter(
    (person) => normalize(person.specialty) === surgeryType,
  )

  function openForm() {
    setError('')
    setSurgeryType('CIRURGIA_GERAL')
    setOpen(true)
  }

  async function handleSave(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSubmitting(true)
    setError('')
    try {
      const saved = await hospitalApi.cirurgias.criar({
        pacienteId: String(form.get('patientId')),
        profissionalId: String(form.get('professionalId')),
        tipoCirurgia: surgeryType,
        descricao: String(form.get('description')).trim(),
        dataHoraPrevista: `${String(form.get('scheduledAt'))}:00`,
      })
      setSurgeries((current) => [saved, ...current])
      setNotice('Cirurgia agendada com sucesso.')
      setOpen(false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Erro ao agendar cirurgia.')
    } finally {
      setSubmitting(false)
    }
  }

  async function changeStatus(
    surgery: AtendimentoDto,
    acao: 'iniciar' | 'concluir' | 'cancelar',
  ) {
    try {
      const saved = await hospitalApi.cirurgias.alterarSituacao(
        surgery.id,
        acao,
      )
      setSurgeries((current) =>
        current.map((item) => (item.id === saved.id ? saved : item)),
      )
      setNotice(
        acao === 'iniciar'
          ? `Cirurgia de ${surgery.paciente.nome} iniciada.`
          : acao === 'concluir'
            ? `Cirurgia de ${surgery.paciente.nome} concluída.`
            : `Cirurgia de ${surgery.paciente.nome} cancelada e mantida no histórico.`,
      )
    } catch (err) {
      setNotice(
        err instanceof Error ? err.message : 'Erro ao atualizar cirurgia.',
      )
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="CENTRO CIRÚRGICO"
        title="Cirurgias"
        description="Agende procedimentos e acompanhe cada cirurgia do início à conclusão."
        action={
          <button className="button" onClick={() => openForm()}>
            <span className="button-plus">+</span> Agendar cirurgia
          </button>
        }
      />
      <section className="metric-grid compact-metrics">
        <article className="metric-card">
          <div className="metric-icon blue">▦</div>
          <div className="metric-copy">
            <span>Agendadas</span>
            <strong>{scheduled}</strong>
            <small>Aguardando início</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon gold">✂</div>
          <div className="metric-copy">
            <span>Em andamento</span>
            <strong>{inProgress}</strong>
            <small>Procedimentos em curso</small>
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
        <article className="metric-card">
          <div className="metric-icon violet">⚕</div>
          <div className="metric-copy">
            <span>Cirurgiões</span>
            <strong>{surgeons.length}</strong>
            <small>Profissionais habilitados</small>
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
      {!loading && (data.patients.length === 0 || surgeons.length === 0) && (
        <div className="inline-notice error">
          Cadastre ao menos um paciente e um cirurgião antes de agendar uma
          cirurgia.
        </div>
      )}
      <section className="panel records-panel">
        <div className="panel-header records-header">
          <div>
            <h2>Agenda cirúrgica</h2>
            <p>O cirurgião precisa ser da área do procedimento.</p>
          </div>
          <SearchInput
            value={query}
            onChange={setQuery}
            placeholder="Buscar paciente, cirurgião ou procedimento"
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
            {list.length} {list.length === 1 ? 'cirurgia' : 'cirurgias'}
          </span>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Paciente</th>
                <th>Previsão</th>
                <th>Procedimento</th>
                <th>Cirurgião</th>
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
                    {formatDateTime(item.dataHora)}
                    {item.dataHoraEfetiva && (
                      <small className="sub-cell">
                        Início em {formatDateTime(item.dataHoraEfetiva)}
                      </small>
                    )}
                  </td>
                  <td>
                    {item.descricao}
                    <small className="sub-cell">
                      {typeLabel(item.tipoCirurgia)}
                    </small>
                  </td>
                  <td>{item.profissional.nome}</td>
                  <td>
                    <StatusBadge>
                      {statusLabel[item.situacao] ?? item.situacao}
                    </StatusBadge>
                  </td>
                  <td>
                    <div className="table-actions">
                      {item.situacao === 'AGENDADO' && (
                        <>
                          <button
                            className="button ghost small complete-link"
                            onClick={() => void changeStatus(item, 'iniciar')}
                          >
                            Iniciar
                          </button>
                          <button
                            className="button ghost small delete-link"
                            onClick={() => void changeStatus(item, 'cancelar')}
                          >
                            Cancelar
                          </button>
                        </>
                      )}
                      {item.situacao === 'EM_ANDAMENTO' && (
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
                      <strong>Nenhuma cirurgia nesta lista</strong>Novos
                      agendamentos aparecerão aqui.
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="table-footer">
          <span>Cancelamentos ficam no histórico do paciente</span>
          <span>{inProgress} em andamento agora</span>
        </div>
      </section>
      {open && (
        <Modal
          title="Agendar cirurgia"
          description="Escolha o tipo de procedimento e um cirurgião da mesma área."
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
              <label className="form-field">
                <span>Tipo de cirurgia *</span>
                <select
                  value={surgeryType}
                  onChange={(event) =>
                    setSurgeryType(event.target.value as AreaAtuacaoCirurgica)
                  }
                  required
                >
                  {surgeryTypes.map((item) => (
                    <option key={item.value} value={item.value}>
                      {item.label}
                    </option>
                  ))}
                </select>
              </label>
              <label className="form-field">
                <span>Cirurgião *</span>
                <select
                  key={surgeryType}
                  name="professionalId"
                  defaultValue=""
                  required
                >
                  <option value="" disabled>
                    {availableSurgeons.length
                      ? 'Selecione um cirurgião'
                      : 'Nenhum cirurgião desta área'}
                  </option>
                  {availableSurgeons.map((person) => (
                    <option key={person.id} value={person.id}>
                      {person.name}
                    </option>
                  ))}
                </select>
              </label>
              <label className="form-field full">
                <span>Data e horário previstos *</span>
                <input
                  type="datetime-local"
                  name="scheduledAt"
                  defaultValue={tomorrowMorning()}
                  required
                />
              </label>
              <label className="form-field full">
                <span>Descrição do procedimento *</span>
                <textarea
                  name="description"
                  placeholder="Ex.: Apendicectomia videolaparoscópica"
                  required
                />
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
                disabled={submitting || !data.patients.length}
              >
                {submitting ? 'Salvando...' : 'Confirmar agendamento'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
