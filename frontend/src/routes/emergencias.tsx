import { createFileRoute } from '@tanstack/react-router'
import { useEffect, useState } from 'react'
import { hospitalApi } from '../api/client'
import type { EmergenciaDto, SituacaoEmergencia } from '../api/types'
import { formatDate, PageHeading, StatusBadge, useHospital } from '../hospital'

export const Route = createFileRoute('/emergencias')({ component: Emergencias })

const prioridadeLabel = {
  CRITICA: 'Crítica',
  ALTA: 'Alta',
  MODERADA: 'Moderada',
  BAIXA: 'Baixa',
} as const

const situacaoLabel: Record<SituacaoEmergencia, string> = {
  AGUARDANDO: 'Aguardando',
  EM_ATENDIMENTO: 'Em atendimento',
  CONCLUIDO: 'Concluída',
}

function Emergencias() {
  const { data } = useHospital()
  const [registros, setRegistros] = useState<EmergenciaDto[]>([])
  const [situacao, setSituacao] = useState<SituacaoEmergencia | ''>('')
  const [profissionalId, setProfissionalId] = useState('')
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  useEffect(() => {
    let active = true
    setCarregando(true)
    setErro('')
    hospitalApi.emergencias
      .listar({
        situacao: situacao || undefined,
        profissionalId: profissionalId || undefined,
        ordenarPor: 'prioridade',
      })
      .then((items) => { if (active) setRegistros(items) })
      .catch((failure: unknown) => {
        if (active) setErro(failure instanceof Error ? failure.message : 'Não foi possível carregar as emergências.')
      })
      .finally(() => { if (active) setCarregando(false) })
    return () => { active = false }
  }, [situacao, profissionalId])

  return (
    <>
      <PageHeading
        eyebrow="TRIAGEM E PRIORIDADE"
        title="Emergências"
        description="A fila é ordenada da maior para a menor prioridade; empates seguem a ordem de chegada."
      />
      {erro && <div className="inline-notice error">{erro}</div>}
      <section className="panel records-panel">
        <div className="panel-header records-header">
          <div><h2>Fila de emergência</h2><p>Prioridade: crítica, alta, moderada e baixa.</p></div>
          <div className="toolbar-inline">
            <select className="filter-select" aria-label="Filtrar por situação" value={situacao} onChange={(event) => {
              const value = event.target.value
              setSituacao(value === 'AGUARDANDO' || value === 'EM_ATENDIMENTO' || value === 'CONCLUIDO' ? value : '')
            }}>
              <option value="">Todas as situações</option>
              <option value="AGUARDANDO">Aguardando</option>
              <option value="EM_ATENDIMENTO">Em atendimento</option>
              <option value="CONCLUIDO">Concluída</option>
            </select>
            <select className="filter-select" aria-label="Filtrar por profissional" value={profissionalId} onChange={(event) => setProfissionalId(event.target.value)}>
              <option value="">Todos os profissionais</option>
              {data.professionals.map((profissional) => <option key={profissional.id} value={profissional.id}>{profissional.name}</option>)}
            </select>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Prioridade</th><th>Paciente</th><th>Profissional</th><th>Chegada</th><th>Situação</th></tr></thead>
            <tbody>
              {registros.map((emergencia) => (
                <tr key={emergencia.id}>
                  <td><span className="specialty-chip">{prioridadeLabel[emergencia.prioridade]}</span></td>
                  <td><strong className="table-primary">{emergencia.paciente.nome}</strong></td>
                  <td>{emergencia.profissional.nome}</td>
                  <td>{formatDate(emergencia.dataHora.slice(0, 10))} · {emergencia.dataHora.slice(11, 16)}</td>
                  <td><StatusBadge>{situacaoLabel[emergencia.situacao]}</StatusBadge></td>
                </tr>
              ))}
              {!carregando && registros.length === 0 && <tr><td colSpan={5}><div className="empty-state"><strong>Nenhuma emergência encontrada</strong>Não há registros para os filtros selecionados.</div></td></tr>}
            </tbody>
          </table>
        </div>
        <div className="table-footer"><span>{registros.length} emergência(s)</span>{carregando && <span>Carregando...</span>}</div>
      </section>
    </>
  )
}
