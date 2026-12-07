package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EmergenciaRequisicao(
        @NotBlank String pacienteId,
        @NotBlank String profissionalId,
        @NotNull LocalDateTime dataHoraChegada,
        @NotNull ENUMS.PrioridadeAtendimento prioridade) {
}
