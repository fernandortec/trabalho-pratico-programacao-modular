package br.pucminas.hospital.modelo;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document(collection = "observacoes")
public class ObservacaoRegistro {

    @Id
    private String id;

    @DocumentReference
    private Paciente paciente;

    @DocumentReference
    private ProfissionalSaude autor;

    @DocumentReference
    private Consulta consulta;

    @DocumentReference
    private Internacao internacao;

    @DocumentReference
    private AtendimentoComplementar atendimento;

    private String titulo;

    private String descricao;

    private String fase;

    private LocalDateTime dataHora;

    @Version
    private Long versao;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }
    public ProfissionalSaude getAutor() { return autor; }
    public void setAutor(ProfissionalSaude autor) { this.autor = autor; }
    public Consulta getConsulta() { return consulta; }
    public void setConsulta(Consulta consulta) { this.consulta = consulta; }
    public Internacao getInternacao() { return internacao; }
    public void setInternacao(Internacao internacao) { this.internacao = internacao; }
    public AtendimentoComplementar getAtendimento() { return atendimento; }
    public void setAtendimento(AtendimentoComplementar atendimento) { this.atendimento = atendimento; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getFase() { return fase; }
    public void setFase(String fase) { this.fase = fase; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
}
