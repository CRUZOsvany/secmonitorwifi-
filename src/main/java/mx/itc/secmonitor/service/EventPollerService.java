package mx.itc.secmonitor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mx.itc.secmonitor.model.SecurityEvent;
import mx.itc.secmonitor.repository.SecurityEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee el archivo events.json que genera monitor.py cada 30 segundos.
 * Detecta líneas nuevas, las persiste en MySQL y las envía
 * al frontend via WebSocket (STOMP topic /topic/events).
 *
 * Format de cada línea en events.json:
 * {"timestamp":"2026-05-12T14:32:01","tipo":"ESCANEO_PUERTOS","ip":"201.115.32.87","detalle":"14 puertos"}
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class EventPollerService {

    private final SecurityEventRepository eventRepo;
    private final SimpMessagingTemplate   websocket;
    private final ObjectMapper            mapper = new ObjectMapper();

    @Value("${secmonitor.events-file}")
    private String eventsFilePath;

    // Última línea leída (puntero de archivo)
    private long lastReadPosition = 0;

    /**
     * Se ejecuta cada 5 segundos (configurable en application.properties).
     * Lee el archivo desde la última posición conocida para evitar
     * reprocesar eventos antiguos.
     */
    @Scheduled(fixedDelayString = "${secmonitor.poll-interval:5000}")
    public void pollEventsFile() {
        File file = new File(eventsFilePath);
        if (!file.exists()) {
            log.debug("Archivo {} no encontrado. Esperando...", eventsFilePath);
            return;
        }

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long fileLength = raf.length();

            // Si el archivo fue rotado/truncado, reiniciar puntero
            if (fileLength < lastReadPosition) {
                log.info("Archivo events.json rotado. Reiniciando puntero.");
                lastReadPosition = 0;
            }

            if (fileLength == lastReadPosition) return; // sin cambios

            raf.seek(lastReadPosition);
            List<SecurityEvent> nuevos = new ArrayList<>();
            String line;

            while ((line = raf.readLine()) != null) {
                if (line.isBlank()) continue;
                SecurityEvent ev = parseLine(line);
                if (ev != null) nuevos.add(ev);
            }

            lastReadPosition = raf.getFilePointer();

            if (!nuevos.isEmpty()) {
                eventRepo.saveAll(nuevos);
                // Broadcast a todos los clientes conectados al dashboard
                nuevos.forEach(ev ->
                    websocket.convertAndSend("/topic/events", ev)
                );
                log.info("{} nuevos eventos procesados", nuevos.size());
            }

        } catch (IOException e) {
            log.error("Error leyendo {}: {}", eventsFilePath, e.getMessage());
        }
    }

    private SecurityEvent parseLine(String line) {
        try {
            JsonNode node = mapper.readTree(line);
            SecurityEvent ev = new SecurityEvent(
                node.path("tipo").asText("DESCONOCIDO"),
                node.path("ip").asText("0.0.0.0"),
                node.path("detalle").asText(""),
                node.path("accion").asText("ALERTADO")
            );
            // Parsear timestamp si viene en el JSON, sino usar ahora
            String ts = node.path("timestamp").asText("");
            if (!ts.isBlank()) {
                try { ev.setTimestamp(LocalDateTime.parse(ts)); }
                catch (Exception ignored) {}
            }
            return ev;
        } catch (Exception e) {
            log.warn("Línea JSON inválida ignorada: {}", line);
            return null;
        }
    }
}
