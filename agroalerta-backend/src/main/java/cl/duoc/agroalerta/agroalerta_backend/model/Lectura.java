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

/** Una fila = una toma de las 6 mediciones de una estacion. */
@Entity
@Table(name = "lectura", uniqueConstraints = @UniqueConstraint(columnNames = {"estacion_id", "tomada_en"}))
@Getter @Setter @NoArgsConstructor
public class Lectura {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estacion_id", nullable = false)
    private Estacion estacion;

    @Column(name = "tomada_en", nullable = false)
    private LocalDateTime tomadaEn;

    @Column(name = "humedad_suelo", nullable = false, precision = 5, scale = 1)
    private BigDecimal humedadSuelo;

    @Column(nullable = false, precision = 5, scale = 1)
    private BigDecimal temperatura;

    @Column(name = "humedad_relativa", nullable = false, precision = 5, scale = 1)
    private BigDecimal humedadRelativa;

    @Column(name = "radiacion_solar", nullable = false, precision = 7, scale = 1)
    private BigDecimal radiacionSolar;

    @Column(name = "nivel_estanque", nullable = false, precision = 5, scale = 1)
    private BigDecimal nivelEstanque;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal caudal;

    /** Valor segun el codigo de parametro_sensor. */
    public BigDecimal valor(String codigo) {
        return switch (codigo) {
            case "HUMEDAD_SUELO" -> humedadSuelo;
            case "TEMPERATURA" -> temperatura;
            case "HUMEDAD_RELATIVA" -> humedadRelativa;
            case "RADIACION_SOLAR" -> radiacionSolar;
            case "NIVEL_ESTANQUE" -> nivelEstanque;
            case "CAUDAL" -> caudal;
            default -> null;
        };
    }
}
