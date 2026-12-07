package br.pucminas.hospital.servico;

import EXCECOES.AtendimentoIndisponivelException;
import br.pucminas.hospital.modelo.AtendimentoComplementar;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.repositorio.AtendimentoComplementarRepositorio;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class AgendaServico {
    private final ConsultaRepositorio consultas;
    private final AtendimentoComplementarRepositorio atendimentos;

    public AgendaServico(ConsultaRepositorio consultas, AtendimentoComplementarRepositorio atendimentos) {
        this.consultas = consultas;
        this.atendimentos = atendimentos;
    }

    public void validarHorarioLivre(
            String pacienteId, String profissionalId, LocalDateTime dataHora, String consultaIgnoradaId) {
        Optional<Consulta> consultaOcupada = consultas.findByDataHora(dataHora).stream()
                .filter(consulta -> !Objects.equals(consulta.getId(), consultaIgnoradaId))
                .filter(this::consultaOcupaHorario)
                .filter(consulta -> mesmoPacienteOuProfissional(consulta, pacienteId, profissionalId))
                .findFirst();
        Optional<AtendimentoComplementar> cirurgiaOcupada = atendimentos.findByTipo("CIRURGIA").stream()
                .filter(this::cirurgiaOcupaHorario)
                .filter(cirurgia -> dataHora.equals(cirurgia.getDataHora()))
                .filter(cirurgia -> mesmoPacienteOuProfissional(cirurgia, pacienteId, profissionalId))
                .findFirst();
        if (consultaOcupada.isPresent()) {
            throw new AtendimentoIndisponivelException(
                    mensagemConflito(consultaOcupada.get(), pacienteId));
        }
        if (cirurgiaOcupada.isPresent()) {
            throw new AtendimentoIndisponivelException(
                    mensagemConflito(cirurgiaOcupada.get(), pacienteId));
        }
    }

    public boolean salaDisponivel(String quartoId, LocalDateTime inicio, int duracaoMinutos) {
        LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
        return atendimentos.findByTipo("CIRURGIA").stream()
                .filter(this::cirurgiaOcupaHorario)
                .filter(cirurgia -> cirurgia.getQuarto() != null
                        && Objects.equals(cirurgia.getQuarto().getNumeroId(), quartoId))
                .noneMatch(cirurgia -> intervalosSobrepostos(
                        inicio, fim, cirurgia.getDataHora(), cirurgia.getDataHoraFimPrevista()));
    }

    public void validarSalaDisponivel(String quartoId, LocalDateTime inicio, int duracaoMinutos) {
        if (!salaDisponivel(quartoId, inicio, duracaoMinutos)) {
            throw new AtendimentoIndisponivelException(
                    "A sala cirúrgica já está reservada durante o período solicitado.");
        }
    }

    private boolean consultaOcupaHorario(Consulta consulta) {
        return consulta.getSituacao() == ENUMS.SituacaoConsulta.AGENDADA
                || consulta.getSituacao() == ENUMS.SituacaoConsulta.CONFIRMADA
                || consulta.getSituacao() == ENUMS.SituacaoConsulta.EM_ATENDIMENTO;
    }

    private boolean cirurgiaOcupaHorario(AtendimentoComplementar cirurgia) {
        return ENUMS.SituacaoProcedimento.AGENDADO.name().equals(cirurgia.getSituacao())
                || ENUMS.SituacaoProcedimento.EM_ANDAMENTO.name().equals(cirurgia.getSituacao());
    }

    private boolean mesmoPacienteOuProfissional(Consulta consulta, String pacienteId, String profissionalId) {
        return Objects.equals(consulta.getPaciente().getId(), pacienteId)
                || Objects.equals(consulta.getProfissional().getId(), profissionalId);
    }

    private boolean mesmoPacienteOuProfissional(
            AtendimentoComplementar atendimento, String pacienteId, String profissionalId) {
        return Objects.equals(atendimento.getPaciente().getId(), pacienteId)
                || Objects.equals(atendimento.getProfissional().getId(), profissionalId);
    }

    private String mensagemConflito(Consulta consulta, String pacienteId) {
        if (Objects.equals(consulta.getPaciente().getId(), pacienteId)) {
            return "Paciente " + consulta.getPaciente().getNome() + " já possui atendimento neste horário.";
        }
        return "Profissional " + consulta.getProfissional().getNome() + " já possui atendimento neste horário.";
    }

    private String mensagemConflito(AtendimentoComplementar atendimento, String pacienteId) {
        if (Objects.equals(atendimento.getPaciente().getId(), pacienteId)) {
            return "Paciente " + atendimento.getPaciente().getNome() + " já possui atendimento neste horário.";
        }
        return "Profissional " + atendimento.getProfissional().getNome() + " já possui atendimento neste horário.";
    }

    private boolean intervalosSobrepostos(
            LocalDateTime inicioA, LocalDateTime fimA, LocalDateTime inicioB, LocalDateTime fimB) {
        return inicioB != null && fimB != null && inicioA.isBefore(fimB) && inicioB.isBefore(fimA);
    }
}
