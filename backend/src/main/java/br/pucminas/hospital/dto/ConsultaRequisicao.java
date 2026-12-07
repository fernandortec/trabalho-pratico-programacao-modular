package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConsultaRequisicao(
        @NotBlank(message = "é obrigatório") String pacienteId,
        @NotBlank(message = "é obrigatório") String profissionalId,
        @NotNull(message = "é obrigatório") LocalDateTime dataHora,
        @NotBlank(message = "é obrigatório") String motivo,
        ENUMS.AreaAtuacao area,
        String tipo) {
    public ConsultaRequisicao(String pacienteId, String profissionalId, LocalDateTime dataHora, String motivo) {
        this(pacienteId, profissionalId, dataHora, motivo, null, "Consulta");
    }

    public ConsultaRequisicao(String pacienteId, String profissionalId, LocalDateTime dataHora, String motivo,
            ENUMS.AreaAtuacao area) {
        this(pacienteId, profissionalId, dataHora, motivo, area, "Consulta");
    }
}
