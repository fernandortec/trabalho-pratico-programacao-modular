package Atendimento;

import ENUMS.AreaAtuacao;
import ENUMS.SituacaoConsulta;
import EXCECOES.ProfissionalIncompativelException;
import PESSOAS.MedicoEspecialista;
import PESSOAS.Paciente;
import PESSOAS.Profissional;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class AtendimentoEspecializado extends Atendimento {
    private final AreaAtuacao area;
    private final LocalDateTime dataHora;
    private final SituacaoConsulta situacao;

    public AtendimentoEspecializado(String id, Paciente paciente, Profissional profissional,
                                   String motivo, ArrayList<Observacoes> observacoes,
                                   LocalDateTime dataHora, SituacaoConsulta situacao,
                                   AreaAtuacao area) {
        super(id, paciente, profissional);
        if (area == null) {
            throw new IllegalArgumentException("A área do atendimento especializado é obrigatória.");
        }
        if (!(profissional instanceof MedicoEspecialista especialista) || especialista.getArea() != area) {
            throw new ProfissionalIncompativelException("O profissional " + profissional.getNome()
                    + " não é especialista em " + area + ", área exigida pelo atendimento.");
        }
        this.area = area;
        this.dataHora = dataHora;
        this.situacao = situacao;
    }

    public AreaAtuacao getArea() {
        return area;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public SituacaoConsulta getSituacao() {
        return situacao;
    }

    @Override
    public boolean validarCondicoes() {
        return getProfissional() instanceof MedicoEspecialista especialista && especialista.getArea() == area;
    }

    @Override
    protected boolean podeRegistrarObservacao() {
        return situacao == SituacaoConsulta.EM_ATENDIMENTO;
    }
}
