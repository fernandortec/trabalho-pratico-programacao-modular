package EXCECOES;

// lançada quando se tenta internar um paciente em um quarto sem vaga disponível
public class QuartoSemVagasException extends RuntimeException {

    public QuartoSemVagasException(String mensagem) {
        super(mensagem);
    }
}
