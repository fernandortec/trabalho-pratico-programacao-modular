package br.pucminas.hospital.config;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import br.pucminas.hospital.dto.ConsultaRequisicao;
import br.pucminas.hospital.dto.InternacaoRequisicao;
import br.pucminas.hospital.modelo.Paciente;
import br.pucminas.hospital.modelo.ProfissionalSaude;
import br.pucminas.hospital.modelo.Quarto;
import br.pucminas.hospital.modelo.TipoQuarto;
import br.pucminas.hospital.repositorio.PacienteRepositorio;
import br.pucminas.hospital.repositorio.ProfissionalSaudeRepositorio;
import br.pucminas.hospital.repositorio.QuartoRepositorio;
import br.pucminas.hospital.servico.ConsultaServico;
import br.pucminas.hospital.servico.InternacaoServico;
import br.pucminas.hospital.servico.PacienteServico;
import br.pucminas.hospital.servico.ProfissionalSaudeServico;
import br.pucminas.hospital.servico.QuartoServico;

@Component
public class DataSeeder implements CommandLineRunner {

    private final PacienteRepositorio pacienteRepositorio;
    private final ProfissionalSaudeRepositorio profissionalRepositorio;
    private final QuartoRepositorio quartoRepositorio;
    private final PacienteServico pacienteServico;
    private final ProfissionalSaudeServico profissionalServico;
    private final QuartoServico quartoServico;
    private final ConsultaServico consultaServico;
    private final InternacaoServico internacaoServico;

    public DataSeeder(
            PacienteRepositorio pacienteRepositorio,
            ProfissionalSaudeRepositorio profissionalRepositorio,
            QuartoRepositorio quartoRepositorio,
            PacienteServico pacienteServico,
            ProfissionalSaudeServico profissionalServico,
            QuartoServico quartoServico,
            ConsultaServico consultaServico,
            InternacaoServico internacaoServico) {
        this.pacienteRepositorio = pacienteRepositorio;
        this.profissionalRepositorio = profissionalRepositorio;
        this.quartoRepositorio = quartoRepositorio;
        this.pacienteServico = pacienteServico;
        this.profissionalServico = profissionalServico;
        this.quartoServico = quartoServico;
        this.consultaServico = consultaServico;
        this.internacaoServico = internacaoServico;
    }

    @Override
    public void run(String... args) {
        // Fill gaps in partially populated databases without replacing user data.
        Paciente p1 = obterPaciente("Mariana Costa", "52998224725", LocalDate.of(1987, 4, 12), "(11) 98842-1100", "O+");
        Paciente p2 = obterPaciente("Roberto Almeida", "11144477735", LocalDate.of(1964, 11, 3), "(11) 97731-2244", "A-");
        Paciente p3 = obterPaciente("Camila Ferreira", "39053344705", LocalDate.of(1998, 7, 26), "(11) 96654-3321", "AB+");
        Paciente p4 = obterPaciente("João Pedro Lima", "71428793860", LocalDate.of(1975, 2, 18), "(11) 95520-8841", "B+");

        ProfissionalSaude d1 = obterProfissional("Dra. Ana Ribeiro", "CRM 145.820", "Cardiologia", "Ambulatório A");
        ProfissionalSaude d2 = obterProfissional("Dr. Lucas Martins", "CRM 182.407", "Clínica geral", "Ambulatório B");
        ProfissionalSaude d3 = obterProfissional("Dra. Beatriz Souza", "CRM 163.091", "Neurologia", "Ambulatório A");

        Quarto q1 = obterQuarto("A-101", "Clínica médica", 1, 2);
        Quarto q2 = obterQuarto("A-102", "Clínica médica", 1, 2);
        obterQuarto("B-204", "Cirurgia", 2, 3);
        obterQuarto("UTI-03", "UTI", 3, 1);
        obterSalaCirurgica("Sala cirúrgica 1", "Centro cirúrgico", 2);

        LocalDate hoje = LocalDate.now();
        if (consultaServico.listar().isEmpty()) {
            consultaServico.criar(new ConsultaRequisicao(p1.getId(), d1.getId(),
                    LocalDateTime.of(hoje.plusDays(1), java.time.LocalTime.of(9, 0)),
                    "Avaliação cardiológica.", ENUMS.AreaAtuacao.CARDIOLOGIA, "Consulta"));
            consultaServico.criar(new ConsultaRequisicao(p3.getId(), d3.getId(),
                    LocalDateTime.of(hoje.plusDays(1), java.time.LocalTime.of(10, 30)),
                    "Primeira consulta.", ENUMS.AreaAtuacao.NEUROLOGIA, "Consulta"));
            consultaServico.criar(new ConsultaRequisicao(p4.getId(), d2.getId(),
                    LocalDateTime.of(hoje.plusDays(2), java.time.LocalTime.of(14, 0)),
                    "Revisão de exames.", null, "Retorno"));
        }

        if (internacaoServico.listar().isEmpty()) {
            internacaoServico.criar(new InternacaoRequisicao(p2.getId(), d2.getId(), q2.getNumeroId(),
                    hoje.minusDays(2), hoje.plusDays(5), null, "Observação clínica"));
            internacaoServico.criar(new InternacaoRequisicao(p4.getId(), d2.getId(), q1.getNumeroId(),
                    hoje.minusDays(10), hoje.minusDays(3), hoje.minusDays(4), "Recuperação pós-operatória"));
        }
    }

    private Paciente obterPaciente(String nome, String cpf, LocalDate dataNascimento, String telefone, String tipoSanguineo) {
        return pacienteRepositorio.findByCpf(cpf).orElseGet(() -> {
            Paciente paciente = new Paciente();
            paciente.setNome(nome);
            paciente.setCpf(cpf);
            paciente.setDataNascimento(dataNascimento);
            paciente.setTelefone(telefone);
            paciente.setTipoSanguineo(tipoSanguineo);
            return pacienteServico.criar(paciente);
        });
    }

    private ProfissionalSaude obterProfissional(String nome, String registro, String especialidade, String unidade) {
        return profissionalRepositorio.findByRegistro(registro).orElseGet(() -> {
            ProfissionalSaude profissional = new ProfissionalSaude();
            profissional.setNome(nome);
            profissional.setRegistro(registro);
            profissional.setEspecialidade(especialidade);
            profissional.setUnidade(unidade);
            return profissionalServico.criar(profissional);
        });
    }

    private Quarto obterQuarto(String nome, String setor, int andar, int capacidadeMax) {
        return quartoRepositorio.findAll().stream().filter(quarto -> nome.equals(quarto.getNome())).findFirst()
                .orElseGet(() -> criarQuarto(nome, setor, andar, capacidadeMax));
    }

    private Quarto criarQuarto(String nome, String setor, int andar, int capacidadeMax) {
        Quarto quarto = new Quarto();
        quarto.setNome(nome);
        quarto.setSetor(setor);
        quarto.setAndar(andar);
        quarto.setCapacidadeMax(capacidadeMax);
        return quartoServico.criar(quarto);
    }

    private Quarto obterSalaCirurgica(String nome, String setor, int andar) {
        return quartoRepositorio.findAll().stream()
                .filter(quarto -> nome.equals(quarto.getNome()))
                .findFirst()
                .orElseGet(() -> {
                    Quarto sala = new Quarto();
                    sala.setNome(nome);
                    sala.setSetor(setor);
                    sala.setAndar(andar);
                    sala.setCapacidadeMax(1);
                    sala.setTipo(TipoQuarto.CIRURGIA);
                    return quartoServico.criar(sala);
                });
    }
}
