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

@Entity
@Table(name = "alerta")
@Getter @Setter @NoArgsConstructor
public class Alerta {
    public enum Tipo { HELADA, FUGA, NIVEL_AGUA, HUMEDAD_SUELO, RIEGO }
    public enum Severidad { CRITICA, ADVERTENCIA, INFORMATIVA }
    public enum Estado { PENDIENTE, ATENDIDA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estacion_id", nullable = false)
    private Estacion estacion;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private Severidad severidad;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String mensaje;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private Estado estado = Estado.PENDIENTE;

    @Column(name = "detectada_en", nullable = false)
    private LocalDateTime detectadaEn;

    @Column(name = "atendida_en")
    private LocalDateTime atendidaEn;
}
