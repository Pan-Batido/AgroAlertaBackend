package cl.duoc.agroalerta.agroalerta_backend.repository;

import cl.duoc.agroalerta.agroalerta_backend.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccionAlertaRepository extends JpaRepository<AccionAlerta, Long> {
    boolean existsByAlertaIdAndUsuarioIdAndAccion(Long alertaId, Long usuarioId, String accion);
    Optional<AccionAlerta> findFirstByAlertaIdOrderByFechaServidorAsc(Long alertaId);
}
