package br.pucminas.hospital.modelo;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Document(collection = "quartos")
public class Quarto {

    @Id
    private String numeroId;

    private String nome;

    private String setor;

    @NotNull(message = "é obrigatório")
    private Integer andar = 1;

    @NotNull(message = "é obrigatório")
    @Min(value = 1, message = "deve ser no mínimo 1")
    private Integer capacidadeMax;

    private TipoQuarto tipo;

    private Boolean disponivel = true;

    @Transient
    private int ocupacaoAtual;

    public int getOcupacaoAtual() {
        return ocupacaoAtual;
    }

    public void setOcupacaoAtual(int ocupacaoAtual) {
        this.ocupacaoAtual = ocupacaoAtual;
    }

    @JsonIgnore
    public boolean isHabilitado() {
        return !Boolean.FALSE.equals(disponivel);
    }

    public String getNumeroId() {
        return numeroId;
    }

    public void setNumeroId(String numeroId) {
        this.numeroId = numeroId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSetor() {
        return setor;
    }

    public void setSetor(String setor) {
        this.setor = setor;
    }

    public Integer getAndar() {
        return andar;
    }

    public void setAndar(Integer andar) {
        this.andar = andar;
    }

    public Integer getCapacidadeMax() {
        return capacidadeMax;
    }

    public void setCapacidadeMax(Integer capacidadeMax) {
        this.capacidadeMax = capacidadeMax;
    }

    public TipoQuarto getTipo() {
        return tipo == null ? TipoQuarto.INTERNACAO : tipo;
    }

    public void setTipo(TipoQuarto tipo) {
        this.tipo = tipo;
    }

    public Boolean getDisponivel() {
        return isHabilitado() && (getTipo() == TipoQuarto.CIRURGIA
                || (capacidadeMax != null && ocupacaoAtual < capacidadeMax));
    }

    public void setDisponivel(Boolean disponivel) {
        this.disponivel = disponivel;
    }
}
