package mx.itc.secmonitor.controller;

import lombok.RequiredArgsConstructor;
import mx.itc.secmonitor.model.SecurityEvent;
import mx.itc.secmonitor.repository.SecurityEventRepository;
import mx.itc.secmonitor.service.FirewallService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * API REST consumida por el JavaScript del dashboard.
 *
 * GET  /api/events              → últimos 100 eventos (JSON)
 * GET  /api/events?tipo=X       → filtrar por tipo
 * GET  /api/stats               → contadores para las tarjetas superiores
 * GET  /api/blocked             → IPs bloqueadas activas
 * POST /api/block  {ip, razon}  → bloquear IP (fetch desde JS)
 * POST /api/unblock/{id}        → liberar IP (fetch desde JS)
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final SecurityEventRepository eventRepo;
    private final FirewallService         firewallService;

    @GetMapping("/events")
    public List<SecurityEvent> eventos(
            @RequestParam(required = false) String tipo) {
        return tipo != null
            ? eventRepo.findByTipoOrderByTimestampDesc(tipo)
            : eventRepo.findTop100ByOrderByTimestampDesc();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        LocalDateTime hace24h = LocalDateTime.now().minusHours(24);
        LocalDateTime hace7d  = LocalDateTime.now().minusDays(7);
        return Map.of(
            "ataques24h",   eventRepo.contarAtaquesDesde(hace24h),
            "ataques7d",    eventRepo.contarAtaquesDesde(hace7d),
            "bloqueadas",   firewallService.listarBloqueadas().size(),
            "timestamp",    LocalDateTime.now().toString()
        );
    }

    @GetMapping("/blocked")
    public ResponseEntity<?> bloqueadas() {
        return ResponseEntity.ok(firewallService.listarBloqueadas());
    }

    @PostMapping("/block")
    public ResponseEntity<Map<String, Object>> bloquear(
            @RequestBody Map<String, String> body) {
        String ip    = body.getOrDefault("ip", "").trim();
        String razon = body.getOrDefault("razon", "API request");
        boolean ok   = firewallService.bloquearIp(ip, razon);
        return ResponseEntity.ok(Map.of(
            "ok",      ok,
            "ip",      ip,
            "mensaje", ok ? "IP bloqueada" : "Error: IP inválida o ya bloqueada"
        ));
    }

    @PostMapping("/unblock/{id}")
    public ResponseEntity<Map<String, Object>> liberar(@PathVariable Long id) {
        var bloq = firewallService.listarBloqueadas().stream()
            .filter(b -> b.getId().equals(id)).findFirst();
        if (bloq.isEmpty()) return ResponseEntity.notFound().build();
        boolean ok = firewallService.liberarIp(bloq.get().getIp());
        return ResponseEntity.ok(Map.of("ok", ok, "ip", bloq.get().getIp()));
    }
}
