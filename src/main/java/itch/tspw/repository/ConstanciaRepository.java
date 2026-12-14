package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Constancia;

public interface ConstanciaRepository extends JpaRepository<Constancia, Integer> {
    List<Constancia> findAllByOrderByFechaEmisionDesc();
    // Las de un evento, ordenadas por nombre del participante
    List<Constancia> findByEvento_IdEventoOrderByUsuario_NombreAsc(Integer idEvento);
    // Por nombre del participante
    List<Constancia> findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaEmisionDesc(
            String nombre, String apellidos);
    // Las de un usuario (para "Mis constancias")
    List<Constancia> findByUsuario_IdUsuarioOrderByFechaEmisionDesc(Integer idUsuario);
    // Para verificar y descargar por folio
    Constancia findByFolioUnico(String folioUnico);
    // La constancia activa de una inscripción (solo hay una por inscripción)
    Constancia findFirstByInscripcion_IdInscripcion(Integer idInscripcion);
    long countByEvento_IdEvento(Integer idEvento);
    // Busca una constancia ELIMINADA (estatus 0) de esa inscripción, para reactivarla (consulta nativa)
    @Query(value = "SELECT * FROM constancias WHERE id_inscripcion = ?1 AND estatus = 0 LIMIT 1", nativeQuery = true)
    Constancia buscarInactivaPorInscripcion(Integer idInscripcion);
}
