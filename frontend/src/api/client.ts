import type {
  AltaRequisicaoDto,
  AtendimentoDto,
  CirurgiaRequisicaoDto,
  ConsultaDto,
  ConsultaRequisicaoDto,
  EmergenciaRequisicaoDto,
  ErroRespostaDto,
  HistoricoRespostaDto,
  IndicadoresDto,
  InternacaoDto,
  InternacaoRequisicaoDto,
  PacienteDto,
  PacienteRequisicaoDto,
  ProfissionalSaudeDto,
  ProfissionalSaudeRequisicaoDto,
  QuartoDto,
  QuartoRequisicaoDto,
} from './types'

const API_BASE_URL = (
  import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
).replace(/\/$/, '')

export class ApiError extends Error {
  status: number
  details: string[]

  constructor(message: string, status: number, details: string[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.details = details
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...init?.headers,
    },
  })

  if (!response.ok) {
    let message = `Erro ${response.status} ao comunicar com o servidor.`
    let details: string[] = []
    try {
      const body = (await response.json()) as Partial<ErroRespostaDto>
      if (body.mensagem) {
        message = body.detalhes?.length
          ? `${body.mensagem}: ${body.detalhes.join('; ')}`
          : body.mensagem
      }
      if (Array.isArray(body.detalhes)) details = body.detalhes
    } catch {
      // Ignore non-JSON error bodies
    }
    throw new ApiError(message, response.status, details)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}

export const hospitalApi = {
  pacientes: {
    listar: () => request<PacienteDto[]>('/pacientes'),
    criar: (dados: PacienteRequisicaoDto) =>
      request<PacienteDto>('/pacientes', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    atualizar: (id: string, dados: PacienteRequisicaoDto) =>
      request<PacienteDto>(`/pacientes/${id}`, {
        method: 'PUT',
        body: JSON.stringify(dados),
      }),
    remover: (id: string) =>
      request<void>(`/pacientes/${id}`, { method: 'DELETE' }),
    historico: (id: string) =>
      request<HistoricoRespostaDto>(`/pacientes/${id}/historico`),
  },
  profissionais: {
    listar: (especialidade?: string) => {
      const query =
        especialidade && especialidade !== 'Todas as especialidades'
          ? `?especialidade=${encodeURIComponent(especialidade)}`
          : ''
      return request<ProfissionalSaudeDto[]>(`/profissionais${query}`)
    },
    criar: (dados: ProfissionalSaudeRequisicaoDto) =>
      request<ProfissionalSaudeDto>('/profissionais', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    atualizar: (id: string, dados: ProfissionalSaudeRequisicaoDto) =>
      request<ProfissionalSaudeDto>(`/profissionais/${id}`, {
        method: 'PUT',
        body: JSON.stringify(dados),
      }),
    remover: (id: string) =>
      request<void>(`/profissionais/${id}`, { method: 'DELETE' }),
  },
  consultas: {
    listar: () => request<ConsultaDto[]>('/consultas'),
    criar: (dados: ConsultaRequisicaoDto) =>
      request<ConsultaDto>('/consultas', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    atualizar: (id: string, dados: ConsultaRequisicaoDto) =>
      request<ConsultaDto>(`/consultas/${id}`, {
        method: 'PUT',
        body: JSON.stringify(dados),
      }),
    alterarSituacao: (
      id: string,
      acao: 'confirmar' | 'iniciar' | 'concluir' | 'cancelar' | 'ausencia',
    ) =>
      request<ConsultaDto>(`/consultas/${id}/${acao}`, { method: 'PATCH' }),
  },
  quartos: {
    listar: () => request<QuartoDto[]>('/quartos'),
    criar: (dados: QuartoRequisicaoDto) =>
      request<QuartoDto>('/quartos', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    atualizar: (numeroId: string, dados: QuartoRequisicaoDto) =>
      request<QuartoDto>(`/quartos/${numeroId}`, {
        method: 'PUT',
        body: JSON.stringify(dados),
      }),
    remover: (numeroId: string) =>
      request<void>(`/quartos/${numeroId}`, { method: 'DELETE' }),
  },
  internacoes: {
    listar: () => request<InternacaoDto[]>('/internacoes'),
    criar: (dados: InternacaoRequisicaoDto) =>
      request<InternacaoDto>('/internacoes', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    atualizar: (id: string, dados: InternacaoRequisicaoDto) =>
      request<InternacaoDto>(`/internacoes/${id}`, {
        method: 'PUT',
        body: JSON.stringify(dados),
      }),
    darAlta: (id: string, dados: AltaRequisicaoDto) =>
      request<InternacaoDto>(`/internacoes/${id}/alta`, {
        method: 'PATCH',
        body: JSON.stringify(dados),
      }),
  },
  emergencias: {
    listar: () => request<AtendimentoDto[]>('/emergencias'),
    criar: (dados: EmergenciaRequisicaoDto) =>
      request<AtendimentoDto>('/emergencias', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    alterarSituacao: (id: string, acao: 'iniciar' | 'concluir') =>
      request<AtendimentoDto>(`/emergencias/${id}/${acao}`, {
        method: 'PATCH',
      }),
  },
  cirurgias: {
    listar: () => request<AtendimentoDto[]>('/cirurgias'),
    criar: (dados: CirurgiaRequisicaoDto) =>
      request<AtendimentoDto>('/cirurgias', {
        method: 'POST',
        body: JSON.stringify(dados),
      }),
    alterarSituacao: (id: string, acao: 'iniciar' | 'concluir' | 'cancelar') =>
      request<AtendimentoDto>(`/cirurgias/${id}/${acao}`, {
        method: 'PATCH',
      }),
  },
  indicadores: {
    gerar: (inicio?: string, fim?: string) => {
      const params = new URLSearchParams()
      if (inicio) params.set('inicio', inicio)
      if (fim) params.set('fim', fim)
      const query = params.toString()
      return request<IndicadoresDto>(`/indicadores${query ? `?${query}` : ''}`)
    },
  },
}
