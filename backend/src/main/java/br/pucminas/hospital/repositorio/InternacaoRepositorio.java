package br.pucminas.hospital.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import br.pucminas.hospital.modelo.Internacao;

public interface InternacaoRepositorio extends MongoRepository<Internacao, String> {

    List<Internacao> findByQuartoNumeroIdAndDataEfetivaAltaIsNull(String numeroId);

    List<Internacao> findByPacienteId(String pacienteId);

    boolean existsByPacienteIdAndDataEfetivaAltaIsNull(String pacienteId);

    boolean existsByPacienteIdAndDataEfetivaAltaIsNullAndIdNot(String pacienteId, String id);

    default Optional<Internacao> buscarParaAtualizar(String id) {
        return findById(id);
    }
}
