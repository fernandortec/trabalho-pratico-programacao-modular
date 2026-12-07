package br.pucminas.hospital.repositorio;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.Quarto;

public interface QuartoRepositorio extends MongoRepository<Quarto, String> {

    default Optional<Quarto> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
