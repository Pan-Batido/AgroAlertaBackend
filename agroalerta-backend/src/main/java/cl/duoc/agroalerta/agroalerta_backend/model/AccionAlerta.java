package cl.duoc.agroalerta.agroalerta_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Trazabilidad: quien acepto la alerta y cuando (hora real del toque en el telefono). */
@Entity
@Table(name = "accion_alerta", uniqueConstraints = @UniqueConstraint(columnNames = {"alerta_id", "usuario_id", "accion"}))
@Getter @Setter @NoArgsConstructor
public class AccionAlerta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "alerta_id", nullable = false)
    private Alerta alerta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 20)
    private String accion = "ACEPTADA";

    @Column(name = "fecha_dispositivo", nullable = false)
    private LocalDateTime fechaDispositivo;

    @Column(name = "fecha_servidor", nullable = false)
    private LocalDateTime fechaServidor = LocalDateTime.now(ZoneOffset.UTC);
}
