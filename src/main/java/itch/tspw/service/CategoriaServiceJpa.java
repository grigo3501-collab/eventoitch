package itch.tspw.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.model.Categoria;
import itch.tspw.repository.CategoriaRepository;

@Service  // Implementación: define CÓMO lo hace, usando el repositorio
public class CategoriaServiceJpa implements ICategoriaService {

    @Autowired
    private CategoriaRepository categoriaRepo;

    // Solo trae las de estatus = 1 (ver @SQLRestriction en Categoria)
    public List<Categoria> buscarTodas() { return categoriaRepo.findAllByOrderByNombreAsc(); }

    public List<Categoria> buscarActivas() { return categoriaRepo.findAllByOrderByNombreAsc(); }

    // Devuelve null si no existe
    public Categoria buscarPorId(Integer id) { return categoriaRepo.findById(id).orElse(null); }

    public List<Categoria> buscarPorNombre(String nombre) {
        return categoriaRepo.findByNombreContainingIgnoreCase(nombre);
    }

    // save inserta si no hay id, o actualiza si ya lo tiene
    public boolean guardar(Categoria categoria) {
        boolean reactivada = false;
        if (categoria.getIdCategoria() == null) {
            Categoria inactiva = categoriaRepo.buscarInactivaPorNombre(categoria.getNombre().trim());
            if (inactiva != null) {
                categoria.setIdCategoria(inactiva.getIdCategoria()); // usa el mismo registro
                reactivada = true;
            }
        }
        categoria.setEstatus(1);
        categoriaRepo.save(categoria);
        return reactivada;
    }

    public Categoria buscarPorNombreExacto(String nombre) { return categoriaRepo.findFirstByNombreIgnoreCase(nombre.trim()); }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { categoriaRepo.deleteById(id); }
}
