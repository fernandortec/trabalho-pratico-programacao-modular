package br.pucminas.hospital.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InternacaoRequisicao(
        @NotBlank(message = "é obrigatório") String pacienteId,
        @NotBlank(message = "é obrigatório") String profissionalId,
        @NotBlank(message = "é obrigatório") String quartoId,
        @NotNull(message = "é obrigatório") LocalDate dataEntrada,
        LocalDate dataPrevistaAlta,
        LocalDate dataEfetivaAlta,
        String motivo) {
    public InternacaoRequisicao(String pacienteId, String profissionalId, String quartoId,
            LocalDate dataEntrada, LocalDate dataPrevistaAlta, LocalDate dataEfetivaAlta) {
        this(pacienteId, profissionalId, quartoId, dataEntrada, dataPrevistaAlta, dataEfetivaAlta, null);
    }
}
