package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.CodigoQr;

public interface CodigoQrRepository extends JpaRepository<CodigoQr, Integer> {
    List<CodigoQr> findAllByOrderByFechaGeneracionDesc();
    // Busca el QR por el texto que trae dentro (al escanearlo)
    CodigoQr findByCodigoHash(String codigoHash);
    // El QR de una inscripción
    CodigoQr findByInscripcion_IdInscripcion(Integer idInscripcion);
    // QR de un evento
    List<CodigoQr> findByInscripcion_Evento_IdEventoOrderByFechaGeneracionDesc(Integer idEvento);
}
