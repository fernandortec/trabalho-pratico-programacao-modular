package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.pucminas.hospital.dto.IndicadoresResposta;
import br.pucminas.hospital.dto.IndicadoresResposta.AtendimentosProfissional;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;

public class IndicadorServicoTest {

    private ConsultaRepositorio consultas;
    private AtendimentoComplementarRepositorio atendimentos;
    private ProfissionalSaudeRepositorio profissionais;
    private IndicadorServico servico;

    private ProfissionalSaude clinico;
    private ProfissionalSaude cardiologista;
    private ProfissionalSaude cirurgiao;

    @BeforeEach
    public void setup() {
        consultas = mock(ConsultaRepositorio.class);
        atendimentos = mock(AtendimentoComplementarRepositorio.class);
        profissionais = mock(ProfissionalSaudeRepositorio.class);
        servico = new IndicadorServico(consultas, atendimentos, profissionais);

        clinico = profissional("1", "Lucas Martins", "Clínica geral");
        cardiologista = profissional("2", "Ana Ribeiro", "Cardiologia");
        cirurgiao = profissional("3", "Carlos Mendes", "Cirurgia geral");
        when(profissionais.findAll()).thenReturn(List.of(clinico, cardiologista, cirurgiao));

        when(consultas.findAll()).thenReturn(List.of(
                consulta(clinico, LocalDateTime.of(2026, 11, 30, 9, 0), null, "Consulta"),
                consulta(clinico, LocalDateTime.of(2026, 12, 1, 0, 0), null, "Retorno"),
                consulta(cardiologista, LocalDateTime.of(2026, 12, 10, 14, 0), ENUMS.AreaAtuacao.CARDIOLOGIA, "Consulta"),
                consulta(cardiologista, LocalDateTime.of(2026, 12, 31, 23, 59), ENUMS.AreaAtuacao.CARDIOLOGIA, "Teleconsulta"),
                consulta(clinico, LocalDateTime.of(2027, 1, 1, 8, 0), null, "Consulta")));
        when(atendimentos.findByTipo("EMERGENCIA")).thenReturn(List.of(
                atendimento(clinico, "EMERGENCIA", LocalDateTime.of(2026, 12, 5, 3, 0)),
                atendimento(clinico, "EMERGENCIA", LocalDateTime.of(2026, 11, 20, 3, 0))));
        when(atendimentos.findByTipo("CIRURGIA")).thenReturn(List.of(
                atendimento(cirurgiao, "CIRURGIA", LocalDateTime.of(2026, 12, 15, 7, 0))));
    }

    @Test
    @DisplayName("Deve contar consultas do período por modalidade e por tipo, com datas inclusivas")
    public void deveContarConsultasDoPeriodo() {
        IndicadoresResposta resposta = servico.gerar(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertEquals(3, resposta.totalConsultas());
        assertEquals(1, resposta.totalEmergencias());
        assertEquals(1, resposta.totalCirurgias());
        assertEquals(1L, resposta.consultasPorModalidade().get("Rotina"));
        assertEquals(2L, resposta.consultasPorModalidade().get("Especializada"));
        assertEquals(1L, resposta.consultasPorTipo().get("Consulta"));
        assertEquals(1L, resposta.consultasPorTipo().get("Retorno"));
        assertEquals(1L, resposta.consultasPorTipo().get("Teleconsulta"));
    }

    @Test
    @DisplayName("Deve contar atendimentos por profissional e ordenar do maior para o menor")
    public void deveContarAtendimentosPorProfissional() {
        IndicadoresResposta resposta = servico.gerar(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        List<AtendimentosProfissional> lista = resposta.atendimentosPorProfissional();

        assertEquals(3, lista.size());
        assertEquals("Ana Ribeiro", lista.get(0).nome());
        assertEquals(2, lista.get(0).consultas());
        assertEquals(2, lista.get(0).total());
        assertEquals("Lucas Martins", lista.get(1).nome());
        assertEquals(1, lista.get(1).consultas());
        assertEquals(1, lista.get(1).emergencias());
        assertEquals(2, lista.get(1).total());
        assertEquals("Carlos Mendes", lista.get(2).nome());
        assertEquals(1, lista.get(2).cirurgias());
        assertEquals(1, lista.get(2).total());
    }

    @Test
    @DisplayName("Sem período deve considerar todos os registros")
    public void deveConsiderarTudoSemPeriodo() {
        IndicadoresResposta resposta = servico.gerar(null, null);

        assertEquals(5, resposta.totalConsultas());
        assertEquals(2, resposta.totalEmergencias());
        assertEquals(1, resposta.totalCirurgias());
        assertEquals(3L, resposta.consultasPorModalidade().get("Rotina"));
    }

    @Test
    @DisplayName("Profissional sem atendimentos no período aparece com zero")
    public void deveMostrarProfissionalSemAtendimentos() {
        IndicadoresResposta resposta = servico.gerar(LocalDate.of(2027, 1, 1), null);

        assertEquals(1, resposta.totalConsultas());
        assertEquals(0L, resposta.consultasPorModalidade().get("Especializada"));
        AtendimentosProfissional cardio = resposta.atendimentosPorProfissional().stream()
                .filter(item -> item.profissionalId().equals("2")).findFirst().orElseThrow();
        assertEquals(0, cardio.total());
    }

    @Test
    @DisplayName("Deve rejeitar data inicial posterior à final")
    public void deveRejeitarPeriodoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> servico.gerar(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));
    }

    private static ProfissionalSaude profissional(String id, String nome, String especialidade) {
        ProfissionalSaude profissional = new ProfissionalSaude();
        profissional.setId(id);
        profissional.setNome(nome);
        profissional.setEspecialidade(especialidade);
        return profissional;
    }

    private static Consulta consulta(ProfissionalSaude profissional, LocalDateTime dataHora,
            ENUMS.AreaAtuacao area, String tipo) {
        Consulta consulta = new Consulta();
        consulta.setProfissional(profissional);
        consulta.setDataHora(dataHora);
        consulta.setArea(area);
        consulta.setTipo(tipo);
        return consulta;
    }

    private static AtendimentoComplementar atendimento(ProfissionalSaude profissional, String tipo,
            LocalDateTime dataHora) {
        AtendimentoComplementar atendimento = new AtendimentoComplementar();
        atendimento.setProfissional(profissional);
        atendimento.setTipo(tipo);
        atendimento.setDataHora(dataHora);
        return atendimento;
    }
}
