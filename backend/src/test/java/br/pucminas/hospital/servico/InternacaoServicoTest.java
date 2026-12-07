package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import EXCECOES.QuartoSemVagasException;
import br.pucminas.hospital.dto.InternacaoRequisicao;
import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Internacao;
import br.pucminas.hospital.modelo.Paciente;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.repositorio.InternacaoRepositorio;
import br.pucminas.hospital.repositorio.PacienteRepositorio;
import br.pucminas.hospital.repositorio.QuartoRepositorio;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes unitários das regras de internação e ocupação; repositório em memória simulado, sem MongoDB
class InternacaoServicoTest {
    private InternacaoRepositorio internacoes;
    private PacienteRepositorio pacientes;
    private ProfissionalSaudeServico profissionais;
    private QuartoRepositorio quartos;
    private InternacaoServico servico;

    // internações ativas (sem alta) que o repositório simulado devolve
    private final List<Internacao> ativas = new ArrayList<>();
    // todas as internações gravadas, por id (ativas ou com alta)
    private final Map<String, Internacao> todas = new HashMap<>();
    private final AtomicInteger sequencia = new AtomicInteger();

    private Paciente ana;
    private Paciente bruno;
    private Paciente carla;
    private ProfissionalSaude medico;
    private Quarto individual;
    private Quarto duplo;
    private LocalDate hoje;

    @BeforeEach
    void preparar() {
        internacoes = mock(InternacaoRepositorio.class);
        pacientes = mock(PacienteRepositorio.class);
        profissionais = mock(ProfissionalSaudeServico.class);
        quartos = mock(QuartoRepositorio.class);
        servico = new InternacaoServico(internacoes, pacientes, profissionais, quartos, new ConversorDominio());

        hoje = LocalDate.of(2026, 12, 1);
        ana = paciente("p1", "52998224725", "Ana Santos");
        bruno = paciente("p2", "11144477735", "Bruno Silva");
        carla = paciente("p3", "39053344705", "Carla Dias");
        medico = new ProfissionalSaude();
        medico.setId("m1");
        medico.setRegistro("CRM-01");
        medico.setNome("Maria Paula");
        medico.setEspecialidade("Clínica geral");
        individual = quarto("q1", 1);
        duplo = quarto("q2", 2);

        when(pacientes.buscarParaAtualizar("p1")).thenReturn(Optional.of(ana));
        when(pacientes.buscarParaAtualizar("p2")).thenReturn(Optional.of(bruno));
        when(pacientes.buscarParaAtualizar("p3")).thenReturn(Optional.of(carla));
        when(profissionais.buscarPorId("m1")).thenReturn(medico);
        when(quartos.buscarParaAtualizar("q1")).thenReturn(Optional.of(individual));
        when(quartos.buscarParaAtualizar("q2")).thenReturn(Optional.of(duplo));

        // repositório simulado: guarda as internações ativas e remove as que receberam alta
        when(internacoes.findByQuartoNumeroIdAndDataEfetivaAltaIsNull(anyString())).thenAnswer(chamada -> {
            String quartoId = chamada.getArgument(0);
            return ativas.stream().filter(i -> i.getQuarto().getNumeroId().equals(quartoId)).toList();
        });
        when(internacoes.existsByPacienteIdAndDataEfetivaAltaIsNull(anyString())).thenAnswer(chamada -> {
            String pacienteId = chamada.getArgument(0);
            return ativas.stream().anyMatch(i -> i.getPaciente().getId().equals(pacienteId));
        });
        when(internacoes.buscarParaAtualizar(anyString()))
                .thenAnswer(chamada -> Optional.ofNullable(todas.get((String) chamada.getArgument(0))));
        when(internacoes.save(any(Internacao.class))).thenAnswer(chamada -> {
            Internacao salva = chamada.getArgument(0);
            if (salva.getId() == null) salva.setId("i" + sequencia.incrementAndGet());
            todas.put(salva.getId(), salva);
            ativas.remove(salva);
            if (salva.getDataEfetivaAlta() == null) ativas.add(salva);
            return salva;
        });
    }

    private static Paciente paciente(String id, String cpf, String nome) {
        Paciente paciente = new Paciente();
        paciente.setId(id);
        paciente.setCpf(cpf);
        paciente.setNome(nome);
        paciente.setDataNascimento(LocalDate.of(1990, 1, 1));
        return paciente;
    }

    private static Quarto quarto(String id, int capacidade) {
        Quarto quarto = new Quarto();
        quarto.setNumeroId(id);
        quarto.setAndar(1);
        quarto.setCapacidadeMax(capacidade);
        return quarto;
    }

    private InternacaoRequisicao pedido(String pacienteId, String quartoId) {
        return new InternacaoRequisicao(pacienteId, "m1", quartoId, hoje, hoje.plusDays(3), null);
    }

    // vagas e capacidade máxima

    @Test
    @DisplayName("interna paciente em quarto com vaga e atualiza a ocupação")
    void internaEmQuartoComVaga() {
        Internacao criada = servico.criar(pedido("p1", "q2"));

        assertEquals("q2", criada.getQuarto().getNumeroId());
        assertEquals(hoje, criada.getDataEntrada());
        assertNull(criada.getDataEfetivaAlta());
        assertEquals(1, duplo.getOcupacaoAtual());
        assertTrue(duplo.getDisponivel());
    }

    @Test
    @DisplayName("quarto sem vagas lança QuartoSemVagasException e não grava a internação")
    void quartoSemVagas() {
        servico.criar(pedido("p1", "q1"));
        assertEquals(1, individual.getOcupacaoAtual());

        assertThrows(QuartoSemVagasException.class, () -> servico.criar(pedido("p2", "q1")));

        assertEquals(1, ativas.size());
        assertEquals(1, individual.getOcupacaoAtual());
    }

    @Test
    @DisplayName("aceita internações até a capacidade máxima e rejeita a seguinte")
    void respeitaCapacidadeMaxima() {
        servico.criar(pedido("p1", "q2"));
        servico.criar(pedido("p2", "q2"));
        assertEquals(2, duplo.getOcupacaoAtual());
        assertFalse(duplo.getDisponivel());

        assertThrows(QuartoSemVagasException.class, () -> servico.criar(pedido("p3", "q2")));

        assertEquals(duplo.getCapacidadeMax(), duplo.getOcupacaoAtual());
    }

    @Test
    @DisplayName("quarto desabilitado não aceita internações")
    void quartoDesabilitado() {
        individual.setDisponivel(false);

        assertThrows(QuartoSemVagasException.class, () -> servico.criar(pedido("p1", "q1")));
        verify(internacoes, never()).save(any(Internacao.class));
    }

    // internações simultâneas do mesmo paciente

    @Test
    @DisplayName("paciente com internação ativa não pode ser internado novamente")
    void pacienteJaInternado() {
        servico.criar(pedido("p1", "q1"));

        assertThrows(IllegalStateException.class, () -> servico.criar(pedido("p1", "q2")));

        assertEquals(1, ativas.size());
        assertEquals(0, duplo.getOcupacaoAtual());
    }

    // alta e disponibilidade

    @Test
    @DisplayName("alta registra a data de saída e libera a vaga do quarto")
    void altaLiberaVaga() {
        Internacao criada = servico.criar(pedido("p1", "q1"));
        assertFalse(individual.getDisponivel());

        Internacao comAlta = servico.darAlta(criada.getId(), hoje.plusDays(2));

        assertEquals(hoje.plusDays(2), comAlta.getDataEfetivaAlta());
        assertEquals(0, individual.getOcupacaoAtual());
        assertTrue(individual.getDisponivel());
    }

    @Test
    @DisplayName("após a alta o quarto aceita outro paciente")
    void quartoLiberadoAceitaNovaInternacao() {
        Internacao primeira = servico.criar(pedido("p1", "q1"));
        assertThrows(QuartoSemVagasException.class, () -> servico.criar(pedido("p2", "q1")));

        servico.darAlta(primeira.getId(), hoje.plusDays(1));

        assertDoesNotThrow(() -> servico.criar(pedido("p2", "q1")));
        assertEquals(1, individual.getOcupacaoAtual());
    }

    @Test
    @DisplayName("alta e nova internação do mesmo paciente ficam registradas no histórico de internações")
    void historicoMantemDatasEQuarto() {
        Internacao primeira = servico.criar(pedido("p1", "q1"));
        servico.darAlta(primeira.getId(), hoje.plusDays(2));
        Internacao segunda = servico.criar(new InternacaoRequisicao("p1", "m1", "q2",
                hoje.plusDays(10), hoje.plusDays(12), null));

        // a primeira mantém entrada, saída e quarto; a segunda é um novo registro
        assertEquals(hoje, primeira.getDataEntrada());
        assertEquals(hoje.plusDays(2), primeira.getDataEfetivaAlta());
        assertEquals("q1", primeira.getQuarto().getNumeroId());
        assertEquals("q2", segunda.getQuarto().getNumeroId());
        assertEquals(hoje.plusDays(10), segunda.getDataEntrada());
    }

    @Test
    @DisplayName("alta duplicada lança IllegalStateException")
    void altaDuplicada() {
        Internacao criada = servico.criar(pedido("p1", "q1"));
        servico.darAlta(criada.getId(), hoje.plusDays(1));

        assertThrows(IllegalStateException.class, () -> servico.darAlta(criada.getId(), hoje.plusDays(2)));
    }

    @Test
    @DisplayName("alta anterior à entrada ou sem data lança IllegalArgumentException e mantém a vaga ocupada")
    void altaComDataInvalida() {
        Internacao criada = servico.criar(pedido("p1", "q1"));

        assertThrows(IllegalArgumentException.class, () -> servico.darAlta(criada.getId(), hoje.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> servico.darAlta(criada.getId(), null));

        assertNull(criada.getDataEfetivaAlta());
        assertEquals(1, individual.getOcupacaoAtual());
    }

    // dados inválidos ou inexistentes

    @Test
    @DisplayName("paciente, profissional ou quarto inexistente lança RecursoNaoEncontradoException")
    void recursoInexistente() {
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.criar(pedido("p9", "q1")));
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.criar(pedido("p1", "q9")));
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.darAlta("inexistente", hoje));
        verify(internacoes, never()).save(any(Internacao.class));
    }

    @Test
    @DisplayName("alta prevista anterior à entrada é recusada")
    void altaPrevistaAnteriorEntrada() {
        InternacaoRequisicao invalido = new InternacaoRequisicao("p1", "m1", "q1", hoje, hoje.minusDays(1), null);

        assertThrows(IllegalArgumentException.class, () -> servico.criar(invalido));
        verify(internacoes, never()).save(any(Internacao.class));
    }

    @Test
    @DisplayName("não é possível trocar paciente ou quarto de uma internação existente")
    void naoTrocaPacienteNemQuarto() {
        Internacao criada = servico.criar(pedido("p1", "q2"));

        assertThrows(IllegalStateException.class, () -> servico.atualizar(criada.getId(), pedido("p1", "q1")));
        assertThrows(IllegalStateException.class, () -> servico.atualizar(criada.getId(), pedido("p2", "q2")));
    }
}
