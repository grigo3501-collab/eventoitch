package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.Clima;

public interface ClimaRepository extends JpaRepository<Clima, Integer> {
    // Todas, las más recientes primero
    List<Clima> findAllByOrderByFechaConsultaDesc();
    // Las de un evento
    List<Clima> findByEvento_IdEventoOrderByFechaConsultaDesc(Integer idEvento);
    // Solo las que marcaron riesgo
    List<Clima> findByAlertaRiesgoTrueOrderByFechaConsultaDesc();
    // Las de un evento que marcaron riesgo
    List<Clima> findByEvento_IdEventoAndAlertaRiesgoTrueOrderByFechaConsultaDesc(Integer idEvento);
}
