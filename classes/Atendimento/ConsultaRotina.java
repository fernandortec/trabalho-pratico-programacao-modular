package Atendimento;

import PESSOAS.Paciente;
import EXCECOES.ProfissionalIncompativelException;
import PESSOAS.MedicoClinicoGeral;
import PESSOAS.Profissional;
import java.time.LocalDateTime;

public class ConsultaRotina extends Consulta {
    public ConsultaRotina(String id, Paciente paciente, Profissional profissional,
            LocalDateTime dataHora, String motivo) {
        super(id, paciente, profissional, dataHora, motivo);
        if (!(profissional instanceof MedicoClinicoGeral)) {
            throw new ProfissionalIncompativelException("O profissional " + profissional.getNome()
                    + " não é clínico geral, perfil exigido pela consulta de rotina.");
        }
    }

    @Override
    public boolean validarCondicoes() {
        return getProfissional() instanceof MedicoClinicoGeral;
    }
}
