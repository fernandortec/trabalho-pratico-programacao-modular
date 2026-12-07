package br.pucminas.hospital.repositorio;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.EncaminhamentoRegistro;

public interface EncaminhamentoRegistroRepositorio extends MongoRepository<EncaminhamentoRegistro, String> {

    List<EncaminhamentoRegistro> findByPacienteId(String pacienteId);
}
