package br.pucminas.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EncaminhamentoRequisicao(
        @NotBlank String pacienteId,
        @NotBlank String profissionalId,
        @NotNull ENUMS.AreaAtuacao area,
        @NotBlank @Size(max = 5000) String motivo,
        String especialistaId) {
}
