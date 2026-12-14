package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;

public interface ReporteRepository extends JpaRepository<Reporte, Integer> {
    List<Reporte> findAllByOrderByFechaGeneracionDesc();
    List<Reporte> findByTipoReporteOrderByFechaGeneracionDesc(TipoReporte tipo);
}
