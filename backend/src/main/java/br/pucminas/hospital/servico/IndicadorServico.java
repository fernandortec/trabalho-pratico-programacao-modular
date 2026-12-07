package br.pucminas.hospital.servico;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import br.pucminas.hospital.dto.IndicadoresResposta;
import br.pucminas.hospital.dto.IndicadoresResposta.AtendimentosProfissional;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.modelo.TipoQuarto;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;

@Service
public class IndicadorServico {
    private final ConsultaRepositorio consultas;
    private final AtendimentoComplementarRepositorio atendimentos;
    private final ProfissionalSaudeRepositorio profissionais;
    private final QuartoServico quartos;

    public IndicadorServico(ConsultaRepositorio consultas, AtendimentoComplementarRepositorio atendimentos,
            ProfissionalSaudeRepositorio profissionais, QuartoServico quartos) {
        this.consultas = consultas;
        this.atendimentos = atendimentos;
        this.profissionais = profissionais;
        this.quartos = quartos;
    }

    public IndicadoresResposta gerar(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new IllegalArgumentException("Data inicial não pode ser posterior à data final.");
        }
        Predicate<LocalDateTime> noPeriodo = dataHora -> dataHora != null
                && (inicio == null || !dataHora.toLocalDate().isBefore(inicio))
                && (fim == null || !dataHora.toLocalDate().isAfter(fim));

        List<Consulta> consultasPeriodo = consultas.findAll().stream()
                .filter(consulta -> consulta.getSituacao() == ENUMS.SituacaoConsulta.CONCLUIDA)
                .filter(consulta -> noPeriodo.test(consulta.getDataHora())).toList();
        List<AtendimentoComplementar> emergencias = atendimentosNoPeriodo("EMERGENCIA", noPeriodo);
        List<AtendimentoComplementar> cirurgias = atendimentosNoPeriodo("CIRURGIA", noPeriodo);
        List<Quarto> quartosInternacao = quartos.listar(TipoQuarto.INTERNACAO, null, null, null);
        long quartosDisponiveis = quartosInternacao.stream().filter(Quarto::getDisponivel).count();
        long quartosOcupados = quartosInternacao.stream().filter(quarto -> quarto.getOcupacaoAtual() > 0).count();

        Map<String, Long> porModalidade = new LinkedHashMap<>();
        porModalidade.put("Rotina", 0L);
        porModalidade.put("Especializada", 0L);
        porModalidade.putAll(contar(consultasPeriodo,
                consulta -> consulta.getArea() == null ? "Rotina" : "Especializada"));
        Map<String, Long> porTipo = contar(consultasPeriodo,
                consulta -> consulta.getTipo() == null || consulta.getTipo().isBlank() ? "Consulta" : consulta.getTipo());

        Map<String, Long> consultasPorProfissional = contar(consultasPeriodo, consulta -> idDe(consulta.getProfissional()));
        Map<String, Long> emergenciasPorProfissional = contar(emergencias, registro -> idDe(registro.getProfissional()));
        Map<String, Long> cirurgiasPorProfissional = contar(cirurgias, registro -> idDe(registro.getProfissional()));

        List<AtendimentosProfissional> porProfissional = profissionais.findAll().stream()
                .map(profissional -> {
                    long nConsultas = consultasPorProfissional.getOrDefault(profissional.getId(), 0L);
                    long nEmergencias = emergenciasPorProfissional.getOrDefault(profissional.getId(), 0L);
                    long nCirurgias = cirurgiasPorProfissional.getOrDefault(profissional.getId(), 0L);
                    return new AtendimentosProfissional(profissional.getId(), profissional.getNome(),
                            profissional.getEspecialidade(), nConsultas, nEmergencias, nCirurgias,
                            nConsultas + nEmergencias + nCirurgias);
                })
                .sorted(Comparator.comparingLong(AtendimentosProfissional::total).reversed()
                        .thenComparing(AtendimentosProfissional::nome,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        return new IndicadoresResposta(inicio, fim, consultasPeriodo.size(), emergencias.size(), cirurgias.size(),
                quartosDisponiveis, quartosOcupados, porModalidade, porTipo, porProfissional);
    }

    private List<AtendimentoComplementar> atendimentosNoPeriodo(String tipo, Predicate<LocalDateTime> noPeriodo) {
        return atendimentos.findByTipo(tipo).stream()
                .filter(registro -> noPeriodo.test(registro.getDataHora())).toList();
    }

    private static String idDe(ProfissionalSaude profissional) {
        return profissional == null || profissional.getId() == null ? "" : profissional.getId();
    }

    private static <T> Map<String, Long> contar(List<T> itens, Function<T, String> chave) {
        return itens.stream().collect(Collectors.groupingBy(chave, TreeMap::new, Collectors.counting()));
    }
}
