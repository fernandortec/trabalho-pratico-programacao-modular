package br.pucminas.hospital.servico;

import java.util.List;
import java.time.LocalDateTime;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.modelo.TipoQuarto;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.QuartoRepositorio;

@Service
public class QuartoServico {

    private final QuartoRepositorio repositorio;
    private final br.pucminas.hospital.repositorio.InternacaoRepositorio internacoes;
    private final AtendimentoComplementarRepositorio atendimentos;
    private final AgendaServico agenda;

    public QuartoServico(QuartoRepositorio repositorio,
            br.pucminas.hospital.repositorio.InternacaoRepositorio internacoes,
            AtendimentoComplementarRepositorio atendimentos, AgendaServico agenda) {
        this.repositorio = repositorio;
        this.internacoes = internacoes;
        this.atendimentos = atendimentos;
        this.agenda = agenda;
    }

    public List<Quarto> listar() {
        return listar(null, null, null, null);
    }

    public List<Quarto> listar(TipoQuarto tipo, Boolean disponivel,
            LocalDateTime dataHoraInicio, Integer duracaoMinutos) {
        List<Quarto> quartos = repositorio.findAll();
        quartos.forEach(this::preencherOcupacao);
        Predicate<Quarto> filtro = quarto -> true;
        if (tipo != null) filtro = filtro.and(quarto -> quarto.getTipo() == tipo);
        if (disponivel != null) filtro = filtro.and(quarto -> quarto.getDisponivel().equals(disponivel));
        if (dataHoraInicio != null) {
            if (tipo != TipoQuarto.CIRURGIA) {
                throw new IllegalArgumentException("Consulta de disponibilidade por horário exige tipo CIRURGIA.");
            }
            int duracao = duracaoMinutos == null ? 60 : duracaoMinutos;
            if (duracao < 1) throw new IllegalArgumentException("Duração deve ser maior que zero.");
            filtro = filtro.and(quarto -> quarto.isHabilitado()
                    && agenda.salaDisponivel(quarto.getNumeroId(), dataHoraInicio, duracao));
        }
        return ListaFuncional.filtrarEOrdenar(quartos, filtro, null);
    }

    public Quarto buscarPorId(String numeroId) {
        Quarto quarto = repositorio.findById(numeroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("quarto não encontrado: " + numeroId));
        preencherOcupacao(quarto);
        return quarto;
    }

    public Quarto criar(Quarto quarto) {
        // garante que é um quarto novo, mesmo que o json traga um numeroId
        quarto.setNumeroId(null);
        if (quarto.getAndar() == null) quarto.setAndar(1);
        // Persist the legacy default explicitly for newly created rooms.
        quarto.setTipo(quarto.getTipo());
        if (quarto.getTipo() == TipoQuarto.CIRURGIA) quarto.setCapacidadeMax(1);
        return repositorio.save(quarto);
    }

    public Quarto atualizar(String numeroId, Quarto dados) {
        Quarto quarto = repositorio.buscarParaAtualizar(numeroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("quarto não encontrado: " + numeroId));
        preencherOcupacao(quarto);
        TipoQuarto tipoAtualizado = dados.getTipo() == null ? quarto.getTipo() : dados.getTipo();
        if (tipoAtualizado != quarto.getTipo()
                && (quarto.getOcupacaoAtual() > 0 || possuiCirurgias(quarto.getNumeroId()))) {
            throw new IllegalStateException("A finalidade do quarto não pode mudar enquanto houver registros associados.");
        }
        if (dados.getCapacidadeMax() == null || dados.getCapacidadeMax() < quarto.getOcupacaoAtual()) {
            throw new IllegalStateException("Capacidade não pode ser menor que a ocupação atual.");
        }
        quarto.setAndar(dados.getAndar() != null ? dados.getAndar() : quarto.getAndar());
        quarto.setNome(dados.getNome());
        quarto.setSetor(dados.getSetor());
        quarto.setTipo(tipoAtualizado);
        quarto.setCapacidadeMax(tipoAtualizado == TipoQuarto.CIRURGIA ? 1 : dados.getCapacidadeMax());
        quarto.setDisponivel(dados.isHabilitado());
        return repositorio.save(quarto);
    }

    public void remover(String numeroId) {
        Quarto quarto = buscarPorId(numeroId);
        boolean possuiHistorico = internacoes.findAll().stream()
                .anyMatch(internacao -> internacao.getQuarto() != null
                        && numeroId.equals(internacao.getQuarto().getNumeroId()));
        if (possuiHistorico || possuiCirurgias(numeroId)) {
            throw new IllegalStateException("Quarto com histórico de atendimentos não pode ser removido.");
        }
        repositorio.delete(quarto);
    }
    private void preencherOcupacao(Quarto quarto) {
        quarto.setOcupacaoAtual(quarto.getTipo() == TipoQuarto.INTERNACAO
                ? internacoes.findByQuartoNumeroIdAndDataEfetivaAltaIsNull(quarto.getNumeroId()).size()
                : 0);
    }

    private boolean possuiCirurgias(String quartoId) {
        return atendimentos.findByTipo("CIRURGIA").stream()
                .anyMatch(atendimento -> atendimento.getQuarto() != null
                        && quartoId.equals(atendimento.getQuarto().getNumeroId()));
    }
}
