package br.pucminas.hospital.repositorio;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.ObservacaoRegistro;

public interface ObservacaoRegistroRepositorio extends MongoRepository<ObservacaoRegistro, String> {

    List<ObservacaoRegistro> findByPacienteIdOrderByDataHoraAsc(String pacienteId);

    List<ObservacaoRegistro> findByConsultaIdOrderByDataHoraAsc(String consultaId);

    List<ObservacaoRegistro> findByInternacaoIdOrderByDataHoraAsc(String internacaoId);

    List<ObservacaoRegistro> findByAtendimentoIdOrderByDataHoraAsc(String atendimentoId);
}
