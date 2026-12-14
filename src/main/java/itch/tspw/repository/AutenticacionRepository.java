package itch.tspw.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.Autenticacion;

public interface AutenticacionRepository extends JpaRepository<Autenticacion, Integer> {
    // Para el inicio de sesión
    Autenticacion findByUsernameIgnoreCase(String username);
    // La autenticación de un usuario
    Autenticacion findByUsuario_IdUsuario(Integer idUsuario);
    boolean existsByUsernameIgnoreCase(String username);
}
