package mx.itc.secmonitor.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mx.itc.secmonitor.model.BlockedIp;
import mx.itc.secmonitor.model.SecurityEvent;
import mx.itc.secmonitor.repository.BlockedIpRepository;
import mx.itc.secmonitor.repository.SecurityEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Ejecuta comandos reales de firewalld en el sistema operativo.
 *
 * REQUISITO: El usuario que corre Spring Boot necesita sudo
 * sin contraseña para firewall-cmd. Configurar en /etc/sudoers:
 *
 *   tuusuario ALL=(ALL) NOPASSWD: /usr/sbin/firewall-cmd
 *
 * Validación: Solo acepta IPs válidas IPv4/IPv6 para evitar
 * inyección de comandos (el riesgo más importante aquí).
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class FirewallService {

    private final BlockedIpRepository  blockedRepo;
    private final SecurityEventRepository eventRepo;

    @Value("${secmonitor.block-command}")
    private String blockCommandTemplate;

    // Validación estricta de IPv4
    private static final Pattern IPV4 = Pattern.compile(
        "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$"
    );

    /**
     * Bloquea una IP en firewalld y la registra en la base de datos.
     * @return true si el comando se ejecutó correctamente
     */
    public boolean bloquearIp(String ip, String razon) {
        // 1. Validar formato IP (CRÍTICO: previene command injection)
        if (!esIpValida(ip)) {
            log.warn("IP inválida rechazada: '{}'", ip);
            return false;
        }

        // 2. Verificar si ya está bloqueada
        if (blockedRepo.existsByIpAndEstado(ip, "ACTIVO")) {
            log.info("IP {} ya está bloqueada.", ip);
            return true;
        }

        // 3. Ejecutar comando en el SO
        String cmd = blockCommandTemplate.replace("%IP%", ip);
        boolean exito = ejecutarComando(cmd);

        if (exito) {
            // 4. Persistir en BD
            blockedRepo.save(new BlockedIp(ip, razon));

            // 5. Registrar el evento
            eventRepo.save(new SecurityEvent(
                "BLOCK_MANUAL", ip, "Bloqueado manualmente: " + razon, "BLOQUEADO"
            ));

            // 6. Hacer el bloqueo permanente (reload)
            ejecutarComando("sudo firewall-cmd --reload");
            log.info("IP {} bloqueada exitosamente.", ip);
        }
        return exito;
    }

    /**
     * Libera una IP bloqueada (desban).
     */
    public boolean liberarIp(String ip) {
        if (!esIpValida(ip)) return false;

        String cmd = String.format(
            "sudo firewall-cmd --zone=drop --remove-rich-rule=" +
            "'rule family=ipv4 source address=%s drop' --permanent", ip
        );
        boolean exito = ejecutarComando(cmd);

        if (exito) {
            blockedRepo.findByIp(ip).ifPresent(b -> {
                b.setEstado("LIBERADO");
                b.setLiberadoEn(LocalDateTime.now());
                blockedRepo.save(b);
            });
            ejecutarComando("sudo firewall-cmd --reload");
            log.info("IP {} liberada.", ip);
        }
        return exito;
    }

    public List<BlockedIp> listarBloqueadas() {
        return blockedRepo.findByEstadoOrderByBloqueadoEnDesc("ACTIVO");
    }

    // ── Helpers privados ──────────────────────────────────────────────────────

    private boolean esIpValida(String ip) {
        return ip != null && IPV4.matcher(ip.trim()).matches();
    }

    private boolean ejecutarComando(String comando) {
        try {
            // Usar array para evitar shell injection (NO usar Runtime.exec(String))
            ProcessBuilder pb = new ProcessBuilder(comando.split("\\s+"));
            pb.redirectErrorStream(true);
            Process p = pb.start();
            int exitCode = p.waitFor();
            log.debug("Comando '{}' → exit {}", comando, exitCode);
            return exitCode == 0;
        } catch (IOException | InterruptedException e) {
            log.error("Error ejecutando comando: {}", e.getMessage());
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
