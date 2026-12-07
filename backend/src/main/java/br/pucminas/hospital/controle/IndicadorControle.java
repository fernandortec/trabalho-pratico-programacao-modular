package br.pucminas.hospital.controle;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospital.dto.IndicadoresResposta;
import br.pucminas.hospital.servico.IndicadorServico;

@RestController
@RequestMapping("/indicadores")
public class IndicadorControle {

    private final IndicadorServico servico;

    public IndicadorControle(IndicadorServico servico) {
        this.servico = servico;
    }

    @GetMapping
    public IndicadoresResposta gerar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return servico.gerar(inicio, fim);
    }
}
