package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Categoria;

// JpaRepository ya trae findAll, findById, save, deleteById
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
    // Spring genera la consulta por el nombre del método: WHERE nombre LIKE %texto%
    List<Categoria> findByNombreContainingIgnoreCase(String nombre);
    List<Categoria> findAllByOrderByNombreAsc();
    // ¿Ya hay una categoría activa con ese nombre? (para no duplicarla)
    Categoria findFirstByNombreIgnoreCase(String nombre);
    // Busca una categoría ELIMINADA (estatus 0) con ese nombre, para reactivarla.
    // Es consulta nativa (SQL directo) porque las consultas normales solo ven estatus = 1
    @Query(value = "SELECT * FROM categorias WHERE LOWER(nombre) = LOWER(?1) AND estatus = 0 LIMIT 1", nativeQuery = true)
    Categoria buscarInactivaPorNombre(String nombre);
}
