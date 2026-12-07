package br.pucminas.hospital.modelo;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Document(collection = "atendimentos")
public class AtendimentoComplementar {

    @Id
    private String id;

    private String tipo;

    @DocumentReference
    private Paciente paciente;

    @DocumentReference
    private ProfissionalSaude profissional;

    @DocumentReference
    private Quarto quarto;

    private LocalDateTime dataHora;

    private ENUMS.PrioridadeAtendimento prioridade;

    private ENUMS.AreaAtuacaoCirurgica tipoCirurgia;

    private String descricao;

    private String situacao;

    private LocalDateTime dataHoraEfetiva;

    private Integer duracaoMinutos;

    @Version
    private Long versao;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }
    public ProfissionalSaude getProfissional() { return profissional; }
    public void setProfissional(ProfissionalSaude profissional) { this.profissional = profissional; }
    public Quarto getQuarto() { return quarto; }
    public void setQuarto(Quarto quarto) { this.quarto = quarto; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public ENUMS.PrioridadeAtendimento getPrioridade() { return prioridade; }
    public void setPrioridade(ENUMS.PrioridadeAtendimento prioridade) { this.prioridade = prioridade; }
    public ENUMS.AreaAtuacaoCirurgica getTipoCirurgia() { return tipoCirurgia; }
    public void setTipoCirurgia(ENUMS.AreaAtuacaoCirurgica tipoCirurgia) { this.tipoCirurgia = tipoCirurgia; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getSituacao() { return situacao; }
    public void setSituacao(String situacao) { this.situacao = situacao; }
    public LocalDateTime getDataHoraEfetiva() { return dataHoraEfetiva; }
    public void setDataHoraEfetiva(LocalDateTime dataHoraEfetiva) { this.dataHoraEfetiva = dataHoraEfetiva; }
    public int getDuracaoMinutos() { return duracaoMinutos == null ? 60 : duracaoMinutos; }
    public void setDuracaoMinutos(Integer duracaoMinutos) { this.duracaoMinutos = duracaoMinutos; }
    public LocalDateTime getDataHoraFimPrevista() {
        return dataHora == null ? null : dataHora.plusMinutes(getDuracaoMinutos());
    }
}
