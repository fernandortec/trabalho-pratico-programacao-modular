package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Internacao;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.InternacaoRepositorio;
import br.pucminas.hospital.repositorio.QuartoRepositorio;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes unitários da disponibilidade e ocupação dos quartos
class QuartoServicoTest {
    private QuartoRepositorio quartos;
    private InternacaoRepositorio internacoes;
    private AtendimentoComplementarRepositorio atendimentos;
    private QuartoServico servico;

    @BeforeEach
    void preparar() {
        quartos = mock(QuartoRepositorio.class);
        internacoes = mock(InternacaoRepositorio.class);
        atendimentos = mock(AtendimentoComplementarRepositorio.class);
        servico = new QuartoServico(quartos, internacoes, atendimentos,
                mock(AgendaServico.class));
        when(quartos.save(any(Quarto.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private static Quarto quarto(String id, int capacidade) {
        Quarto quarto = new Quarto();
        quarto.setNumeroId(id);
        quarto.setAndar(1);
        quarto.setCapacidadeMax(capacidade);
        return quarto;
    }

    private void ocupar(String quartoId, int pacientes) {
        when(internacoes.findByQuartoNumeroIdAndDataEfetivaAltaIsNull(quartoId))
                .thenReturn(java.util.Collections.nCopies(pacientes, new Internacao()));
    }

    @Test
    @DisplayName("listagem calcula a ocupação pelas internações sem alta e marca disponibilidade")
    void listagemCalculaOcupacao() {
        Quarto vazio = quarto("q1", 2);
        Quarto lotado = quarto("q2", 1);
        Quarto parcial = quarto("q3", 3);
        when(quartos.findAll()).thenReturn(List.of(vazio, lotado, parcial));
        ocupar("q1", 0);
        ocupar("q2", 1);
        ocupar("q3", 2);

        List<Quarto> lista = servico.listar();

        assertEquals(0, lista.get(0).getOcupacaoAtual());
        assertEquals(1, lista.get(1).getOcupacaoAtual());
        assertEquals(2, lista.get(2).getOcupacaoAtual());
        assertTrue(vazio.getDisponivel());
        assertFalse(lotado.getDisponivel());
        assertTrue(parcial.getDisponivel());
    }

    @Test
    @DisplayName("quarto desabilitado não aparece como disponível mesmo com vagas")
    void quartoDesabilitadoNaoEhDisponivel() {
        Quarto desabilitado = quarto("q1", 2);
        desabilitado.setDisponivel(false);
        when(quartos.findAll()).thenReturn(List.of(desabilitado));
        ocupar("q1", 0);

        assertFalse(servico.listar().get(0).getDisponivel());
    }

    @Test
    @DisplayName("quantidade de quartos disponíveis e ocupados bate com a ocupação")
    void contagemDisponiveisEOcupados() {
        when(quartos.findAll()).thenReturn(List.of(quarto("q1", 1), quarto("q2", 1), quarto("q3", 2)));
        ocupar("q1", 1);
        ocupar("q2", 0);
        ocupar("q3", 1);

        List<Quarto> lista = servico.listar();

        assertEquals(2, lista.stream().filter(Quarto::getDisponivel).count());
        assertEquals(1, lista.stream().filter(q -> !q.getDisponivel()).count());
    }

    @Test
    @DisplayName("quarto inexistente lança RecursoNaoEncontradoException")
    void quartoInexistente() {
        when(quartos.findById("q9")).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.buscarPorId("q9"));
    }

    @Test
    @DisplayName("capacidade não pode ser reduzida abaixo da ocupação atual")
    void capacidadeMenorQueOcupacao() {
        Quarto existente = quarto("q1", 3);
        when(quartos.buscarParaAtualizar("q1")).thenReturn(Optional.of(existente));
        ocupar("q1", 2);

        Quarto dados = quarto("q1", 1);

        assertThrows(IllegalStateException.class, () -> servico.atualizar("q1", dados));
        verify(quartos, never()).save(any(Quarto.class));
        assertEquals(3, existente.getCapacidadeMax());
    }

    @Test
    @DisplayName("capacidade pode ser reduzida até a ocupação atual")
    void capacidadeIgualOcupacao() {
        Quarto existente = quarto("q1", 3);
        when(quartos.buscarParaAtualizar("q1")).thenReturn(Optional.of(existente));
        ocupar("q1", 2);

        Quarto atualizado = servico.atualizar("q1", quarto("q1", 2));

        assertEquals(2, atualizado.getCapacidadeMax());
        assertFalse(atualizado.getDisponivel());
    }
}
