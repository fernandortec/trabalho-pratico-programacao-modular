package br.pucminas.hospital.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.ProfissionalSaude;

public interface ProfissionalSaudeRepositorio extends MongoRepository<ProfissionalSaude, String> {

    Optional<ProfissionalSaude> findByRegistro(String registro);

    boolean existsByRegistro(String registro);

    boolean existsByRegistroAndIdNot(String registro, String id);

    List<ProfissionalSaude> findByEspecialidadeIgnoreCase(String especialidade);

    default Optional<ProfissionalSaude> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
