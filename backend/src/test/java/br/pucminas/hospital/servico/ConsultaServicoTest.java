package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ENUMS.AreaAtuacao;
import ENUMS.SituacaoConsulta;
import EXCECOES.AtendimentoIndisponivelException;
import EXCECOES.ProfissionalIncompativelException;
import br.pucminas.hospital.dto.ConsultaRequisicao;
import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.modelo.Paciente;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.PacienteRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// testes unitários das regras de agenda e compatibilidade; repositórios simulados, sem MongoDB
class ConsultaServicoTest {
    private ConsultaRepositorio consultas;
    private AtendimentoComplementarRepositorio atendimentos;
    private PacienteRepositorio pacientes;
    private ProfissionalSaudeRepositorio profissionais;
    private ConsultaServico servico;

    private Paciente ana;
    private Paciente bruno;
    private ProfissionalSaude clinico;
    private ProfissionalSaude outroClinico;
    private ProfissionalSaude cardiologista;
    private LocalDateTime horario;

    @BeforeEach
    void preparar() {
        consultas = mock(ConsultaRepositorio.class);
        atendimentos = mock(AtendimentoComplementarRepositorio.class);
        pacientes = mock(PacienteRepositorio.class);
        profissionais = mock(ProfissionalSaudeRepositorio.class);
        when(consultas.findByDataHora(any(LocalDateTime.class))).thenReturn(List.of());
        when(atendimentos.findByTipo("CIRURGIA")).thenReturn(List.of());
        servico = new ConsultaServico(consultas, pacientes, profissionais, new ConversorDominio(),
                new AgendaServico(consultas, atendimentos));

        ana = paciente("p1", "52998224725", "Ana Santos");
        bruno = paciente("p2", "11144477735", "Bruno Silva");
        clinico = profissional("m1", "CRM-01", "Maria Paula", "Clínica geral");
        outroClinico = profissional("m2", "CRM-05", "João Alves", "Clínica geral");
        cardiologista = profissional("m3", "CRM-02", "Carlos Silva", "CARDIOLOGIA");
        horario = LocalDateTime.now().plusDays(1).withNano(0);

        when(pacientes.buscarParaAtualizar("p1")).thenReturn(Optional.of(ana));
        when(pacientes.buscarParaAtualizar("p2")).thenReturn(Optional.of(bruno));
        when(profissionais.buscarParaAtualizar("m1")).thenReturn(Optional.of(clinico));
        when(profissionais.buscarParaAtualizar("m2")).thenReturn(Optional.of(outroClinico));
        when(profissionais.buscarParaAtualizar("m3")).thenReturn(Optional.of(cardiologista));
        when(consultas.save(any(Consulta.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private static Paciente paciente(String id, String cpf, String nome) {
        Paciente paciente = new Paciente();
        paciente.setId(id);
        paciente.setCpf(cpf);
        paciente.setNome(nome);
        paciente.setDataNascimento(LocalDate.of(1990, 1, 1));
        return paciente;
    }

    private static ProfissionalSaude profissional(String id, String registro, String nome, String especialidade) {
        ProfissionalSaude profissional = new ProfissionalSaude();
        profissional.setId(id);
        profissional.setRegistro(registro);
        profissional.setNome(nome);
        profissional.setEspecialidade(especialidade);
        return profissional;
    }

    private Consulta existente(String id, Paciente paciente, ProfissionalSaude profissional, SituacaoConsulta situacao) {
        Consulta consulta = new Consulta();
        consulta.setId(id);
        consulta.setPaciente(paciente);
        consulta.setProfissional(profissional);
        consulta.setDataHora(horario);
        consulta.setMotivo("Rotina");
        consulta.setSituacao(situacao);
        return consulta;
    }

    private ConsultaRequisicao pedido(String pacienteId, String profissionalId) {
        return new ConsultaRequisicao(pacienteId, profissionalId, horario, "Rotina");
    }

    // disponibilidade do profissional

    @Test
    @DisplayName("agenda consulta quando profissional e paciente estão livres no horário")
    void agendaQuandoLivres() {
        Consulta salva = assertDoesNotThrow(() -> servico.criar(pedido("p1", "m1")));

        assertEquals(SituacaoConsulta.AGENDADA, salva.getSituacao());
        assertEquals(horario, salva.getDataHora());
        verify(consultas).save(any(Consulta.class));
    }

    @Test
    @DisplayName("profissional com atendimento no mesmo horário lança AtendimentoIndisponivelException")
    void profissionalOcupado() {
        when(consultas.findByDataHora(horario))
                .thenReturn(List.of(existente("c1", bruno, clinico, SituacaoConsulta.AGENDADA)));

        AtendimentoIndisponivelException excecao = assertThrows(AtendimentoIndisponivelException.class,
                () -> servico.criar(pedido("p1", "m1")));

        assertTrue(excecao.getMessage().contains("Maria Paula"));
        verify(consultas, never()).save(any(Consulta.class));
    }

    @Test
    @DisplayName("mesmo profissional em horário diferente continua disponível")
    void profissionalLivreEmOutroHorario() {
        when(consultas.findByDataHora(horario.plusHours(2))).thenReturn(List.of());
        ConsultaRequisicao outroHorario = new ConsultaRequisicao("p1", "m1", horario.plusHours(2), "Rotina");

        assertDoesNotThrow(() -> servico.criar(outroHorario));
        verify(consultas).save(any(Consulta.class));
    }

    // atendimentos simultâneos do paciente

    @Test
    @DisplayName("paciente com atendimento no mesmo horário lança AtendimentoIndisponivelException")
    void pacienteComAtendimentoSimultaneo() {
        when(consultas.findByDataHora(horario))
                .thenReturn(List.of(existente("c1", ana, outroClinico, SituacaoConsulta.CONFIRMADA)));

        AtendimentoIndisponivelException excecao = assertThrows(AtendimentoIndisponivelException.class,
                () -> servico.criar(pedido("p1", "m1")));

        assertTrue(excecao.getMessage().contains("Ana Santos"));
        verify(consultas, never()).save(any(Consulta.class));
    }

    @Test
    @DisplayName("consulta em atendimento também ocupa o horário")
    void consultaEmAtendimentoOcupaHorario() {
        when(consultas.findByDataHora(horario))
                .thenReturn(List.of(existente("c1", bruno, clinico, SituacaoConsulta.EM_ATENDIMENTO)));

        assertThrows(AtendimentoIndisponivelException.class, () -> servico.criar(pedido("p2", "m1")));
    }

    @Test
    @DisplayName("consultas canceladas, concluídas ou com falta não bloqueiam o horário")
    void consultasEncerradasNaoBloqueiam() {
        when(consultas.findByDataHora(horario)).thenReturn(List.of(
                existente("c1", ana, clinico, SituacaoConsulta.CANCELADA),
                existente("c2", ana, clinico, SituacaoConsulta.CONCLUIDA),
                existente("c3", ana, clinico, SituacaoConsulta.NAO_COMPARECEU)));

        assertDoesNotThrow(() -> servico.criar(pedido("p1", "m1")));
        verify(consultas).save(any(Consulta.class));
    }

    @Test
    @DisplayName("profissional e paciente diferentes no mesmo horário não geram conflito")
    void pessoasDiferentesNoMesmoHorario() {
        when(consultas.findByDataHora(horario))
                .thenReturn(List.of(existente("c1", bruno, outroClinico, SituacaoConsulta.AGENDADA)));

        assertDoesNotThrow(() -> servico.criar(pedido("p1", "m1")));
    }

    @Test
    @DisplayName("remarcar a própria consulta para o mesmo horário não conflita consigo mesma")
    void atualizarNaoConflitaComSiMesma() {
        Consulta atual = existente("c1", ana, clinico, SituacaoConsulta.AGENDADA);
        when(consultas.buscarParaAtualizar("c1")).thenReturn(Optional.of(atual));
        when(consultas.findByDataHora(horario)).thenReturn(List.of(atual));

        assertDoesNotThrow(() -> servico.atualizar("c1", pedido("p1", "m1")));
        verify(consultas).save(atual);
    }

    @Test
    @DisplayName("remarcar para horário ocupado por outra consulta lança AtendimentoIndisponivelException")
    void atualizarParaHorarioOcupado() {
        Consulta atual = existente("c1", ana, clinico, SituacaoConsulta.AGENDADA);
        Consulta outra = existente("c2", bruno, clinico, SituacaoConsulta.AGENDADA);
        when(consultas.buscarParaAtualizar("c1")).thenReturn(Optional.of(atual));
        when(consultas.findByDataHora(horario)).thenReturn(List.of(atual, outra));

        assertThrows(AtendimentoIndisponivelException.class, () -> servico.atualizar("c1", pedido("p1", "m1")));
        verify(consultas, never()).save(any(Consulta.class));
    }

    // compatibilidade entre especialidade solicitada e profissional

    @Test
    @DisplayName("consulta especializada aceita especialista da área solicitada")
    void especializadaComEspecialistaDaArea() {
        ConsultaRequisicao pedido = new ConsultaRequisicao("p1", "m3", horario, "Avaliação", AreaAtuacao.CARDIOLOGIA);

        Consulta salva = assertDoesNotThrow(() -> servico.criar(pedido));
        assertEquals(AreaAtuacao.CARDIOLOGIA, salva.getArea());
    }

    @Test
    @DisplayName("especialista infere a própria área quando o pedido não informa")
    void especialistaInfereArea() {
        Consulta salva = servico.criar(pedido("p1", "m3"));
        assertEquals(AreaAtuacao.CARDIOLOGIA, salva.getArea());
    }

    @Test
    @DisplayName("especialidade solicitada diferente da do profissional lança ProfissionalIncompativelException")
    void especialidadeIncompativel() {
        ConsultaRequisicao pedido = new ConsultaRequisicao("p1", "m3", horario, "Joelho", AreaAtuacao.ORTOPEDIA);

        assertThrows(ProfissionalIncompativelException.class, () -> servico.criar(pedido));
        verify(consultas, never()).save(any(Consulta.class));
    }

    @Test
    @DisplayName("clínico geral não atende consulta especializada")
    void clinicoNaoAtendeEspecializada() {
        ConsultaRequisicao pedido = new ConsultaRequisicao("p1", "m1", horario, "Coração", AreaAtuacao.CARDIOLOGIA);

        assertThrows(ProfissionalIncompativelException.class, () -> servico.criar(pedido));
        verify(consultas, never()).save(any(Consulta.class));
    }

    // dados inexistentes

    @Test
    @DisplayName("paciente ou profissional inexistente lança RecursoNaoEncontradoException")
    void recursoInexistente() {
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.criar(pedido("p9", "m1")));
        assertThrows(RecursoNaoEncontradoException.class, () -> servico.criar(pedido("p1", "m9")));
        verify(consultas, never()).save(any(Consulta.class));
    }

    // situações

    @Test
    @DisplayName("consulta concluída ou cancelada não pode ser alterada")
    void somenteAgendadaOuConfirmadaPodeSerAlterada() {
        when(consultas.buscarParaAtualizar("c1"))
                .thenReturn(Optional.of(existente("c1", ana, clinico, SituacaoConsulta.CONCLUIDA)));
        when(consultas.buscarParaAtualizar("c2"))
                .thenReturn(Optional.of(existente("c2", ana, clinico, SituacaoConsulta.CANCELADA)));

        assertThrows(IllegalStateException.class, () -> servico.atualizar("c1", pedido("p1", "m1")));
        assertThrows(IllegalStateException.class, () -> servico.atualizar("c2", pedido("p1", "m1")));
    }

    @Test
    @DisplayName("confirmar consulta agendada atualiza a situação")
    void confirmaConsulta() {
        when(consultas.buscarParaAtualizar("c1"))
                .thenReturn(Optional.of(existente("c1", ana, clinico, SituacaoConsulta.AGENDADA)));

        Consulta resultado = servico.alterarSituacao("c1", "confirmar");

        assertEquals(SituacaoConsulta.CONFIRMADA, resultado.getSituacao());
    }

    @Test
    @DisplayName("concluir consulta que não foi iniciada lança IllegalStateException")
    void naoConcluiSemIniciar() {
        when(consultas.buscarParaAtualizar("c1"))
                .thenReturn(Optional.of(existente("c1", ana, clinico, SituacaoConsulta.AGENDADA)));

        assertThrows(IllegalStateException.class, () -> servico.alterarSituacao("c1", "concluir"));
        verify(consultas, never()).save(any(Consulta.class));
    }

    @Test
    @DisplayName("ação de situação desconhecida lança IllegalArgumentException")
    void acaoInvalida() {
        when(consultas.buscarParaAtualizar("c1"))
                .thenReturn(Optional.of(existente("c1", ana, clinico, SituacaoConsulta.AGENDADA)));

        assertThrows(IllegalArgumentException.class, () -> servico.alterarSituacao("c1", "inexistente"));
    }
}
