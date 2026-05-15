package mx.itc.secmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SecMonitor — Monitor de seguridad domiciliaria
 * Telmex / Izzi + Fedora Linux
 *
 * Arrancar: mvn spring-boot:run
 * Acceder:  http://localhost:8080
 */
@SpringBootApplication
@EnableScheduling   // activa el poller de events.json
public class SecMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecMonitorApplication.class, args);
    }
}
