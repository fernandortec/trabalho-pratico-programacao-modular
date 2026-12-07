package br.pucminas.hospital.controle;

import java.util.List;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.modelo.TipoQuarto;
import br.pucminas.hospital.servico.QuartoServico;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/quartos")
public class QuartoControle {

    private final QuartoServico servico;

    public QuartoControle(QuartoServico servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<Quarto> listar(
            @RequestParam(required = false) TipoQuarto tipo,
            @RequestParam(required = false) Boolean disponivel,
            @RequestParam(required = false) LocalDateTime dataHoraInicio,
            @RequestParam(required = false) Integer duracaoMinutos) {
        return servico.listar(tipo, disponivel, dataHoraInicio, duracaoMinutos);
    }

    @GetMapping("/{numeroId}")
    public Quarto buscarPorId(@PathVariable String numeroId) {
        return servico.buscarPorId(numeroId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Quarto criar(@Valid @RequestBody Quarto quarto) {
        return servico.criar(quarto);
    }

    @PutMapping("/{numeroId}")
    public Quarto atualizar(@PathVariable String numeroId, @Valid @RequestBody Quarto quarto) {
        return servico.atualizar(numeroId, quarto);
    }

    @DeleteMapping("/{numeroId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String numeroId) {
        servico.remover(numeroId);
    }
}
