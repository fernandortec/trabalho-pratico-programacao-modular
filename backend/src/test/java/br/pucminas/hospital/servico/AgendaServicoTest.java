package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import EXCECOES.AtendimentoIndisponivelException;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.modelo.Paciente;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgendaServicoTest {
    private ConsultaRepositorio consultas;
    private AtendimentoComplementarRepositorio atendimentos;
    private AgendaServico agenda;
    private LocalDateTime inicio;

    @BeforeEach
    void preparar() {
        consultas = mock(ConsultaRepositorio.class);
        atendimentos = mock(AtendimentoComplementarRepositorio.class);
        agenda = new AgendaServico(consultas, atendimentos);
        inicio = LocalDateTime.of(2026, 12, 7, 9, 0);
        when(consultas.findByDataHora(inicio)).thenReturn(List.of());
    }

    @Test
    void cirurgiaConflitaComPacienteOuProfissionalNaMesmaHora() {
        AtendimentoComplementar cirurgia = cirurgia(inicio, 60, "q1", "p1", "m2", "AGENDADO");
        when(atendimentos.findByTipo("CIRURGIA")).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarHorarioLivre("p1", "m3", inicio, null));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> agenda.validarHorarioLivre("p2", "m2", inicio, null));
    }

    @Test
    void salaUsaIntervalosSemiAbertosEIgnoraCirurgiasEncerradas() {
        AtendimentoComplementar agendada = cirurgia(inicio, 60, "q1", "p1", "m1", "AGENDADO");
        when(atendimentos.findByTipo("CIRURGIA")).thenReturn(List.of(agendada));

        assertFalse(agenda.salaDisponivel("q1", inicio.plusMinutes(59), 15));
        assertTrue(agenda.salaDisponivel("q1", inicio.plusHours(1), 15));

        agendada.setSituacao("CANCELADO");
        assertTrue(agenda.salaDisponivel("q1", inicio.plusMinutes(30), 15));
    }

    @Test
    void emergenciasNaoOcupamAgendaDeConsultasOuSalas() {
        AtendimentoComplementar emergencia = new AtendimentoComplementar();
        emergencia.setTipo("EMERGENCIA");
        emergencia.setDataHora(inicio);
        emergencia.setSituacao("AGUARDANDO");
        when(atendimentos.findByTipo("CIRURGIA")).thenReturn(List.of());
        when(atendimentos.findByTipo("EMERGENCIA")).thenReturn(List.of(emergencia));

        agenda.validarHorarioLivre("p1", "m1", inicio, null);
        assertTrue(agenda.salaDisponivel("q1", inicio, 60));
        verify(atendimentos, never()).findByTipo("EMERGENCIA");
    }

    private static AtendimentoComplementar cirurgia(LocalDateTime dataHora, int duracao,
            String quartoId, String pacienteId, String profissionalId, String situacao) {
        Quarto quarto = new Quarto();
        quarto.setNumeroId(quartoId);
        Paciente paciente = new Paciente();
        paciente.setId(pacienteId);
        paciente.setNome("Paciente de teste");
        ProfissionalSaude profissional = new ProfissionalSaude();
        profissional.setId(profissionalId);
        profissional.setNome("Profissional de teste");
        AtendimentoComplementar cirurgia = new AtendimentoComplementar();
        cirurgia.setTipo("CIRURGIA");
        cirurgia.setDataHora(dataHora);
        cirurgia.setDuracaoMinutos(duracao);
        cirurgia.setQuarto(quarto);
        cirurgia.setPaciente(paciente);
        cirurgia.setProfissional(profissional);
        cirurgia.setSituacao(situacao);
        return cirurgia;
    }
}
