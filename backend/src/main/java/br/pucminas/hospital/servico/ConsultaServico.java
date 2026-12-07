package br.pucminas.hospital.servico;

import ENUMS.SituacaoConsulta;
import EXCECOES.AtendimentoIndisponivelException;
import PESSOAS.MedicoEspecialista;
import br.pucminas.hospital.dto.ConsultaRequisicao;
import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import br.pucminas.hospital.repositorio.PacienteRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ConsultaServico {
    private final ConsultaRepositorio repositorio;
    private final PacienteRepositorio pacientes;
    private final ProfissionalSaudeRepositorio profissionais;
    private final ConversorDominio conversor;

    public ConsultaServico(ConsultaRepositorio repositorio, PacienteRepositorio pacientes,
            ProfissionalSaudeRepositorio profissionais, ConversorDominio conversor) {
        this.repositorio = repositorio;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.conversor = conversor;
    }

    public List<Consulta> listar() { return repositorio.findAll(); }

    public Consulta buscarPorId(String id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("consulta não encontrada: " + id));
    }

    public Consulta buscarParaAtualizar(String id) {
        return repositorio.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("consulta não encontrada: " + id));
    }

    public Consulta criar(ConsultaRequisicao dados) {
        Consulta consulta = new Consulta();
        preencher(consulta, dados);
        return repositorio.save(consulta);
    }

    public Consulta atualizar(String id, ConsultaRequisicao dados) {
        Consulta consulta = buscarParaAtualizar(id);
        if (consulta.getSituacao() != SituacaoConsulta.AGENDADA && consulta.getSituacao() != SituacaoConsulta.CONFIRMADA) {
            throw new IllegalStateException("Somente consulta agendada ou confirmada pode ser alterada.");
        }
        preencher(consulta, dados);
        return repositorio.save(consulta);
    }

    public void remover(String id) { repositorio.delete(buscarParaAtualizar(id)); }

    public Consulta alterarSituacao(String id, String acao) {
        Consulta registro = buscarParaAtualizar(id);
        Atendimento.Consulta consulta = conversor.consulta(registro);
        switch (acao) {
            case "confirmar" -> consulta.confirmar();
            case "iniciar" -> consulta.iniciar();
            case "concluir" -> consulta.concluir();
            case "cancelar" -> consulta.cancelar();
            case "ausencia" -> consulta.registrarAusencia();
            default -> throw new IllegalArgumentException("Ação de consulta inválida.");
        }
        registro.setSituacao(consulta.getSituacao());
        return repositorio.save(registro);
    }

    private void preencher(Consulta consulta, ConsultaRequisicao dados) {
        consulta.setPaciente(pacientes.buscarParaAtualizar(dados.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("paciente não encontrado: " + dados.pacienteId())));
        consulta.setProfissional(profissionais.buscarParaAtualizar(dados.profissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("profissional não encontrado: " + dados.profissionalId())));
        consulta.setDataHora(dados.dataHora());
        consulta.setMotivo(dados.motivo());
        consulta.setTipo(dados.tipo() != null && !dados.tipo().isBlank() ? dados.tipo().trim() : "Consulta");
        PESSOAS.Profissional profissional = conversor.profissional(consulta.getProfissional());
        consulta.setArea(dados.area() != null ? dados.area()
                : profissional instanceof MedicoEspecialista especialista ? especialista.getArea() : null);
        conversor.consulta(consulta);
        // consultas que ainda ocupam o horário (as canceladas, concluídas e faltas não contam)
        List<Consulta> noMesmoHorario = repositorio.findByDataHora(dados.dataHora()).stream()
                .filter(outra -> !java.util.Objects.equals(outra.getId(), consulta.getId()))
                .filter(outra -> outra.getSituacao() == SituacaoConsulta.AGENDADA
                        || outra.getSituacao() == SituacaoConsulta.CONFIRMADA
                        || outra.getSituacao() == SituacaoConsulta.EM_ATENDIMENTO)
                .toList();
        if (noMesmoHorario.stream().anyMatch(outra -> outra.getProfissional().getId().equals(dados.profissionalId()))) {
            throw new AtendimentoIndisponivelException("O profissional " + consulta.getProfissional().getNome()
                    + " já possui um atendimento neste horário.");
        }
        if (noMesmoHorario.stream().anyMatch(outra -> outra.getPaciente().getId().equals(dados.pacienteId()))) {
            throw new AtendimentoIndisponivelException("O paciente " + consulta.getPaciente().getNome()
                    + " já possui um atendimento neste horário.");
        }
    }
}
