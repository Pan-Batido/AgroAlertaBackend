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
@Table(name = "estacion")
@Getter @Setter @NoArgsConstructor
public class Estacion {
    public enum Tipo { CUARTEL, PRINCIPAL }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Tipo tipo = Tipo.CUARTEL;

    @Column(nullable = false)
    private int orden;

    public Estacion(String codigo, String nombre, Tipo tipo, int orden) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.tipo = tipo;
        this.orden = orden;
    }
}
