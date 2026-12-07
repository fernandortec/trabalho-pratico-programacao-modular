package br.pucminas.hospital.modelo;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document(collection = "encaminhamentos")
public class EncaminhamentoRegistro {

    @Id
    private String id;

    @DocumentReference
    private Paciente paciente;

    @DocumentReference
    private ProfissionalSaude solicitante;

    @DocumentReference
    private ProfissionalSaude especialista;

    private ENUMS.AreaAtuacao area;

    private String motivo;

    private LocalDateTime dataHora;

    @Version
    private Long versao;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }
    public ProfissionalSaude getSolicitante() { return solicitante; }
    public void setSolicitante(ProfissionalSaude solicitante) { this.solicitante = solicitante; }
    public ProfissionalSaude getEspecialista() { return especialista; }
    public void setEspecialista(ProfissionalSaude especialista) { this.especialista = especialista; }
    public ENUMS.AreaAtuacao getArea() { return area; }
    public void setArea(ENUMS.AreaAtuacao area) { this.area = area; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
}
