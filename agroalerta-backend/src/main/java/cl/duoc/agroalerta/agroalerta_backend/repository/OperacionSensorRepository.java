package cl.duoc.agroalerta.agroalerta_backend.repository;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperacionSensorRepository extends JpaRepository<OperacionSensor, Long> {
    List<OperacionSensor> findByEstacionId(Long estacionId);
    Optional<OperacionSensor> findByEstacionIdAndCodigoSensor(Long estacionId, String codigoSensor);
}
