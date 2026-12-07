import { createFileRoute } from '@tanstack/react-router'
import { useEffect, useState } from 'react'
import { hospitalApi } from '../api/client'
import type { CirurgiaDto, QuartoDto } from '../api/types'
import { formatDate, PageHeading, StatusBadge, useHospital } from '../hospital'

export const Route = createFileRoute('/cirurgias')({ component: Cirurgias })

const surgicalAreas = [
  'CIRURGIA_GERAL',
  'CIRURGIA_CARDIOVASCULAR',
  'NEUROCIRURGIA',
] as const

function isSurgicalArea(value: string): value is (typeof surgicalAreas)[number] {
  return surgicalAreas.some((area) => area === value)
}

const tomorrowAtNine = () => {
  const date = new Date()
  date.setDate(date.getDate() + 1)
  date.setHours(9, 0, 0, 0)
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000)
  return local.toISOString().slice(0, 16)
}

function labelSituation(value: CirurgiaDto['situacao']) {
  switch (value) {
    case 'AGENDADO': return 'Agendada'
    case 'EM_ANDAMENTO': return 'Em andamento'
    case 'CONCLUIDO': return 'Concluída'
    case 'CANCELADO': return 'Cancelada'
  }
}

function Cirurgias() {
  const { data } = useHospital()
  const [cirurgias, setCirurgias] = useState<CirurgiaDto[]>([])
  const [situacao, setSituacao] = useState('')
  const [profissionalId, setProfissionalId] = useState('')
  const [dataHoraPrevista, setDataHoraPrevista] = useState(tomorrowAtNine)
  const [duracaoMinutos, setDuracaoMinutos] = useState(60)
  const [quartosDisponiveis, setQuartosDisponiveis] = useState<QuartoDto[]>([])
  const [quartoId, setQuartoId] = useState('')
  const [pacienteId, setPacienteId] = useState('')
  const [cirurgiaoId, setCirurgiaoId] = useState('')
  const [tipoCirurgia, setTipoCirurgia] = useState<(typeof surgicalAreas)[number]>('CIRURGIA_GERAL')
  const [descricao, setDescricao] = useState('')
  const [carregando, setCarregando] = useState(true)
  const [carregandoSalas, setCarregandoSalas] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const [atualizarSalas, setAtualizarSalas] = useState(0)

  const cirurgioes = data.professionals.filter((profissional) =>
    profissional.specialty.toUpperCase().includes('CIRURGIA'),
  )

  useEffect(() => {
    let active = true
    setCarregando(true)
    hospitalApi.cirurgias
      .listar({
        situacao: situacao || undefined,
        profissionalId: profissionalId || undefined,
        ordenarPor: 'dataHora',
      })
      .then((registros) => { if (active) setCirurgias(registros) })
      .catch((failure: unknown) => {
        if (active) setErro(failure instanceof Error ? failure.message : 'Não foi possível carregar as cirurgias.')
      })
      .finally(() => { if (active) setCarregando(false) })
    return () => { active = false }
  }, [situacao, profissionalId])

  useEffect(() => {
    let active = true
    if (!dataHoraPrevista || duracaoMinutos < 1) {
      setQuartosDisponiveis([])
      setQuartoId('')
      return
    }
    setCarregandoSalas(true)
    hospitalApi.quartos
      .listar({
        tipo: 'CIRURGIA',
        disponivel: true,
        dataHoraInicio: `${dataHoraPrevista}:00`,
        duracaoMinutos,
      })
      .then((salas) => {
        if (!active) return
        setQuartosDisponiveis(salas)
        setQuartoId((current) => salas.some((sala) => sala.numeroId === current)
          ? current
          : salas[0]?.numeroId ?? '')
      })
      .catch((failure: unknown) => {
        if (active) {
          setQuartosDisponiveis([])
          setQuartoId('')
          setErro(failure instanceof Error ? failure.message : 'Não foi possível consultar as salas livres.')
        }
      })
      .finally(() => { if (active) setCarregandoSalas(false) })
    return () => { active = false }
  }, [dataHoraPrevista, duracaoMinutos, atualizarSalas])

  async function agendar(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSalvando(true)
    setErro('')
    setAviso('')
    try {
      const criada = await hospitalApi.cirurgias.criar({
        pacienteId,
        profissionalId: cirurgiaoId,
        quartoId,
        tipoCirurgia,
        descricao: descricao.trim(),
        dataHoraPrevista: `${dataHoraPrevista}:00`,
        duracaoMinutos,
      })
      setAviso('Cirurgia agendada e sala reservada para o horário informado.')
      if (!situacao || situacao === 'AGENDADO') {
        setCirurgias((current) => [criada, ...current]
          .sort((a, b) => a.dataHora.localeCompare(b.dataHora)))
      }
      setDescricao('')
      setAtualizarSalas((current) => current + 1)
    } catch (failure) {
      setErro(failure instanceof Error ? failure.message : 'Não foi possível agendar a cirurgia.')
    } finally {
      setSalvando(false)
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="AGENDA CIRÚRGICA"
        title="Cirurgias"
        description="Agende procedimentos em salas livres e acompanhe as reservas existentes."
      />
      {erro && <div className="inline-notice error">{erro}</div>}
      {aviso && <div className="inline-notice">{aviso}</div>}

      <section className="panel">
        <div className="panel-header">
          <div>
            <h2>Novo agendamento</h2>
            <p>A disponibilidade da sala é consultada para o período escolhido.</p>
          </div>
        </div>
        <div className="panel-body">
          <form onSubmit={(event) => void agendar(event)}>
            <div className="form-grid">
              <label className="form-field">
                <span>Paciente *</span>
                <select value={pacienteId} onChange={(event) => setPacienteId(event.target.value)} required>
                  <option value="" disabled>Selecione um paciente</option>
                  {data.patients.map((paciente) => <option key={paciente.id} value={paciente.id}>{paciente.name}</option>)}
                </select>
              </label>
              <label className="form-field">
                <span>Cirurgião *</span>
                <select value={cirurgiaoId} onChange={(event) => setCirurgiaoId(event.target.value)} required>
                  <option value="" disabled>Selecione um cirurgião</option>
                  {cirurgioes.map((profissional) => <option key={profissional.id} value={profissional.id}>{profissional.name} · {profissional.specialty}</option>)}
                </select>
              </label>
              <label className="form-field">
                <span>Procedimento *</span>
                <select
                  value={tipoCirurgia}
                  onChange={(event) => {
                    const value = event.target.value
                    if (isSurgicalArea(value)) setTipoCirurgia(value)
                  }}
                >
                  {surgicalAreas.map((area) => <option key={area} value={area}>{area.replaceAll('_', ' ')}</option>)}
                </select>
              </label>
              <label className="form-field">
                <span>Data e horário *</span>
                <input type="datetime-local" value={dataHoraPrevista} onChange={(event) => setDataHoraPrevista(event.target.value)} required />
              </label>
              <label className="form-field">
                <span>Duração (minutos) *</span>
                <input type="number" min="1" value={duracaoMinutos} onChange={(event) => setDuracaoMinutos(Number(event.target.value))} required />
              </label>
              <label className="form-field">
                <span>Sala cirúrgica *</span>
                <select value={quartoId} onChange={(event) => setQuartoId(event.target.value)} required disabled={carregandoSalas || !quartosDisponiveis.length}>
                  <option value="" disabled>
                    {carregandoSalas ? 'Consultando salas...' : 'Selecione uma sala livre'}
                  </option>
                  {quartosDisponiveis.map((sala) => <option key={sala.numeroId} value={sala.numeroId}>{sala.nome ?? `Sala ${sala.numeroId}`} · {sala.setor ?? 'Centro cirúrgico'}</option>)}
                </select>
              </label>
              {!carregandoSalas && dataHoraPrevista && duracaoMinutos > 0 && quartosDisponiveis.length === 0 && (
                <p className="inline-notice error form-field full">Não há sala cirúrgica livre durante esse período.</p>
              )}
              <label className="form-field full">
                <span>Descrição *</span>
                <input value={descricao} onChange={(event) => setDescricao(event.target.value)} required />
              </label>
            </div>
            <div className="form-actions">
              <button className="button" type="submit" disabled={salvando || carregandoSalas || !quartoId || !data.patients.length || !cirurgioes.length}>
                {salvando ? 'Agendando...' : 'Agendar cirurgia'}
              </button>
            </div>
          </form>
        </div>
      </section>

      <section className="panel records-panel">
        <div className="panel-header records-header">
          <div><h2>Cirurgias agendadas</h2><p>Reservas ordenadas pela data prevista.</p></div>
          <div className="toolbar-inline">
            <select className="filter-select" aria-label="Filtrar por situação" value={situacao} onChange={(event) => setSituacao(event.target.value)}>
              <option value="">Todas as situações</option>
              <option value="AGENDADO">Agendada</option>
              <option value="EM_ANDAMENTO">Em andamento</option>
              <option value="CONCLUIDO">Concluída</option>
              <option value="CANCELADO">Cancelada</option>
            </select>
            <select className="filter-select" aria-label="Filtrar por cirurgião" value={profissionalId} onChange={(event) => setProfissionalId(event.target.value)}>
              <option value="">Todos os cirurgiões</option>
              {cirurgioes.map((profissional) => <option key={profissional.id} value={profissional.id}>{profissional.name}</option>)}
            </select>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Paciente</th><th>Profissional</th><th>Procedimento</th><th>Sala</th><th>Período</th><th>Situação</th></tr></thead>
            <tbody>
              {cirurgias.map((cirurgia) => (
                <tr key={cirurgia.id}>
                  <td><strong className="table-primary">{cirurgia.paciente.nome}</strong></td>
                  <td>{cirurgia.profissional.nome}</td>
                  <td>{cirurgia.tipoCirurgia.replaceAll('_', ' ')}</td>
                  <td>{cirurgia.quarto.nome ?? `Sala ${cirurgia.quarto.numeroId}`}</td>
                  <td>{formatDate(cirurgia.dataHora.slice(0, 10))} · {cirurgia.dataHora.slice(11, 16)}–{cirurgia.dataHoraFimPrevista.slice(11, 16)}</td>
                  <td><StatusBadge>{labelSituation(cirurgia.situacao)}</StatusBadge></td>
                </tr>
              ))}
              {!carregando && cirurgias.length === 0 && <tr><td colSpan={6}><div className="empty-state"><strong>Nenhuma cirurgia encontrada</strong>Ajuste os filtros ou agende um procedimento.</div></td></tr>}
            </tbody>
          </table>
        </div>
        <div className="table-footer"><span>{cirurgias.length} cirurgia(s)</span>{carregando && <span>Carregando...</span>}</div>
      </section>
    </>
  )
}
