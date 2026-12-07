package br.pucminas.hospital.excecao;

import java.util.List;

import EXCECOES.AtendimentoIndisponivelException;
import EXCECOES.ProfissionalIncompativelException;
import EXCECOES.QuartoSemVagasException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratadorDeErros {

    // id que não existe -> 404
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResposta> tratarNaoEncontrado(RecursoNaoEncontradoException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(corpo);
    }

    // campo obrigatório faltando ou inválido (@Valid) -> 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> tratarDadosInvalidos(MethodArgumentNotValidException excecao) {
        List<String> detalhes = excecao.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        ErroResposta corpo = new ErroResposta("dados inválidos", detalhes);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(corpo);
    }

    // regra de negócio violada (ex: CPF inválido, especialidade incompatível) -> 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroResposta> tratarArgumentoInvalido(IllegalArgumentException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(corpo);
    }

    // profissional sem a especialidade ou habilitação exigida pelo atendimento -> 400
    @ExceptionHandler(ProfissionalIncompativelException.class)
    public ResponseEntity<ErroResposta> tratarProfissionalIncompativel(ProfissionalIncompativelException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(corpo);
    }

    // profissional ou paciente já ocupado no horário pedido -> 409
    @ExceptionHandler(AtendimentoIndisponivelException.class)
    public ResponseEntity<ErroResposta> tratarAtendimentoIndisponivel(AtendimentoIndisponivelException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }

    // quarto lotado ou desabilitado na hora de internar -> 409
    @ExceptionHandler(QuartoSemVagasException.class)
    public ResponseEntity<ErroResposta> tratarQuartoSemVagas(QuartoSemVagasException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }

    // violação de unicidade (CRM ou CPF duplicado) -> 409
    @ExceptionHandler(RegistroDuplicadoException.class)
    public ResponseEntity<ErroResposta> tratarRegistroDuplicado(RegistroDuplicadoException excecao) {
        ErroResposta corpo = new ErroResposta(excecao.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }

    // por exemplo, remover um paciente que ainda tem consultas -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResposta> tratarConflito(DataIntegrityViolationException excecao) {
        ErroResposta corpo = new ErroResposta(
                "a operação não pode ser feita porque o registro está ligado a outros registros", List.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(corpo);
    }
    @ExceptionHandler({IllegalStateException.class, org.springframework.dao.OptimisticLockingFailureException.class,
            org.springframework.dao.PessimisticLockingFailureException.class})
    public ResponseEntity<ErroResposta> tratarEstadoInvalido(RuntimeException excecao) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErroResposta(excecao.getMessage(), List.of()));
    }
}
