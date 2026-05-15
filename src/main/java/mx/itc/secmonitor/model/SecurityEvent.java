package mx.itc.secmonitor.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Entidad que representa un evento de seguridad.
 * Se persiste en MySQL y se transmite via WebSocket al frontend.
 *
 * Tipos de evento:
 *   ESCANEO_PUERTOS  — nmap/bot escaneando tu IP
 *   BRUTE_FORCE_SSH  — intentos repetidos de login SSH
 *   KNOCK_VALIDO     — secuencia de port knocking correcta recibida
 *   BLOCK_MANUAL     — IP bloqueada manualmente desde el dashboard
 *   SURICATA_ALERTA  — detección de patrón por Suricata IDS
 */
@Entity
@Table(name = "security_events", indexes = {
    @Index(name = "idx_timestamp", columnList = "timestamp"),
    @Index(name = "idx_tipo",      columnList = "tipo"),
    @Index(name = "idx_ip_origen", columnList = "ipOrigen")
})
@Data
@NoArgsConstructor
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    /** ESCANEO_PUERTOS | BRUTE_FORCE_SSH | KNOCK_VALIDO | BLOCK_MANUAL | SURICATA_ALERTA */
    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(nullable = false, length = 45)
    private String ipOrigen;

    /** Detalle adicional: puertos escaneados, intentos, comando, etc. */
    @Column(length = 500)
    private String detalle;

    /** Acción que tomó el sistema: BLOQUEADO | ALERTADO | IGNORADO | MANUAL */
    @Column(nullable = false, length = 20)
    private String accion;

    /** País de origen resuelto por GeoIP (opcional, puede ser null) */
    @Column(length = 3)
    private String paisCodigo;

    public SecurityEvent(String tipo, String ipOrigen, String detalle, String accion) {
        this.timestamp = LocalDateTime.now();
        this.tipo      = tipo;
        this.ipOrigen  = ipOrigen;
        this.detalle   = detalle;
        this.accion    = accion;
    }
}
