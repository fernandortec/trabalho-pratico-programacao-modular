package br.pucminas.hospital.repositorio;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.Paciente;

public interface PacienteRepositorio extends MongoRepository<Paciente, String> {

    Optional<Paciente> findByCpf(String cpf);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, String id);

    default Optional<Paciente> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
