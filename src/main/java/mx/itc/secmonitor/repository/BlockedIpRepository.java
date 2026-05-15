package mx.itc.secmonitor.repository;

import mx.itc.secmonitor.model.BlockedIp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BlockedIpRepository extends JpaRepository<BlockedIp, Long> {

    List<BlockedIp> findByEstadoOrderByBloqueadoEnDesc(String estado);

    Optional<BlockedIp> findByIp(String ip);

    boolean existsByIpAndEstado(String ip, String estado);
}
