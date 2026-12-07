package br.pucminas.hospital.servico;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class IntegracaoDominioTest {
    @Autowired MockMvc requisicoes;
    @Autowired ObjectMapper conversor;
    @Autowired MongoTemplate mongoTemplate;
    private String paciente;
    private String clinico;
    private String especialista;
    private String cirurgiao;
    private final String horario = LocalDateTime.now().plusDays(1).withNano(0).toString();

    @BeforeEach
    void preparar() throws Exception {
        for (String collection : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(collection);
        }
        paciente = enviar("POST", "/pacientes", Map.of("cpf", "52998224725", "nome", "Ana Santos",
                "dataNascimento", "1995-05-20"), 201).get("id").asText();
        clinico = profissional("CRM-01", "Clínica geral");
        especialista = profissional("CRM-02", "CARDIOLOGIA");
        cirurgiao = profissional("CRM-03", "CIRURGIA_GERAL");
    }

    @Test
    void consultaPersisteTransicoesEObservacoesNoHistorico() throws Exception {
        String consulta = consulta(clinico);
        enviar("PATCH", "/consultas/" + consulta + "/confirmar", null, 200);
        enviar("PATCH", "/consultas/" + consulta + "/iniciar", null, 200);
        enviar("POST", "/consultas/" + consulta + "/observacoes",
                Map.of("autorId", clinico, "texto", "Paciente avaliada"), 201);
        enviar("PATCH", "/consultas/" + consulta + "/concluir", null, 200);
        JsonNode salvo = enviar("GET", "/consultas/" + consulta, null, 200);
        assertEquals("CONCLUIDA", salvo.get("situacao").asText());
        JsonNode historico = enviar("GET", "/pacientes/" + paciente + "/historico", null, 200);
        assertEquals(1, historico.get("consultas").size());
        assertEquals("Paciente avaliada", historico.get("observacoes").get(0).get("descricao").asText());
        assertEquals(1, enviar("GET", "/consultas/" + consulta + "/observacoes", null, 200).size());
    }

    @Test
    void rejeitaConclusaoAntesDeIniciar() throws Exception {
        String consulta = consulta(clinico);
        enviar("PATCH", "/consultas/" + consulta + "/concluir", null, 409);
        assertEquals("AGENDADA", enviar("GET", "/consultas/" + consulta, null, 200).get("situacao").asText());
    }

    @Test
    void rejeitaObservacaoAntesDoAtendimento() throws Exception {
        String consulta = consulta(clinico);
        enviar("POST", "/consultas/" + consulta + "/observacoes",
                Map.of("autorId", clinico, "texto", "Não permitida"), 409);
        assertEquals(0, enviar("GET", "/consultas/" + consulta + "/observacoes", null, 200).size());
    }

    @Test
    void consultaEspecializadaInfereAreaERejeitaIncompatibilidade() throws Exception {
        String consulta = consulta(especialista);
        assertEquals("CARDIOLOGIA", enviar("GET", "/consultas/" + consulta, null, 200).get("area").asText());
        enviar("POST", "/consultas", Map.of("pacienteId", paciente, "profissionalId", especialista,
                "dataHora", horario, "motivo", "Avaliação", "area", "ORTOPEDIA"), 400);
    }

    @Test
    void rejeitaConflitoDeAgendaEMantemCancelamento() throws Exception {
        String consulta = consulta(clinico);
        enviar("POST", "/consultas", Map.of("pacienteId", paciente, "profissionalId", especialista,
                "dataHora", horario, "motivo", "Outro atendimento"), 409);
        enviar("PATCH", "/consultas/" + consulta + "/cancelar", null, 200);
        consulta(especialista);
    }

    @Test
    void naoPermiteCirurgiaoEmConsultaDeRotina() throws Exception {
        enviar("POST", "/consultas", Map.of("pacienteId", paciente, "profissionalId", cirurgiao,
                "dataHora", horario, "motivo", "Rotina"), 400);
    }

    @Test
    void quartoLotadoRejeitaNovaInternacaoEAltaLiberaVaga() throws Exception {
        String quarto = quarto();
        String internacao = internar(paciente, quarto);
        String outroPaciente = enviar("POST", "/pacientes", Map.of("cpf", "11144477735", "nome", "Bruno Silva",
                "dataNascimento", "1990-01-01"), 201).get("id").asText();
        assertFalse(enviar("GET", "/quartos/" + quarto, null, 200).get("disponivel").asBoolean());
        enviar("POST", "/internacoes", dadosInternacao(outroPaciente, quarto), 409);
        enviar("PATCH", "/internacoes/" + internacao + "/alta", Map.of("dataAlta", "2026-11-10"), 200);
        assertTrue(enviar("GET", "/quartos/" + quarto, null, 200).get("disponivel").asBoolean());
        internar(outroPaciente, quarto);
    }

    @Test
    void rejeitaAltaAnteriorAEntrada() throws Exception {
        String internacao = internar(paciente, quarto());
        enviar("PATCH", "/internacoes/" + internacao + "/alta", Map.of("dataAlta", "2026-11-08"), 400);
        assertTrue(enviar("GET", "/internacoes/" + internacao, null, 200).get("dataEfetivaAlta").isNull());
    }

    @Test
    void rejeitaInternacaoDuplicadaEObservacaoAposAlta() throws Exception {
        String internacao = internar(paciente, quarto());
        enviar("POST", "/internacoes", dadosInternacao(paciente, quarto()), 409);
        enviar("POST", "/internacoes/" + internacao + "/observacoes",
                Map.of("autorId", clinico, "texto", "Paciente em observação"), 201);
        enviar("PATCH", "/internacoes/" + internacao + "/alta", Map.of("dataAlta", "2026-11-10"), 200);
        enviar("POST", "/internacoes/" + internacao + "/observacoes",
                Map.of("autorId", clinico, "texto", "Após alta"), 409);
    }

    @Test
    void cirurgiaPreservaDataEfetivaESeparacaoDasObservacoes() throws Exception {
        String sala = salaCirurgica();
        String cirurgia = agendarCirurgia(paciente, cirurgiao, sala, LocalDateTime.parse(horario), null, 201)
                .get("id").asText();
        JsonNode antes = enviar("POST", "/cirurgias/" + cirurgia + "/observacoes",
                Map.of("autorId", cirurgiao, "texto", "Preparação"), 201);
        assertEquals("PRE_OPERATORIA", antes.get("fase").asText());
        JsonNode iniciada = enviar("PATCH", "/cirurgias/" + cirurgia + "/iniciar", null, 200);
        String dataEfetiva = iniciada.get("dataHoraEfetiva").asText();
        JsonNode depois = enviar("POST", "/cirurgias/" + cirurgia + "/observacoes",
                Map.of("autorId", cirurgiao, "texto", "Acompanhamento"), 201);
        assertEquals("POS_OPERATORIA", depois.get("fase").asText());
        JsonNode concluida = enviar("PATCH", "/cirurgias/" + cirurgia + "/concluir", null, 200);
        assertEquals("CONCLUIDO", concluida.get("situacao").asText());
        assertEquals(
                LocalDateTime.parse(dataEfetiva).truncatedTo(java.time.temporal.ChronoUnit.MILLIS),
                LocalDateTime.parse(concluida.get("dataHoraEfetiva").asText())
                        .truncatedTo(java.time.temporal.ChronoUnit.MILLIS));
    }

    @Test
    void cirurgiaExigeCirurgiaoDaArea() throws Exception {
        String sala = salaCirurgica();
        agendarCirurgia(paciente, clinico, sala, LocalDateTime.parse(horario), null, 400);
    }

    @Test
    void salaCirurgicaAplicaDuracaoPadraoConflitoPorSobreposicaoEPermiteAdjacencia() throws Exception {
        String sala = salaCirurgica();
        LocalDateTime inicio = LocalDateTime.parse(horario);
        JsonNode primeira = agendarCirurgia(paciente, cirurgiao, sala, inicio, null, 201);
        assertEquals(60, primeira.get("duracaoMinutos").asInt());
        assertEquals(inicio.plusHours(1), LocalDateTime.parse(primeira.get("dataHoraFimPrevista").asText()));

        JsonNode adjacente = agendarCirurgia(paciente, cirurgiao, sala, inicio.plusHours(1), 45, 201);
        assertEquals(45, adjacente.get("duracaoMinutos").asInt());
        agendarCirurgia(paciente, cirurgiao, sala, inicio.plusMinutes(30), 15, 409);

        JsonNode salasOcupadas = conversor.readTree(requisicoes.perform(get("/quartos")
                        .param("tipo", "CIRURGIA")
                        .param("disponivel", "true")
                        .param("dataHoraInicio", inicio.plusMinutes(30).toString())
                        .param("duracaoMinutos", "15"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(0, salasOcupadas.size());

        JsonNode salasLivres = conversor.readTree(requisicoes.perform(get("/quartos")
                        .param("tipo", "CIRURGIA")
                        .param("disponivel", "true")
                        .param("dataHoraInicio", inicio.plusHours(2).toString())
                        .param("duracaoMinutos", "60"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(1, salasLivres.size());
    }

    @Test
    void emergenciaNaoBloqueiaCirurgiaMasConsultaConflitaComCirurgiaNoMesmoHorario() throws Exception {
        String sala = salaCirurgica();
        enviar("POST", "/emergencias", Map.of("pacienteId", paciente, "profissionalId", clinico,
                "dataHoraChegada", horario, "prioridade", "ALTA"), 201);
        agendarCirurgia(paciente, cirurgiao, sala, LocalDateTime.parse(horario), null, 201);

        enviar("POST", "/consultas", Map.of("pacienteId", paciente, "profissionalId", clinico,
                "dataHora", horario, "motivo", "Avaliação"), 409);
    }

    @Test
    void emergenciasFiltramPorProfissionalESituacaoEOrdenamPrioridadeComDesempatePorChegada() throws Exception {
        LocalDateTime inicio = LocalDateTime.parse(horario);
        String baixa = criarEmergencia(clinico, inicio, "BAIXA");
        enviar("PATCH", "/emergencias/" + baixa + "/iniciar", null, 200);
        String altaMaisTardia = criarEmergencia(clinico, inicio.plusMinutes(2), "ALTA");
        String altaMaisCedo = criarEmergencia(clinico, inicio.plusMinutes(1), "ALTA");
        String critica = criarEmergencia(clinico, inicio.plusMinutes(3), "CRITICA");

        JsonNode fila = enviar("GET", "/emergencias?profissionalId=" + clinico
                + "&situacao=AGUARDANDO&ordenarPor=prioridade", null, 200);
        assertEquals(3, fila.size());
        assertEquals(critica, fila.get(0).get("id").asText());
        assertEquals(altaMaisCedo, fila.get(1).get("id").asText());
        assertEquals(altaMaisTardia, fila.get(2).get("id").asText());
        assertEquals(1, enviar("GET", "/emergencias?profissionalId=" + clinico
                + "&situacao=EM_ATENDIMENTO", null, 200).size());
    }

    @Test
    void emergenciaSegueFluxoEValidaTipoDaRota() throws Exception {
        String emergencia = enviar("POST", "/emergencias", Map.of("pacienteId", paciente, "profissionalId", clinico,
                "dataHoraChegada", horario, "prioridade", "ALTA"), 201).get("id").asText();
        enviar("GET", "/cirurgias/" + emergencia, null, 404);
        enviar("PATCH", "/emergencias/" + emergencia + "/iniciar", null, 200);
        enviar("POST", "/emergencias/" + emergencia + "/observacoes",
                Map.of("autorId", clinico, "texto", "Triagem realizada"), 201);
        assertEquals("CONCLUIDO", enviar("PATCH", "/emergencias/" + emergencia + "/concluir", null, 200)
                .get("situacao").asText());
    }

    @Test
    void encaminhamentoValidaSolicitanteEDestinoEApareceNoHistorico() throws Exception {
        enviar("POST", "/encaminhamentos", Map.of("pacienteId", paciente, "profissionalId", clinico,
                "area", "CARDIOLOGIA", "motivo", "Avaliação especializada", "especialistaId", especialista), 201);
        assertEquals(1, enviar("GET", "/pacientes/" + paciente + "/historico", null, 200).get("encaminhamentos").size());
        enviar("POST", "/encaminhamentos", Map.of("pacienteId", paciente, "profissionalId", especialista,
                "area", "CARDIOLOGIA", "motivo", "Avaliação"), 400);
        enviar("POST", "/encaminhamentos", Map.of("pacienteId", paciente, "profissionalId", clinico,
                "area", "ORTOPEDIA", "motivo", "Avaliação", "especialistaId", especialista), 400);
    }

    private String profissional(String registro, String especialidade) throws Exception {
        return enviar("POST", "/profissionais", Map.of("registro", registro, "nome", "Médico de teste",
                "especialidade", especialidade), 201).get("id").asText();
    }
    private String consulta(String profissional) throws Exception {
        return enviar("POST", "/consultas", Map.of("pacienteId", paciente, "profissionalId", profissional,
                "dataHora", horario, "motivo", "Avaliação"), 201).get("id").asText();
    }
    private String quarto() throws Exception {
        return enviar("POST", "/quartos", Map.of("andar", 1, "capacidadeMax", 1), 201).get("numeroId").asText();
    }
    private String salaCirurgica() throws Exception {
        return enviar("POST", "/quartos", Map.of("nome", "Sala cirúrgica", "setor", "Centro cirúrgico",
                "andar", 2, "capacidadeMax", 1, "tipo", "CIRURGIA"), 201).get("numeroId").asText();
    }
    private JsonNode agendarCirurgia(String pacienteId, String profissionalId, String salaId,
            LocalDateTime dataHora, Integer duracaoMinutos, int esperado) throws Exception {
        Map<String, Object> dados = new HashMap<>();
        dados.put("pacienteId", pacienteId);
        dados.put("profissionalId", profissionalId);
        dados.put("quartoId", salaId);
        dados.put("tipoCirurgia", "CIRURGIA_GERAL");
        dados.put("descricao", "Cirurgia de teste");
        dados.put("dataHoraPrevista", dataHora.toString());
        if (duracaoMinutos != null) dados.put("duracaoMinutos", duracaoMinutos);
        return enviar("POST", "/cirurgias", dados, esperado);
    }
    private String criarEmergencia(String profissionalId, LocalDateTime dataHora, String prioridade) throws Exception {
        return enviar("POST", "/emergencias", Map.of("pacienteId", paciente, "profissionalId", profissionalId,
                "dataHoraChegada", dataHora.toString(), "prioridade", prioridade), 201).get("id").asText();
    }
    private Map<String, Object> dadosInternacao(String pacienteId, String quartoId) {
        return Map.of("pacienteId", pacienteId, "profissionalId", clinico, "quartoId", quartoId,
                "dataEntrada", "2026-11-09", "dataPrevistaAlta", "2026-11-11");
    }
    private String internar(String pacienteId, String quartoId) throws Exception {
        return enviar("POST", "/internacoes", dadosInternacao(pacienteId, quartoId), 201).get("id").asText();
    }
    private JsonNode enviar(String metodo, String caminho, Object dados, int esperado) throws Exception {
        var requisicao = request(HttpMethod.valueOf(metodo), caminho).contentType(MediaType.APPLICATION_JSON);
        if (dados != null) requisicao.content(conversor.writeValueAsBytes(dados));
        String resposta = requisicoes.perform(requisicao).andExpect(status().is(esperado))
                .andReturn().getResponse().getContentAsString();
        return resposta.isBlank() ? conversor.nullNode() : conversor.readTree(resposta);
    }
}
