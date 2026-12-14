package itch.tspw.service;

import java.util.List;
import itch.tspw.model.Evento;
import itch.tspw.model.Notificacion;
import itch.tspw.model.Usuario;

public interface INotificacionService {
    List<Notificacion> buscarTodas();
    Notificacion buscarPorId(Integer id);
    // Filtra por usuario y/o por leído (si un filtro viene en null, no se aplica)
    List<Notificacion> buscar(Integer idUsuario, Boolean leido);
    long contarSinLeer();
    // Las que le faltan por leer a un usuario (campana del estudiante)
    long contarSinLeer(Integer idUsuario);
    // Crea la notificación de SISTEMA y, si hay correo configurado, también manda el EMAIL
    void notificar(Usuario usuario, String titulo, String mensaje);
    // Avisa a todos los inscritos y a los de la lista de espera de un evento
    void notificarInscritosDeEvento(Evento evento, String titulo, String mensaje);
    void marcarLeida(Integer id);
    void eliminar(Integer id);
    boolean existePorUsuario(Integer idUsuario);
}
