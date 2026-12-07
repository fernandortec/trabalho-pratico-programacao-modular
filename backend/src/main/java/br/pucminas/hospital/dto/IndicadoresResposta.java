package br.pucminas.hospital.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record IndicadoresResposta(
        LocalDate inicio,
        LocalDate fim,
        long totalConsultas,
        long totalEmergencias,
        long totalCirurgias,
        long quartosDisponiveis,
        long quartosOcupados,
        Map<String, Long> consultasPorModalidade,
        Map<String, Long> consultasPorTipo,
        List<AtendimentosProfissional> atendimentosPorProfissional) {

    public record AtendimentosProfissional(
            String profissionalId,
            String nome,
            String especialidade,
            long consultas,
            long emergencias,
            long cirurgias,
            long total) {
    }
}
