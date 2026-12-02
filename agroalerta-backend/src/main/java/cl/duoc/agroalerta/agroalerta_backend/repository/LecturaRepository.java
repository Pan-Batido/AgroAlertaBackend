package cl.duoc.agroalerta.agroalerta_backend.repository;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LecturaRepository extends JpaRepository<Lectura, Long> {
    Optional<Lectura> findFirstByEstacionIdOrderByTomadaEnDesc(Long estacionId);
    List<Lectura> findTop50ByEstacionIdOrderByTomadaEnDesc(Long estacionId);
}
