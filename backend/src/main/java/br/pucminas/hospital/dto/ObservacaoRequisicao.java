package br.pucminas.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ObservacaoRequisicao(
        @NotBlank String autorId,
        @NotBlank @Size(max = 5000) String texto) {
}
