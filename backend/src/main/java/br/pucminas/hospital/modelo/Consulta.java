package br.pucminas.hospital.modelo;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document(collection = "consultas")
public class Consulta {

    @Id
    private String id;

    @DocumentReference
    private Paciente paciente;

    @DocumentReference
    private ProfissionalSaude profissional;

    private LocalDateTime dataHora;

    private String motivo;

    private String tipo = "Consulta";

    private ENUMS.SituacaoConsulta situacao = ENUMS.SituacaoConsulta.AGENDADA;

    private ENUMS.AreaAtuacao area;

    @Version
    private Long versao;

    public ENUMS.SituacaoConsulta getSituacao() {
        return situacao;
    }

    public void setSituacao(ENUMS.SituacaoConsulta situacao) {
        this.situacao = situacao;
    }

    public ENUMS.AreaAtuacao getArea() {
        return area;
    }

    public void setArea(ENUMS.AreaAtuacao area) {
        this.area = area;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public ProfissionalSaude getProfissional() {
        return profissional;
    }

    public void setProfissional(ProfissionalSaude profissional) {
        this.profissional = profissional;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }
}
