import { createFileRoute } from '@tanstack/react-router'
import { useEffect, useState } from 'react'
import { hospitalApi } from '../api/client'
import { mapProfessional } from '../api/mappers'
import {
  initials,
  Modal,
  PageHeading,
  SearchInput,
  useHospital,
  type Professional,
} from '../hospital'

export const Route = createFileRoute('/profissionais')({
  component: Profissionais,
})

const specialties = [
  'Clínica geral',
  'Cardiologia',
  'Neurologia',
  'Ortopedia',
  'Cirurgia geral',
  'Cirurgia cardiovascular',
  'Neurocirurgia',
]

function Profissionais() {
  const {
    data,
    loading,
    error: loadError,
    saveProfessional,
    removeProfessional,
  } = useHospital()
  const [query, setQuery] = useState('')
  const [specialty, setSpecialty] = useState('Todas as especialidades')
  const [filteredFromDb, setFilteredFromDb] = useState<Professional[] | null>(
    null,
  )
  const [open, setOpen] = useState(false)
  const [editing, setEditing] = useState<Professional | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let active = true
    if (specialty === 'Todas as especialidades') {
      setFilteredFromDb(null)
      return
    }
    hospitalApi.profissionais
      .listar(specialty)
      .then((list) => {
        if (active) setFilteredFromDb(list.map(mapProfessional))
      })
      .catch(() => {
        if (active) setFilteredFromDb(null)
      })
    return () => {
      active = false
    }
  }, [specialty, data.professionals])

  const sourceList = filteredFromDb ?? data.professionals
  const professionals = sourceList.filter((person) =>
    `${person.name} ${person.registration} ${person.specialty}`
      .toLowerCase()
      .includes(query.toLowerCase()),
  )
  const upcoming = (id: string) =>
    data.appointments.filter(
      (appointment) =>
        appointment.professionalId === id && appointment.status === 'Agendada',
    ).length

  function openForm(person?: Professional) {
    setEditing(person ?? null)
    setError('')
    setOpen(true)
  }

  async function handleSave(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSubmitting(true)
    setError('')
    try {
      await saveProfessional(
        {
          nome: String(form.get('name')).trim(),
          registro: String(form.get('registration')).trim(),
          especialidade: String(form.get('specialty')),
          unidade: String(form.get('unit')).trim(),
        },
        editing?.id,
      )
      setNotice(
        editing
          ? 'Cadastro atualizado no banco.'
          : 'Profissional cadastrado no MongoDB.',
      )
      setOpen(false)
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Erro ao salvar profissional.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleRemove(person: Professional) {
    if (
      data.appointments.some((item) => item.professionalId === person.id)
    ) {
      return setNotice(
        'Este profissional tem consultas no histórico e não pode ser removido.',
      )
    }
    if (!window.confirm(`Remover ${person.name} do cadastro?`)) return
    try {
      await removeProfessional(person.id)
      setNotice('Profissional removido.')
    } catch (err) {
      setNotice(
        err instanceof Error ? err.message : 'Erro ao remover profissional.',
      )
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="EQUIPE ASSISTENCIAL"
        title="Profissionais"
        description="Mantenha a equipe e suas especialidades organizadas para a agenda."
        action={
          <button className="button" onClick={() => openForm()}>
            <span className="button-plus">+</span> Novo profissional
          </button>
        }
      />
      <section className="metric-grid compact-metrics">
        <article className="metric-card">
          <div className="metric-icon blue">⚕</div>
          <div className="metric-copy">
            <span>Profissionais ativos</span>
            <strong>{data.professionals.length}</strong>
            <small>Equipe cadastrada</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon">✳</div>
          <div className="metric-copy">
            <span>Especialidades</span>
            <strong>
              {new Set(data.professionals.map((person) => person.specialty)).size}
            </strong>
            <small>Áreas de atendimento</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon gold">▦</div>
          <div className="metric-copy">
            <span>Consultas futuras</span>
            <strong>
              {
                data.appointments.filter((item) => item.status === 'Agendada')
                  .length
              }
            </strong>
            <small>Na agenda da unidade</small>
          </div>
        </article>
        <article className="metric-card">
          <div className="metric-icon violet">⌕</div>
          <div className="metric-copy">
            <span>Resultados</span>
            <strong>{professionals.length}</strong>
            <small>Profissionais exibidos</small>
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
      <section className="panel records-panel">
        <div className="panel-header records-header">
          <div>
            <h2>Equipe médica</h2>
            <p>Pesquise por nome, CRM ou especialidade.</p>
          </div>
          <div className="toolbar-inline">
            <SearchInput
              value={query}
              onChange={setQuery}
              placeholder="Buscar profissional"
            />
            <select
              className="filter-select"
              value={specialty}
              onChange={(event) => setSpecialty(event.target.value)}
            >
              <option value="Todas as especialidades">
                Todas as especialidades
              </option>
              {specialties.map((item) => (
                <option key={item} value={item}>
                  {item}
                </option>
              ))}
            </select>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Profissional</th>
                <th>Registro</th>
                <th>Especialidade</th>
                <th>Unidade</th>
                <th>Agenda futura</th>
                <th aria-label="Ações" />
              </tr>
            </thead>
            <tbody>
              {professionals.map((person, index) => {
                const appointments = upcoming(person.id)
                return (
                  <tr key={person.id}>
                    <td>
                      <div className="person-cell">
                        <span
                          className={`person-avatar ${index % 2 ? 'blue' : ''}`}
                        >
                          {initials(person.name.replace(/^(Dra?\.\s*)/i, ''))}
                        </span>
                        <span>
                          <strong>{person.name}</strong>
                          <small>Corpo clínico</small>
                        </span>
                      </div>
                    </td>
                    <td>{person.registration}</td>
                    <td>
                      <span className="specialty-chip">{person.specialty}</span>
                    </td>
                    <td>{person.unit}</td>
                    <td>
                      {appointments}{' '}
                      {appointments === 1 ? 'consulta' : 'consultas'}
                    </td>
                    <td>
                      <div className="table-actions">
                        <button
                          className="button ghost small"
                          onClick={() => openForm(person)}
                        >
                          Editar
                        </button>
                        <button
                          className="button ghost small delete-link"
                          onClick={() => void handleRemove(person)}
                        >
                          Remover
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
              {!loading && professionals.length === 0 && (
                <tr>
                  <td colSpan={6}>
                    <div className="empty-state">
                      <strong>Nenhum profissional encontrado</strong>Ajuste a
                      busca ou o filtro de especialidade.
                    </div>
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="table-footer">
          <span>
            Mostrando {professionals.length} de {data.professionals.length}{' '}
            profissionais
          </span>
          <span>{loading ? 'Sincronizando...' : 'Conectado ao MongoDB'}</span>
        </div>
      </section>
      {open && (
        <Modal
          title={editing ? 'Editar profissional' : 'Novo profissional'}
          description="Cadastre os dados que serão usados na agenda de consultas."
          onClose={() => setOpen(false)}
        >
          <form onSubmit={(e) => void handleSave(e)}>
            <div className="form-grid">
              <label className="form-field full">
                <span>Nome completo *</span>
                <input
                  name="name"
                  defaultValue={editing?.name}
                  placeholder="Ex.: Dra. Ana Ribeiro"
                  required
                  autoFocus
                />
              </label>
              <label className="form-field">
                <span>Registro profissional *</span>
                <input
                  name="registration"
                  defaultValue={editing?.registration}
                  placeholder="CRM 000.000"
                  required
                />
              </label>
              <label className="form-field">
                <span>Especialidade *</span>
                <select
                  name="specialty"
                  defaultValue={editing?.specialty ?? ''}
                  required
                >
                  <option value="" disabled>
                    Selecione uma especialidade
                  </option>
                  {specialties.map((item) => (
                    <option key={item} value={item}>
                      {item}
                    </option>
                  ))}
                </select>
              </label>
              <label className="form-field full">
                <span>Unidade / setor *</span>
                <input
                  name="unit"
                  defaultValue={editing?.unit}
                  placeholder="Ex.: Ambulatório A"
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
              <button className="button" type="submit" disabled={submitting}>
                {submitting
                  ? 'Salvando...'
                  : editing
                    ? 'Salvar alterações'
                    : 'Cadastrar profissional'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
