package mx.itc.secmonitor.controller;

import lombok.RequiredArgsConstructor;
import mx.itc.secmonitor.repository.SecurityEventRepository;
import mx.itc.secmonitor.service.FirewallService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * Controlador principal del dashboard.
 * GET  /          → redirige a /actual
 * GET  /actual    → vista Estado Actual (Thymeleaf)
 * GET  /historial → vista Historial (Thymeleaf)
 * POST /bloquear  → bloquear IP desde el formulario
 * POST /liberar   → liberar IP bloqueada
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final SecurityEventRepository eventRepo;
    private final FirewallService         firewallService;

    @GetMapping("/")
    public String index() {
        return "redirect:/actual";
    }

    /**
     * Vista Estado Actual.
     * Muestra: servicios, info modem, dispositivos, acciones de bloqueo.
     * Los datos en tiempo real llegan via WebSocket (no recarga de página).
     */
    @GetMapping("/actual")
    public String actual(Model model) {
        model.addAttribute("bloqueadas",   firewallService.listarBloqueadas());
        model.addAttribute("totalAtaques", eventRepo.contarAtaquesDesde(
            LocalDateTime.now().minusHours(24)
        ));
        return "actual/index";
    }

    /**
     * Vista Historial.
     * Muestra: tabla de eventos filtrable + recomendaciones.
     */
    @GetMapping("/historial")
    public String historial(
            @RequestParam(defaultValue = "TODOS") String filtro,
            Model model) {

        var eventos = filtro.equals("TODOS")
            ? eventRepo.findTop100ByOrderByTimestampDesc()
            : eventRepo.findByTipoOrderByTimestampDesc(filtro);

        model.addAttribute("eventos",       eventos);
        model.addAttribute("filtroActivo",  filtro);
        model.addAttribute("totalAtaques",  eventRepo.contarAtaquesDesde(
            LocalDateTime.now().minusDays(7)));
        model.addAttribute("totalBloqueadas", firewallService.listarBloqueadas().size());
        return "historial/index";
    }

    /**
     * Bloquear IP desde formulario HTML.
     * Redirige de vuelta a /actual con mensaje de resultado.
     */
    @PostMapping("/bloquear")
    public String bloquearIp(@RequestParam String ip,
                             @RequestParam(defaultValue = "Manual") String razon,
                             RedirectAttributes ra) {
        boolean ok = firewallService.bloquearIp(ip.trim(), razon);
        if (ok) ra.addFlashAttribute("exito", "IP " + ip + " bloqueada correctamente.");
        else    ra.addFlashAttribute("error", "No se pudo bloquear " + ip + ". Verifica que sea una IPv4 válida.");
        return "redirect:/actual";
    }

    /**
     * Liberar (desbanear) una IP.
     */
    @PostMapping("/liberar/{id}")
    public String liberarIp(@PathVariable Long id, RedirectAttributes ra) {
        firewallService.listarBloqueadas().stream()
            .filter(b -> b.getId().equals(id))
            .findFirst()
            .ifPresentOrElse(b -> {
                firewallService.liberarIp(b.getIp());
                ra.addFlashAttribute("exito", "IP " + b.getIp() + " liberada.");
            }, () -> ra.addFlashAttribute("error", "ID no encontrado."));
        return "redirect:/actual";
    }
}
