package Atendimento;

import PESSOAS.Paciente;
import PESSOAS.MedicoEspecialista;
import PESSOAS.Profissional;
import java.time.LocalDateTime;
import ENUMS.AreaAtuacao;
import EXCECOES.ProfissionalIncompativelException;

public class ConsultaEspecializada extends Consulta {
    private final AreaAtuacao area;

    public ConsultaEspecializada(String id, Paciente paciente, Profissional profissional,
            LocalDateTime dataHora, String motivo, AreaAtuacao area) {
        super(id, paciente, profissional, dataHora, motivo);
        if (area == null) {
            throw new IllegalArgumentException("A área da consulta especializada é obrigatória.");
        }
        if (!(profissional instanceof MedicoEspecialista especialista) || especialista.getArea() != area) {
            throw new ProfissionalIncompativelException("O profissional " + profissional.getNome()
                    + " não é especialista em " + area + ", área exigida pela consulta.");
        }
        this.area = area;
    }

    public AreaAtuacao getArea() { return area; }

    @Override
    public boolean validarCondicoes() {
        return getProfissional() instanceof MedicoEspecialista especialista && especialista.getArea() == area;
    }
}
