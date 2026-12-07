package dominio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Atendimento.AtendimentoEspecializado;
import Atendimento.ConsultaEspecializada;
import Atendimento.ConsultaRotina;
import Atendimento.Internacao;
import Atendimento.ProcedimentoCirurgico;
import Atendimento.Quarto;
import ENUMS.AreaAtuacao;
import ENUMS.AreaAtuacaoCirurgica;
import ENUMS.SituacaoConsulta;
import EXCECOES.ProfissionalIncompativelException;
import EXCECOES.QuartoSemVagasException;
import PESSOAS.Encaminhamento;
import PESSOAS.MedicoCirurgiao;
import PESSOAS.MedicoClinicoGeral;
import PESSOAS.MedicoEspecialista;
import PESSOAS.Paciente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes das exceções de regra de negócio lançadas pelo domínio
class ExcecoesNegocioTest {
    private Paciente paciente;
    private Paciente outroPaciente;
    private MedicoClinicoGeral clinico;
    private MedicoEspecialista cardiologista;
    private MedicoEspecialista ortopedista;
    private MedicoCirurgiao cirurgiaoGeral;
    private LocalDateTime horario;

    @BeforeEach
    void preparar() {
        paciente = new Paciente("PAC-01", "52998224725", "Ana Santos",
                LocalDate.of(1995, 5, 20), "31988776655", "ana@example.com", "Rua das Flores, 100", null);
        outroPaciente = new Paciente("PAC-02", "11144477735", "Bruno Silva",
                LocalDate.of(1990, 1, 1), "31988776656", "bruno@example.com", "Rua das Rosas, 20", null);
        clinico = new MedicoClinicoGeral("CRM-01", "Maria Paula", "31977776666", "maria@example.com");
        cardiologista = new MedicoEspecialista("CRM-02", "Carlos Silva", "31966665555",
                "carlos@example.com", AreaAtuacao.CARDIOLOGIA);
        ortopedista = new MedicoEspecialista("CRM-04", "Paulo Lima", "31944443333",
                "paulo@example.com", AreaAtuacao.ORTOPEDIA);
        cirurgiaoGeral = new MedicoCirurgiao("CRM-03", "Helena Souza", "31955554444",
                "helena@example.com", AreaAtuacaoCirurgica.CIRURGIA_GERAL);
        horario = LocalDateTime.now().plusDays(1);
    }

    // ProfissionalIncompativelException

    @Test
    @DisplayName("consulta especializada aceita especialista da área solicitada")
    void consultaEspecializadaAceitaEspecialistaDaArea() {
        assertDoesNotThrow(() -> new ConsultaEspecializada("CON-01", paciente, cardiologista,
                horario, "Avaliação cardiológica", AreaAtuacao.CARDIOLOGIA));
    }

    @Test
    @DisplayName("consulta especializada rejeita especialista de outra área")
    void consultaEspecializadaRejeitaEspecialistaDeOutraArea() {
        ProfissionalIncompativelException excecao = assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaEspecializada("CON-01", paciente, cardiologista,
                        horario, "Avaliação ortopédica", AreaAtuacao.ORTOPEDIA));
        assertTrue(excecao.getMessage().contains("ORTOPEDIA"));
    }

    @Test
    @DisplayName("consulta especializada rejeita clínico geral")
    void consultaEspecializadaRejeitaClinicoGeral() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaEspecializada("CON-01", paciente, clinico,
                        horario, "Avaliação cardiológica", AreaAtuacao.CARDIOLOGIA));
    }

    @Test
    @DisplayName("consulta especializada sem área continua sendo argumento inválido")
    void consultaEspecializadaSemAreaEhArgumentoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConsultaEspecializada("CON-01", paciente, cardiologista,
                        horario, "Avaliação", null));
    }

    @Test
    @DisplayName("consulta de rotina aceita clínico geral e rejeita os demais perfis")
    void consultaRotinaExigeClinicoGeral() {
        assertDoesNotThrow(() -> new ConsultaRotina("CON-02", paciente, clinico, horario, "Rotina"));
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaRotina("CON-02", paciente, cardiologista, horario, "Rotina"));
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ConsultaRotina("CON-02", paciente, cirurgiaoGeral, horario, "Rotina"));
    }

    @Test
    @DisplayName("atendimento especializado rejeita profissional sem a especialidade exigida")
    void atendimentoEspecializadoRejeitaProfissionalSemEspecialidade() {
        assertDoesNotThrow(() -> new AtendimentoEspecializado("ATE-01", paciente, cardiologista,
                "Avaliação", new ArrayList<>(), horario, SituacaoConsulta.AGENDADA, AreaAtuacao.CARDIOLOGIA));
        assertThrows(ProfissionalIncompativelException.class,
                () -> new AtendimentoEspecializado("ATE-01", paciente, ortopedista,
                        "Avaliação", new ArrayList<>(), horario, SituacaoConsulta.AGENDADA, AreaAtuacao.CARDIOLOGIA));
    }

    @Test
    @DisplayName("cirurgia aceita cirurgião da área e rejeita profissional não habilitado")
    void cirurgiaExigeCirurgiaoHabilitado() {
        assertDoesNotThrow(() -> new ProcedimentoCirurgico("CIR-01", paciente, cirurgiaoGeral,
                AreaAtuacaoCirurgica.CIRURGIA_GERAL, "Apendicectomia", horario));
        // clínico geral e especialista não operam
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ProcedimentoCirurgico("CIR-01", paciente, clinico,
                        AreaAtuacaoCirurgica.CIRURGIA_GERAL, "Apendicectomia", horario));
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ProcedimentoCirurgico("CIR-01", paciente, cardiologista,
                        AreaAtuacaoCirurgica.CIRURGIA_GERAL, "Apendicectomia", horario));
        // cirurgião de outra área também não
        assertThrows(ProfissionalIncompativelException.class,
                () -> new ProcedimentoCirurgico("CIR-01", paciente, cirurgiaoGeral,
                        AreaAtuacaoCirurgica.NEUROCIRURGIA, "Craniotomia", horario));
    }

    @Test
    @DisplayName("cirurgia sem descrição continua sendo argumento inválido")
    void cirurgiaSemDescricaoEhArgumentoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProcedimentoCirurgico("CIR-01", paciente, cirurgiaoGeral,
                        AreaAtuacaoCirurgica.CIRURGIA_GERAL, " ", horario));
    }

    @Test
    @DisplayName("encaminhamento rejeita especialista de outra área")
    void encaminhamentoRejeitaEspecialistaDeOutraArea() {
        Encaminhamento encaminhamento = clinico.emitirEncaminhamento(paciente, AreaAtuacao.CARDIOLOGIA, "Dor no peito");
        assertThrows(ProfissionalIncompativelException.class,
                () -> encaminhamento.setEspecialistaDestino(ortopedista));
        assertDoesNotThrow(() -> encaminhamento.setEspecialistaDestino(cardiologista));
        assertEquals(cardiologista, encaminhamento.getEspecialistaDestino());
    }

    // QuartoSemVagasException

    @Test
    @DisplayName("internar em quarto lotado lança QuartoSemVagasException e não muda a ocupação")
    void internacaoEmQuartoLotadoLancaExcecao() {
        Quarto quarto = new Quarto(101, 1, 1);
        new Internacao("INT-01", horario, horario.plusDays(2), paciente, clinico, quarto);
        assertFalse(quarto.isDisponivel());

        QuartoSemVagasException excecao = assertThrows(QuartoSemVagasException.class,
                () -> new Internacao("INT-02", horario, horario.plusDays(2), outroPaciente, clinico, quarto));

        assertTrue(excecao.getMessage().contains("1"));
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("quarto aceita internações até a capacidade máxima e rejeita a seguinte")
    void quartoAceitaAteACapacidadeMaxima() {
        Quarto quarto = new Quarto(102, 1, 2);
        assertDoesNotThrow(() -> new Internacao("INT-01", horario, horario.plusDays(2), paciente, clinico, quarto));
        assertDoesNotThrow(() -> new Internacao("INT-02", horario, horario.plusDays(2), outroPaciente, clinico, quarto));
        assertEquals(2, quarto.getOcupacaoAtual());
        assertThrows(QuartoSemVagasException.class,
                () -> new Internacao("INT-03", horario, horario.plusDays(2), paciente, clinico, quarto));
        assertEquals(2, quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("alta libera a vaga e uma nova internação deixa de lançar a exceção")
    void altaLiberaVagaParaNovaInternacao() {
        Quarto quarto = new Quarto(103, 1, 1);
        Internacao internacao = new Internacao("INT-01", horario, horario.plusDays(2), paciente, clinico, quarto);
        assertThrows(QuartoSemVagasException.class,
                () -> new Internacao("INT-02", horario, horario.plusDays(2), outroPaciente, clinico, quarto));

        internacao.darAlta(horario.plusDays(1));

        assertTrue(quarto.isDisponivel());
        assertDoesNotThrow(() -> new Internacao("INT-02", horario, horario.plusDays(2), outroPaciente, clinico, quarto));
    }
}
