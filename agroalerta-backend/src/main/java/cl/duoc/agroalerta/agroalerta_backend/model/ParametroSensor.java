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

/** Rango "bueno" de cada medicion. Fuera de rango => sensor MALO. */
@Entity
@Table(name = "parametro_sensor")
@Getter @Setter @NoArgsConstructor
public class ParametroSensor {
    @Id @Column(length = 30)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 10)
    private String unidad;

    @Column(nullable = false)
    private int decimales;

    @Column(name = "min_ok", precision = 8, scale = 2)
    private BigDecimal minOk;

    @Column(name = "max_ok", precision = 8, scale = 2)
    private BigDecimal maxOk;

    public ParametroSensor(String codigo, String nombre, String unidad, int decimales, double min, double max) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.unidad = unidad;
        this.decimales = decimales;
        this.minOk = BigDecimal.valueOf(min);
        this.maxOk = BigDecimal.valueOf(max);
    }

    public boolean enRango(BigDecimal valor) {
        return valor.compareTo(minOk) >= 0 && valor.compareTo(maxOk) <= 0;
    }
}
