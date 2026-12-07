package br.pucminas.hospital.repositorio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.Consulta;

public interface ConsultaRepositorio extends MongoRepository<Consulta, String> {

    List<Consulta> findByPacienteId(String pacienteId);

    List<Consulta> findByDataHora(LocalDateTime dataHora);

    default Optional<Consulta> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
