package EXCECOES;

// lançada quando o profissional ou o paciente já tem outro atendimento no mesmo horário
public class AtendimentoIndisponivelException extends RuntimeException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
