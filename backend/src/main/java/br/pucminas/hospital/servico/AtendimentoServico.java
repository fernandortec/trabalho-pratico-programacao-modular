package br.pucminas.hospital.servico;

import br.pucminas.hospital.dto.CirurgiaRequisicao;
import br.pucminas.hospital.dto.EmergenciaRequisicao;
import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.modelo.TipoQuarto;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.QuartoRepositorio;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AtendimentoServico {
    private final AtendimentoComplementarRepositorio repositorio;
    private final PacienteServico pacientes;
    private final ProfissionalSaudeServico profissionais;
    private final ConversorDominio conversor;
    private final AgendaServico agenda;
    private final QuartoRepositorio quartos;

    public AtendimentoServico(AtendimentoComplementarRepositorio repositorio, PacienteServico pacientes,
            ProfissionalSaudeServico profissionais, ConversorDominio conversor,
            AgendaServico agenda, QuartoRepositorio quartos) {
        this.repositorio = repositorio;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.conversor = conversor;
        this.agenda = agenda;
        this.quartos = quartos;
    }

    public List<AtendimentoComplementar> listar(String tipo) {
        return listar(tipo, null, null, null, null);
    }

    public List<AtendimentoComplementar> listar(String tipo, String pacienteId,
            String profissionalId, String situacao, String ordenarPor) {
        Predicate<AtendimentoComplementar> filtro = atendimento -> true;
        if (pacienteId != null && !pacienteId.isBlank()) {
            filtro = filtro.and(atendimento -> atendimento.getPaciente() != null
                    && pacienteId.equals(atendimento.getPaciente().getId()));
        }
        if (profissionalId != null && !profissionalId.isBlank()) {
            filtro = filtro.and(atendimento -> atendimento.getProfissional() != null
                    && profissionalId.equals(atendimento.getProfissional().getId()));
        }
        if (situacao != null && !situacao.isBlank()) {
            filtro = filtro.and(atendimento -> situacao.equals(atendimento.getSituacao()));
        }
        Comparator<AtendimentoComplementar> ordem = switch (ordenarPor == null ? "" : ordenarPor) {
            case "" -> null;
            case "dataHora" -> Comparator.comparing(AtendimentoComplementar::getDataHora,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "dataHoraDesc" -> Comparator.comparing(AtendimentoComplementar::getDataHora,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "prioridade" -> {
                if (!"EMERGENCIA".equals(tipo)) {
                    throw new IllegalArgumentException("Ordenação por prioridade só se aplica a emergências.");
                }
                yield Comparator.comparing(AtendimentoComplementar::getPrioridade,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(AtendimentoComplementar::getDataHora,
                                Comparator.nullsLast(Comparator.naturalOrder()));
            }
            default -> throw new IllegalArgumentException("Ordenação de atendimentos inválida.");
        };
        return ListaFuncional.filtrarEOrdenar(repositorio.findByTipo(tipo), filtro, ordem);
    }
    public AtendimentoComplementar buscar(String id, String tipo) {
        return repositorio.findById(id).filter(registro -> registro.getTipo().equals(tipo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("atendimento não encontrado: " + id));
    }
    public AtendimentoComplementar buscarParaAtualizar(String id, String tipo) {
        return repositorio.buscarParaAtualizar(id).filter(registro -> registro.getTipo().equals(tipo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("atendimento não encontrado: " + id));
    }
    public AtendimentoComplementar criarEmergencia(EmergenciaRequisicao dados) {
        AtendimentoComplementar registro = novo(dados.pacienteId(), dados.profissionalId(), "EMERGENCIA");
        registro.setDataHora(dados.dataHoraChegada());
        registro.setPrioridade(dados.prioridade());
        registro.setSituacao(ENUMS.SituacaoEmergencia.AGUARDANDO.name());
        conversor.atendimento(registro);
        return repositorio.save(registro);
    }
    public AtendimentoComplementar criarCirurgia(CirurgiaRequisicao dados) {
        AtendimentoComplementar registro = novo(dados.pacienteId(), dados.profissionalId(), "CIRURGIA");
        Quarto sala = quartos.findById(dados.quartoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("sala cirúrgica não encontrada: " + dados.quartoId()));
        if (sala.getTipo() != TipoQuarto.CIRURGIA) {
            throw new IllegalArgumentException("O quarto selecionado não está cadastrado como sala cirúrgica.");
        }
        if (!sala.isHabilitado()) {
            throw new EXCECOES.AtendimentoIndisponivelException("A sala cirúrgica está desabilitada.");
        }
        int duracaoMinutos = dados.duracaoEfetiva();
        registro.setDataHora(dados.dataHoraPrevista());
        registro.setQuarto(sala);
        registro.setDuracaoMinutos(duracaoMinutos);
        registro.setTipoCirurgia(dados.tipoCirurgia());
        registro.setDescricao(dados.descricao());
        registro.setSituacao(ENUMS.SituacaoProcedimento.AGENDADO.name());
        Atendimento.ProcedimentoCirurgico cirurgia = (Atendimento.ProcedimentoCirurgico) conversor.atendimento(registro);
        agenda.validarHorarioLivre(dados.pacienteId(), dados.profissionalId(), dados.dataHoraPrevista(), null);
        agenda.validarSalaDisponivel(sala.getNumeroId(), dados.dataHoraPrevista(), duracaoMinutos);
        ((PESSOAS.MedicoCirurgiao) cirurgia.getProfissional()).registrar(cirurgia);
        return repositorio.save(registro);
    }
    public AtendimentoComplementar alterarSituacao(String id, String tipo, String acao) {
        AtendimentoComplementar registro = buscarParaAtualizar(id, tipo);
        Atendimento.Atendimento atendimento = conversor.atendimento(registro);
        if (atendimento instanceof Atendimento.AtendimentoEmergencia emergencia) {
            switch (acao) {
                case "iniciar" -> emergencia.iniciarAvaliacao();
                case "concluir" -> emergencia.concluirAvaliacao();
                default -> throw new IllegalArgumentException("Ação de emergência inválida.");
            }
            registro.setSituacao(emergencia.getSituacao().name());
        } else {
            Atendimento.ProcedimentoCirurgico cirurgia = (Atendimento.ProcedimentoCirurgico) atendimento;
            switch (acao) {
                case "iniciar" -> cirurgia.iniciar();
                case "concluir" -> cirurgia.concluir();
                case "cancelar" -> cirurgia.cancelar();
                default -> throw new IllegalArgumentException("Ação de cirurgia inválida.");
            }
            registro.setSituacao(cirurgia.getSituacao().name());
            registro.setDataHoraEfetiva(cirurgia.getDataHoraEfetiva());
        }
        return repositorio.save(registro);
    }
    private AtendimentoComplementar novo(String pacienteId, String profissionalId, String tipo) {
        AtendimentoComplementar registro = new AtendimentoComplementar();
        registro.setPaciente(pacientes.buscarPorId(pacienteId));
        registro.setProfissional(profissionais.buscarPorId(profissionalId));
        registro.setTipo(tipo);
        return registro;
    }
}
