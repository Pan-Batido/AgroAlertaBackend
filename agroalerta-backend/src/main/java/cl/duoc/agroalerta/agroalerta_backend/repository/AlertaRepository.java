package cl.duoc.agroalerta.agroalerta_backend.repository;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findAllByOrderByDetectadaEnDesc();
    long countByEstado(Alerta.Estado estado);
    long countByEstadoAndSeveridad(Alerta.Estado estado, Alerta.Severidad severidad);
    long countByEstacionIdAndEstado(Long estacionId, Alerta.Estado estado);
    boolean existsByEstacionIdAndTipoAndEstado(Long estacionId, Alerta.Tipo tipo, Alerta.Estado estado);
}
