package itch.tspw.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.model.Espacio;
import itch.tspw.repository.EspacioRepository;

@Service
public class EspacioServiceJpa implements IEspacioService {

    @Autowired
    private EspacioRepository espacioRepo;

    // Solo trae los de estatus = 1 (ver @SQLRestriction en Espacio)
    public List<Espacio> buscarTodos() { return espacioRepo.findAllByOrderByNombreAsc(); }

    public List<Espacio> buscarActivos() { return espacioRepo.findAllByOrderByNombreAsc(); }

    public Espacio buscarPorId(Integer id) { return espacioRepo.findById(id).orElse(null); }

    public List<Espacio> buscarPorNombre(String nombre) {
        return espacioRepo.findByNombreContainingIgnoreCase(nombre);
    }

    public boolean guardar(Espacio espacio) {
        boolean reactivado = false;
        if (espacio.getIdEspacio() == null) {
            Espacio inactivo = espacioRepo.buscarInactivoPorNombre(espacio.getNombre().trim());
            if (inactivo != null) {
                espacio.setIdEspacio(inactivo.getIdEspacio()); // usa el mismo registro
                // Si no se subió foto nueva, conserva la que tenía
                if (espacio.getFotoLugar() == null || espacio.getFotoLugar().isBlank()) {
                    espacio.setFotoLugar(inactivo.getFotoLugar());
                }
                reactivado = true;
            }
        }
        espacio.setEstatus(1);
        // Valor por defecto si no se subió foto
        if (espacio.getFotoLugar() == null || espacio.getFotoLugar().isBlank()) {
            espacio.setFotoLugar("no-image.png");
        }
        espacioRepo.save(espacio);
        return reactivado;
    }

    public Espacio buscarPorNombreExacto(String nombre) { return espacioRepo.findFirstByNombreIgnoreCase(nombre.trim()); }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { espacioRepo.deleteById(id); }
}
