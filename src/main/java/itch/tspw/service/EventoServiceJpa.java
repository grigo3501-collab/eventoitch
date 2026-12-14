package itch.tspw.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.model.Evento;
import itch.tspw.repository.EventoRepository;

@Service
public class EventoServiceJpa implements IEventoService {

    @Autowired
    private EventoRepository eventoRepo;

    public List<Evento> buscarTodos() { return eventoRepo.findAll(); }

    public Evento buscarPorId(Integer id) { return eventoRepo.findById(id).orElse(null); }

    public List<Evento> buscarPorTitulo(String titulo) {
        return eventoRepo.findByTituloContainingIgnoreCase(titulo);
    }

    public List<Evento> buscarPorLugar(String lugar) {
        return eventoRepo.findByEspacio_NombreContainingIgnoreCase(lugar);
    }

    public boolean guardar(Evento evento) {
        boolean reactivado = false;
        if (evento.getIdEvento() == null) {
            Evento inactivo = eventoRepo.buscarInactivoPorTitulo(evento.getTitulo().trim());
            if (inactivo != null) {
                evento.setIdEvento(inactivo.getIdEvento()); // usa el mismo registro
                reactivado = true;
            }
        }
        evento.setEstatus(1);
        eventoRepo.save(evento);
        return reactivado;
    }

    public Evento buscarPorTituloExacto(String titulo) { return eventoRepo.findFirstByTituloIgnoreCase(titulo.trim()); }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { eventoRepo.deleteById(id); }

    public boolean existePorCategoria(Integer idCategoria) {
        return eventoRepo.existsByCategoria_IdCategoria(idCategoria);
    }

    public boolean existePorEspacio(Integer idEspacio) {
        return eventoRepo.existsByEspacio_IdEspacio(idEspacio);
    }
}
