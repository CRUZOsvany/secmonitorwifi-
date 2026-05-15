package mx.itc.secmonitor.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Registro de IPs en la lista negra de firewalld.
 * Cuando el sistema bloquea una IP, se guarda aquí para historial
 * y para poder desbanearla desde el dashboard.
 */
@Entity
@Table(name = "blocked_ips")
@Data
@NoArgsConstructor
public class BlockedIp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 45)
    private String ip;

    @Column(nullable = false)
    private LocalDateTime bloqueadoEn;

    @Column(length = 50)
    private String razon;

    /** ACTIVO | LIBERADO */
    @Column(nullable = false, length = 10)
    private String estado = "ACTIVO";

    private LocalDateTime liberadoEn;

    public BlockedIp(String ip, String razon) {
        this.ip          = ip;
        this.bloqueadoEn = LocalDateTime.now();
        this.razon       = razon;
        this.estado      = "ACTIVO";
    }
}
