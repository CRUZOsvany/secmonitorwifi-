package mx.itc.secmonitor.repository;

import mx.itc.secmonitor.model.SecurityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {

    // Últimos N eventos (para el historial)
    List<SecurityEvent> findTop100ByOrderByTimestampDesc();

    // Filtrar por tipo
    List<SecurityEvent> findByTipoOrderByTimestampDesc(String tipo);

    // Contar ataques de las últimas 24 horas
    @Query("SELECT COUNT(e) FROM SecurityEvent e WHERE e.timestamp >= :desde AND e.tipo IN ('ESCANEO_PUERTOS','BRUTE_FORCE_SSH')")
    long contarAtaquesDesde(@Param("desde") LocalDateTime desde);

    // Eventos entre fechas (para gráfica histórica)
    List<SecurityEvent> findByTimestampBetweenOrderByTimestampDesc(
        LocalDateTime inicio, LocalDateTime fin);

    // Ataques por hora (para la gráfica del dashboard)
    @Query("SELECT HOUR(e.timestamp) as hora, COUNT(e) as total " +
           "FROM SecurityEvent e " +
           "WHERE e.timestamp >= :desde AND e.tipo IN ('ESCANEO_PUERTOS','BRUTE_FORCE_SSH') " +
           "GROUP BY HOUR(e.timestamp) ORDER BY hora")
    List<Object[]> ataquesPorHora(@Param("desde") LocalDateTime desde);
}
