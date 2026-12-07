package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CirurgiaRequisicao(
        @NotBlank String pacienteId,
        @NotBlank String profissionalId,
        @NotNull ENUMS.AreaAtuacaoCirurgica tipoCirurgia,
        @NotBlank String descricao,
        @NotNull LocalDateTime dataHoraPrevista) {
}
