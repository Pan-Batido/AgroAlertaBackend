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
@Table(name = "actuador")
@Getter @Setter @NoArgsConstructor
public class Actuador {
    public enum Tipo { VALVULA, BOMBA, ANTIHELADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estacion_id", nullable = false)
    private Estacion estacion;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 15)
    private Tipo tipo;

    @Column(nullable = false)
    private boolean activo;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now(ZoneOffset.UTC);

    public Actuador(Estacion estacion, String nombre, Tipo tipo, boolean activo) {
        this.estacion = estacion;
        this.nombre = nombre;
        this.tipo = tipo;
        this.activo = activo;
    }
}
