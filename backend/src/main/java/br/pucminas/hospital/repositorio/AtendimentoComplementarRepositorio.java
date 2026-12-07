package br.pucminas.hospital.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.AtendimentoComplementar;

public interface AtendimentoComplementarRepositorio extends MongoRepository<AtendimentoComplementar, String> {

    List<AtendimentoComplementar> findByTipo(String tipo);

    List<AtendimentoComplementar> findByPacienteId(String pacienteId);

    default Optional<AtendimentoComplementar> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
