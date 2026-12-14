package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.TipoUsuario;

public interface TipoUsuarioRepository extends JpaRepository<TipoUsuario, Integer> {
    TipoUsuario findByNombre(String nombre);
    List<TipoUsuario> findAllByOrderByNombreAsc();
}
