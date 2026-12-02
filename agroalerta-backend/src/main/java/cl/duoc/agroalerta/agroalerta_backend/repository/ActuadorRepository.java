package cl.duoc.agroalerta.agroalerta_backend.repository;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActuadorRepository extends JpaRepository<Actuador, Long> {
    long countByActivo(boolean activo);
    List<Actuador> findByEstacionIdOrderByIdAsc(Long estacionId);
}
