package br.pucminas.hospital.controle;

import br.pucminas.hospital.dto.*;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.servico.AtendimentoServico;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class AtendimentoControle {
    private final AtendimentoServico servico;
    public AtendimentoControle(AtendimentoServico servico) { this.servico = servico; }
    @GetMapping("/emergencias")
    public List<AtendimentoComplementar> listarEmergencias(
            @RequestParam(required = false) String pacienteId,
            @RequestParam(required = false) String profissionalId,
            @RequestParam(required = false) ENUMS.SituacaoEmergencia situacao,
            @RequestParam(required = false) String ordenarPor) {
        return servico.listar("EMERGENCIA", pacienteId, profissionalId,
                situacao == null ? null : situacao.name(), ordenarPor);
    }
    @GetMapping("/cirurgias")
    public List<AtendimentoComplementar> listarCirurgias(
            @RequestParam(required = false) String pacienteId,
            @RequestParam(required = false) String profissionalId,
            @RequestParam(required = false) ENUMS.SituacaoProcedimento situacao,
            @RequestParam(required = false) String ordenarPor) {
        return servico.listar("CIRURGIA", pacienteId, profissionalId,
                situacao == null ? null : situacao.name(), ordenarPor);
    }
    @GetMapping("/emergencias/{id}")
    public AtendimentoComplementar buscarEmergencia(@PathVariable String id) { return servico.buscar(id, "EMERGENCIA"); }
    @GetMapping("/cirurgias/{id}")
    public AtendimentoComplementar buscarCirurgia(@PathVariable String id) { return servico.buscar(id, "CIRURGIA"); }
    @PostMapping("/emergencias")
    @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoComplementar criarEmergencia(@Valid @RequestBody EmergenciaRequisicao dados) {
        return servico.criarEmergencia(dados);
    }
    @PostMapping("/cirurgias")
    @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoComplementar criarCirurgia(@Valid @RequestBody CirurgiaRequisicao dados) {
        return servico.criarCirurgia(dados);
    }
    @PatchMapping("/emergencias/{id}/{acao:iniciar|concluir}")
    public AtendimentoComplementar alterarEmergencia(@PathVariable String id, @PathVariable String acao) {
        return servico.alterarSituacao(id, "EMERGENCIA", acao);
    }
    @PatchMapping("/cirurgias/{id}/{acao:iniciar|concluir|cancelar}")
    public AtendimentoComplementar alterarCirurgia(@PathVariable String id, @PathVariable String acao) {
        return servico.alterarSituacao(id, "CIRURGIA", acao);
    }
}
