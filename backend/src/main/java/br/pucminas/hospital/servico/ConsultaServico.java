package br.pucminas.hospital.servico;

import ENUMS.SituacaoConsulta;
import PESSOAS.MedicoEspecialista;
import br.pucminas.hospital.dto.ConsultaRequisicao;
import br.pucminas.hospital.excecao.RecursoNaoEncontradoException;
import br.pucminas.hospital.modelo.Consulta;
import br.pucminas.hospital.repositorio.ConsultaRepositorio;
import br.pucminas.hospital.repositorio.PacienteRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;
import java.util.List;
import java.util.Comparator;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ConsultaServico {
    private final ConsultaRepositorio repositorio;
    private final PacienteRepositorio pacientes;
    private final ProfissionalSaudeRepositorio profissionais;
    private final ConversorDominio conversor;
    private final AgendaServico agenda;

    public ConsultaServico(ConsultaRepositorio repositorio, PacienteRepositorio pacientes,
            ProfissionalSaudeRepositorio profissionais, ConversorDominio conversor, AgendaServico agenda) {
        this.repositorio = repositorio;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.conversor = conversor;
        this.agenda = agenda;
    }

    public List<Consulta> listar() { return listar(null, null, null, null); }

    public List<Consulta> listar(String pacienteId, String profissionalId,
            SituacaoConsulta situacao, String ordenarPor) {
        Predicate<Consulta> filtro = consulta -> true;
        if (pacienteId != null && !pacienteId.isBlank()) {
            filtro = filtro.and(consulta -> consulta.getPaciente() != null
                    && pacienteId.equals(consulta.getPaciente().getId()));
        }
        if (profissionalId != null && !profissionalId.isBlank()) {
            filtro = filtro.and(consulta -> consulta.getProfissional() != null
                    && profissionalId.equals(consulta.getProfissional().getId()));
        }
        if (situacao != null) filtro = filtro.and(consulta -> consulta.getSituacao() == situacao);
        Comparator<Consulta> ordem = switch (ordenarPor == null ? "" : ordenarPor) {
            case "" -> null;
            case "dataHora" -> Comparator.comparing(Consulta::getDataHora,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "dataHoraDesc" -> Comparator.comparing(Consulta::getDataHora,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            default -> throw new IllegalArgumentException("Ordenação de consultas inválida.");
        };
        return ListaFuncional.filtrarEOrdenar(repositorio.findAll(), filtro, ordem);
    }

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
        agenda.validarHorarioLivre(dados.pacienteId(), dados.profissionalId(), dados.dataHora(), consulta.getId());
    }
}
