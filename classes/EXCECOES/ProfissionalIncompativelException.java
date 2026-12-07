package EXCECOES;

// lançada quando o profissional não tem a especialidade ou a habilitação que o atendimento exige
public class ProfissionalIncompativelException extends RuntimeException {

    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
