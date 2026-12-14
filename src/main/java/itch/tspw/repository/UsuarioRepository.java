package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    List<Usuario> findAllByOrderByNombreAscApellidosAsc();
    // Por tipo de usuario (ESTUDIANTE, DOCENTE, ...)
    List<Usuario> findByTipoUsuario_NombreOrderByNombreAscApellidosAsc(String tipo);
    // Por varios tipos (ej. DOCENTE e INVITADO para el organizador)
    List<Usuario> findByTipoUsuario_NombreInAndEstadoOrderByNombreAscApellidosAsc(List<String> tipos, Integer estado);
    // Solo los activos
    List<Usuario> findByEstadoOrderByNombreAscApellidosAsc(Integer estado);
    // Busca por nombre, apellidos, número de control o RFC
    @Query("SELECT u FROM Usuario u WHERE LOWER(CONCAT(u.nombre, ' ', u.apellidos)) LIKE LOWER(CONCAT('%', ?1, '%')) "
         + "OR LOWER(u.numeroControl) LIKE LOWER(CONCAT('%', ?1, '%')) OR LOWER(u.rfc) LIKE LOWER(CONCAT('%', ?1, '%')) "
         + "ORDER BY u.nombre, u.apellidos")
    List<Usuario> buscarPorTexto(String texto);
    Usuario findByNumeroControlIgnoreCase(String numeroControl);
    Usuario findByRfcIgnoreCase(String rfc);
    long countByTipoUsuario_Nombre(String tipo);
}
