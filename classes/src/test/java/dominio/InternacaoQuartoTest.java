package dominio;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Atendimento.Internacao;
import Atendimento.Quarto;
import EXCECOES.QuartoSemVagasException;
import PESSOAS.MedicoClinicoGeral;
import PESSOAS.Paciente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes de internação e ocupação de quartos (regras do Sprint 3)
class InternacaoQuartoTest {
    private Paciente paciente;
    private Paciente outroPaciente;
    private MedicoClinicoGeral medico;
    private LocalDateTime entrada;

    @BeforeEach
    void preparar() {
        paciente = new Paciente("PAC-01", "52998224725", "Ana Santos",
                LocalDate.of(1995, 5, 20), "31988776655", "ana@example.com", "Rua das Flores, 100", null);
        outroPaciente = new Paciente("PAC-02", "11144477735", "Bruno Silva",
                LocalDate.of(1990, 1, 1), "31988776656", "bruno@example.com", "Rua das Rosas, 20", null);
        medico = new MedicoClinicoGeral("CRM-01", "Maria Paula", "31977776666", "maria@example.com");
        entrada = LocalDateTime.of(2026, 12, 1, 10, 0);
    }

    // verificação de vagas e capacidade máxima

    @Test
    @DisplayName("quarto novo começa vazio e disponível")
    void quartoNovoComecaDisponivel() {
        Quarto quarto = new Quarto(101, 1, 3);
        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(3, quarto.getCapacidadeMax());
        assertTrue(quarto.isDisponivel());
    }

    @Test
    @DisplayName("quarto rejeita número e capacidade não positivos")
    void quartoRejeitaValoresInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> new Quarto(0, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Quarto(-5, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Quarto(101, 1, 0));
    }

    @Test
    @DisplayName("internação ocupa uma vaga e deixa o quarto indisponível ao atingir a capacidade")
    void internacaoOcupaVaga() {
        Quarto quarto = new Quarto(101, 1, 2);
        new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);
        assertEquals(1, quarto.getOcupacaoAtual());
        assertTrue(quarto.isDisponivel());

        new Internacao("INT-02", entrada, entrada.plusDays(3), outroPaciente, medico, quarto);
        assertEquals(2, quarto.getOcupacaoAtual());
        assertFalse(quarto.isDisponivel());
    }

    @Test
    @DisplayName("ocupação nunca ultrapassa a capacidade máxima")
    void ocupacaoNaoUltrapassaCapacidade() {
        Quarto quarto = new Quarto(102, 1, 2);
        new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, medico, quarto);
        new Internacao("INT-02", entrada, entrada.plusDays(1), outroPaciente, medico, quarto);

        for (int tentativa = 3; tentativa <= 6; tentativa++) {
            String id = "INT-0" + tentativa;
            assertThrows(QuartoSemVagasException.class,
                    () -> new Internacao(id, entrada, entrada.plusDays(1), paciente, medico, quarto));
        }
        assertEquals(quarto.getCapacidadeMax(), quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("internação recusada não é registrada no histórico do paciente")
    void internacaoRecusadaNaoVaiParaHistorico() {
        Quarto quarto = new Quarto(103, 1, 1);
        new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, medico, quarto);

        assertThrows(QuartoSemVagasException.class,
                () -> new Internacao("INT-02", entrada, entrada.plusDays(1), outroPaciente, medico, quarto));

        assertTrue(outroPaciente.getHistorico().getInternacoes().isEmpty());
        assertEquals(1, paciente.getHistorico().getInternacoes().size());
    }

    // alta e disponibilidade

    @Test
    @DisplayName("alta registra a data efetiva, encerra a internação e libera a vaga")
    void altaLiberaVaga() {
        Quarto quarto = new Quarto(104, 1, 1);
        Internacao internacao = new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);
        assertTrue(internacao.isAtiva());
        assertNull(internacao.getDataEfetivaAlta());
        assertFalse(quarto.isDisponivel());

        LocalDateTime alta = entrada.plusDays(2);
        internacao.darAlta(alta);

        assertFalse(internacao.isAtiva());
        assertEquals(alta, internacao.getDataEfetivaAlta());
        assertEquals(0, quarto.getOcupacaoAtual());
        assertTrue(quarto.isDisponivel());
    }

    @Test
    @DisplayName("alta de um paciente libera apenas uma vaga em quarto compartilhado")
    void altaLiberaApenasUmaVaga() {
        Quarto quarto = new Quarto(105, 1, 2);
        Internacao primeira = new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);
        new Internacao("INT-02", entrada, entrada.plusDays(3), outroPaciente, medico, quarto);

        primeira.darAlta(entrada.plusDays(1));

        assertEquals(1, quarto.getOcupacaoAtual());
        assertTrue(quarto.isDisponivel());
    }

    @Test
    @DisplayName("alta duplicada é recusada e não libera vaga duas vezes")
    void altaDuplicadaEhRecusada() {
        Quarto quarto = new Quarto(106, 1, 2);
        Internacao internacao = new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);
        new Internacao("INT-02", entrada, entrada.plusDays(3), outroPaciente, medico, quarto);
        internacao.darAlta(entrada.plusDays(1));

        assertThrows(IllegalStateException.class, () -> internacao.darAlta(entrada.plusDays(2)));

        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(entrada.plusDays(1), internacao.getDataEfetivaAlta());
    }

    @Test
    @DisplayName("alta com data nula ou anterior à entrada é recusada e a internação segue ativa")
    void altaComDataInvalida() {
        Quarto quarto = new Quarto(107, 1, 1);
        Internacao internacao = new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);

        assertThrows(IllegalArgumentException.class, () -> internacao.darAlta(null));
        assertThrows(IllegalArgumentException.class, () -> internacao.darAlta(entrada.minusHours(1)));

        assertTrue(internacao.isAtiva());
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("quarto liberado pela alta pode receber nova internação")
    void quartoLiberadoRecebeNovaInternacao() {
        Quarto quarto = new Quarto(108, 1, 1);
        Internacao primeira = new Internacao("INT-01", entrada, entrada.plusDays(2), paciente, medico, quarto);
        primeira.darAlta(entrada.plusDays(1));

        assertDoesNotThrow(() -> new Internacao("INT-02", entrada.plusDays(1), entrada.plusDays(4),
                outroPaciente, medico, quarto));
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    // histórico das internações (datas e quarto utilizado)

    @Test
    @DisplayName("histórico guarda internação com datas de entrada e saída e o quarto utilizado")
    void historicoGuardaDatasEQuarto() {
        Quarto quarto = new Quarto(109, 2, 2);
        Internacao internacao = new Internacao("INT-01", entrada, entrada.plusDays(3), paciente, medico, quarto);
        internacao.darAlta(entrada.plusDays(2));

        assertEquals(1, paciente.getHistorico().getInternacoes().size());
        Internacao registrada = paciente.getHistorico().getInternacoes().get(0);
        assertEquals(entrada, registrada.getDataEntrada());
        assertEquals(entrada.plusDays(2), registrada.getDataEfetivaAlta());
        assertEquals(109, registrada.getQuarto().getNumeroId());
    }

    @Test
    @DisplayName("histórico mantém internações anteriores em quartos diferentes")
    void historicoMantemVariasInternacoes() {
        Quarto quartoA = new Quarto(110, 1, 1);
        Quarto quartoB = new Quarto(111, 1, 1);
        new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, medico, quartoA).darAlta(entrada.plusDays(1));
        new Internacao("INT-02", entrada.plusDays(5), entrada.plusDays(7), paciente, medico, quartoB);

        assertEquals(2, paciente.getHistorico().getInternacoes().size());
        assertEquals(110, paciente.getHistorico().getInternacoes().get(0).getQuarto().getNumeroId());
        assertEquals(111, paciente.getHistorico().getInternacoes().get(1).getQuarto().getNumeroId());
    }

    // validações de dados

    @Test
    @DisplayName("alta prevista anterior à entrada é recusada e não ocupa vaga")
    void altaPrevistaAnteriorEntrada() {
        Quarto quarto = new Quarto(112, 1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao("INT-01", entrada, entrada.minusDays(1), paciente, medico, quarto));
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("internação exige todos os dados obrigatórios")
    void internacaoExigeDadosObrigatorios() {
        Quarto quarto = new Quarto(113, 1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao(" ", entrada, entrada.plusDays(1), paciente, medico, quarto));
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao("INT-01", null, entrada.plusDays(1), paciente, medico, quarto));
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao("INT-01", entrada, entrada.plusDays(1), null, medico, quarto));
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, null, quarto));
        assertThrows(IllegalArgumentException.class,
                () -> new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, medico, null));
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    @DisplayName("observação só é aceita em internação ativa")
    void observacaoExigeInternacaoAtiva() {
        Quarto quarto = new Quarto(114, 1, 1);
        Internacao internacao = new Internacao("INT-01", entrada, entrada.plusDays(1), paciente, medico, quarto);

        assertNotNull(internacao.registrarObservacao(medico, "Paciente estável"));
        assertEquals(1, internacao.getObservacoes().size());

        internacao.darAlta(entrada.plusDays(1));
        assertThrows(IllegalStateException.class, () -> internacao.registrarObservacao(medico, "Após a alta"));
    }
}
