package br.pucminas.hospital.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

public record CirurgiaRequisicao(
        @NotBlank String pacienteId,
        @NotBlank String profissionalId,
        @NotBlank String quartoId,
        @NotNull ENUMS.AreaAtuacaoCirurgica tipoCirurgia,
        @NotBlank String descricao,
        @NotNull LocalDateTime dataHoraPrevista,
        @Min(value = 1, message = "deve ser maior que zero") Integer duracaoMinutos) {

    public int duracaoEfetiva() {
        return duracaoMinutos == null ? 60 : duracaoMinutos;
    }
}
