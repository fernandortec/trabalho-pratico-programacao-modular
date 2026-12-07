package br.pucminas.hospital;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MongoConexaoTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void limparColecoes() {
        for (String collection : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(collection);
        }
    }

    @Test
    void deveConectarNoClusterMongoDbComPing() {
        Document resultado = mongoTemplate.executeCommand(new Document("ping", 1));
        assertEquals(1, ((Number) resultado.get("ok")).intValue());
    }

    @Test
    void devePersistirCamposDeSelectsNoMongoDbViaApiRest() throws Exception {
        String pacienteJson = mockMvc.perform(post("/pacientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "nome", "Marina Oliveira",
                        "cpf", "52998224725",
                        "dataNascimento", "1990-05-10",
                        "telefone", "(31) 99999-8888",
                        "tipoSanguineo", "O+"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode paciente = objectMapper.readTree(pacienteJson);
        String pacienteId = paciente.get("id").asText();
        assertEquals("O+", paciente.get("tipoSanguineo").asText());

        String profissionalJson = mockMvc.perform(post("/profissionais")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "nome", "Dra. Ana Ribeiro",
                        "registro", "CRM 145.820",
                        "especialidade", "Cardiologia",
                        "unidade", "Ambulatório A"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode profissional = objectMapper.readTree(profissionalJson);
        String profissionalId = profissional.get("id").asText();
        assertEquals("Cardiologia", profissional.get("especialidade").asText());
        assertEquals("Ambulatório A", profissional.get("unidade").asText());

        String quartoJson = mockMvc.perform(post("/quartos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "nome", "A-101",
                        "setor", "Clínica médica",
                        "andar", 1,
                        "capacidadeMax", 2))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode quarto = objectMapper.readTree(quartoJson);
        String quartoId = quarto.get("numeroId").asText();
        assertEquals("Clínica médica", quarto.get("setor").asText());

        String consultaJson = mockMvc.perform(post("/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "pacienteId", pacienteId,
                        "profissionalId", profissionalId,
                        "dataHora", LocalDateTime.now().plusDays(1).withNano(0).toString(),
                        "motivo", "Avaliação inicial",
                        "tipo", "Retorno"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode consulta = objectMapper.readTree(consultaJson);
        assertEquals("Retorno", consulta.get("tipo").asText());

        String internacaoJson = mockMvc.perform(post("/internacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(Map.of(
                        "pacienteId", pacienteId,
                        "profissionalId", profissionalId,
                        "quartoId", quartoId,
                        "dataEntrada", LocalDate.now().toString(),
                        "dataPrevistaAlta", LocalDate.now().plusDays(3).toString(),
                        "motivo", "Observação"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode internacao = objectMapper.readTree(internacaoJson);
        assertEquals("Observação", internacao.get("motivo").asText());

        String filtroJson = mockMvc.perform(get("/profissionais").param("especialidade", "Cardiologia"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertEquals(1, objectMapper.readTree(filtroJson).size());
    }
}
