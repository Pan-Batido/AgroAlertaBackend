package cl.duoc.agroalerta.agroalerta_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Estado operativo de un sensor de una estacion (lo cambia el tecnico): OK, EN_MANTENCION o ERROR. */
@Entity
@Table(name = "estado_sensor", uniqueConstraints = @UniqueConstraint(name = "uq_estado_sensor", columnNames = {"estacion_id", "codigo_sensor"}))
@Getter @Setter @NoArgsConstructor
public class OperacionSensor {
    public enum Estado { OK, EN_MANTENCION, ERROR }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estacion_id", nullable = false)
    private Estacion estacion;

    @Column(name = "codigo_sensor", nullable = false, length = 30)
    private String codigoSensor;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private Estado estado = Estado.OK;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now(ZoneOffset.UTC);

    @Column(name = "actualizado_por", nullable = false, length = 50)
    private String actualizadoPor;

    public OperacionSensor(Estacion estacion, String codigoSensor, Estado estado, String actualizadoPor) {
        this.estacion = estacion;
        this.codigoSensor = codigoSensor;
        this.estado = estado;
        this.actualizadoPor = actualizadoPor;
    }
}
