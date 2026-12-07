package dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import Atendimento.AtendimentoEmergencia;
import Atendimento.ConsultaRotina;
import Atendimento.ProcedimentoCirurgico;
import ENUMS.AreaAtuacaoCirurgica;
import ENUMS.PrioridadeAtendimento;
import ENUMS.SituacaoConsulta;
import ENUMS.SituacaoEmergencia;
import ENUMS.SituacaoProcedimento;
import PESSOAS.MedicoCirurgiao;
import PESSOAS.MedicoClinicoGeral;
import PESSOAS.Paciente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes das situações (máquinas de estado) dos atendimentos
class SituacaoAtendimentoTest {
    private Paciente paciente;
    private MedicoClinicoGeral clinico;
    private MedicoCirurgiao cirurgiao;
    private LocalDateTime horario;

    @BeforeEach
    void preparar() {
        paciente = new Paciente("PAC-01", "52998224725", "Ana Santos",
                LocalDate.of(1995, 5, 20), "31988776655", "ana@example.com", "Rua das Flores, 100", null);
        clinico = new MedicoClinicoGeral("CRM-01", "Maria Paula", "31977776666", "maria@example.com");
        cirurgiao = new MedicoCirurgiao("CRM-03", "Helena Souza", "31955554444",
                "helena@example.com", AreaAtuacaoCirurgica.CIRURGIA_GERAL);
        horario = LocalDateTime.of(2026, 12, 10, 9, 0);
    }

    private ConsultaRotina novaConsulta() {
        return new ConsultaRotina("CON-01", paciente, clinico, horario, "Rotina");
    }

    // consultas

    @Test
    @DisplayName("consulta nasce agendada e percorre o fluxo completo")
    void consultaFluxoCompleto() {
        ConsultaRotina consulta = novaConsulta();
        assertEquals(SituacaoConsulta.AGENDADA, consulta.getSituacao());
        consulta.confirmar();
        assertEquals(SituacaoConsulta.CONFIRMADA, consulta.getSituacao());
        consulta.iniciar();
        assertEquals(SituacaoConsulta.EM_ATENDIMENTO, consulta.getSituacao());
        consulta.concluir();
        assertEquals(SituacaoConsulta.CONCLUIDA, consulta.getSituacao());
    }

    @Test
    @DisplayName("consulta agendada não pode ser concluída sem ser iniciada")
    void consultaNaoConcluiSemIniciar() {
        ConsultaRotina consulta = novaConsulta();
        assertThrows(IllegalStateException.class, consulta::concluir);
        assertEquals(SituacaoConsulta.AGENDADA, consulta.getSituacao());
    }

    @Test
    @DisplayName("consulta concluída é estado terminal")
    void consultaConcluidaEhTerminal() {
        ConsultaRotina consulta = novaConsulta();
        consulta.iniciar();
        consulta.concluir();
        assertThrows(IllegalStateException.class, consulta::cancelar);
        assertThrows(IllegalStateException.class, consulta::confirmar);
        assertThrows(IllegalStateException.class, consulta::iniciar);
        assertEquals(SituacaoConsulta.CONCLUIDA, consulta.getSituacao());
    }

    @Test
    @DisplayName("consulta cancelada não pode ser reaberta")
    void consultaCanceladaNaoReabre() {
        ConsultaRotina consulta = novaConsulta();
        consulta.cancelar();
        assertThrows(IllegalStateException.class, consulta::confirmar);
        assertThrows(IllegalStateException.class, consulta::concluir);
        assertEquals(SituacaoConsulta.CANCELADA, consulta.getSituacao());
    }

    @Test
    @DisplayName("falta do paciente encerra a consulta")
    void consultaNaoCompareceu() {
        ConsultaRotina consulta = novaConsulta();
        consulta.registrarAusencia();
        assertEquals(SituacaoConsulta.NAO_COMPARECEU, consulta.getSituacao());
        assertThrows(IllegalStateException.class, consulta::iniciar);
    }

    @Test
    @DisplayName("observação só é permitida durante ou depois do atendimento")
    void consultaObservacaoExigeAtendimento() {
        ConsultaRotina consulta = novaConsulta();
        assertThrows(IllegalStateException.class, () -> consulta.registrarObservacao(clinico, "Cedo demais"));
        consulta.iniciar();
        consulta.registrarObservacao(clinico, "Paciente avaliada");
        assertEquals(1, consulta.getObservacoes().size());
    }

    // cirurgias

    private ProcedimentoCirurgico novaCirurgia() {
        return new ProcedimentoCirurgico("CIR-01", paciente, cirurgiao,
                AreaAtuacaoCirurgica.CIRURGIA_GERAL, "Apendicectomia", horario);
    }

    @Test
    @DisplayName("cirurgia percorre agendado, em andamento e concluído")
    void cirurgiaFluxoCompleto() {
        ProcedimentoCirurgico cirurgia = novaCirurgia();
        assertEquals(SituacaoProcedimento.AGENDADO, cirurgia.getSituacao());
        cirurgia.iniciar();
        assertEquals(SituacaoProcedimento.EM_ANDAMENTO, cirurgia.getSituacao());
        cirurgia.concluir();
        assertEquals(SituacaoProcedimento.CONCLUIDO, cirurgia.getSituacao());
    }

    @Test
    @DisplayName("cirurgia não pode ser concluída sem ter sido iniciada")
    void cirurgiaNaoConcluiSemIniciar() {
        ProcedimentoCirurgico cirurgia = novaCirurgia();
        assertThrows(IllegalStateException.class, cirurgia::concluir);
        assertEquals(SituacaoProcedimento.AGENDADO, cirurgia.getSituacao());
    }

    @Test
    @DisplayName("cirurgia concluída não pode ser cancelada")
    void cirurgiaConcluidaNaoCancela() {
        ProcedimentoCirurgico cirurgia = novaCirurgia();
        cirurgia.iniciar();
        cirurgia.concluir();
        assertThrows(IllegalStateException.class, cirurgia::cancelar);
    }

    @Test
    @DisplayName("observação pós-operatória exige cirurgia iniciada")
    void cirurgiaObservacaoPosExigeInicio() {
        ProcedimentoCirurgico cirurgia = novaCirurgia();
        assertThrows(IllegalStateException.class, () -> cirurgia.registrarObservacaoPos(cirurgiao, "Pós"));
        cirurgia.registrarObservacaoPre(cirurgiao, "Pré");
        cirurgia.iniciar();
        cirurgia.registrarObservacaoPos(cirurgiao, "Pós");
        assertEquals(1, cirurgia.getObservacoesPre().size());
        assertEquals(1, cirurgia.getObservacoesPos().size());
    }

    // emergência

    @Test
    @DisplayName("emergência exige prioridade e segue o fluxo aguardando, em atendimento, concluído")
    void emergenciaFluxo() {
        assertThrows(IllegalArgumentException.class,
                () -> new AtendimentoEmergencia("EME-01", paciente, clinico, horario, null));

        AtendimentoEmergencia emergencia = new AtendimentoEmergencia("EME-01", paciente, clinico,
                horario, PrioridadeAtendimento.CRITICA);
        assertEquals(SituacaoEmergencia.AGUARDANDO, emergencia.getSituacao());
        assertThrows(IllegalStateException.class, emergencia::concluirAvaliacao);
        emergencia.iniciarAvaliacao();
        assertEquals(SituacaoEmergencia.EM_ATENDIMENTO, emergencia.getSituacao());
        emergencia.concluirAvaliacao();
        assertEquals(SituacaoEmergencia.CONCLUIDO, emergencia.getSituacao());
        assertThrows(IllegalStateException.class, emergencia::iniciarAvaliacao);
    }
}
