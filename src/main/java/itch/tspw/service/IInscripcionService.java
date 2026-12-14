package itch.tspw.service;

import java.util.List;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;

public interface IInscripcionService {
    List<Inscripcion> buscarTodas();
    Inscripcion buscarPorId(Integer id);
    List<Inscripcion> buscarPorEvento(Integer idEvento);
    List<Inscripcion> buscarPorEventoYEstado(Integer idEvento, EstadoInscripcion estado);
    List<Inscripcion> buscarPorEstado(EstadoInscripcion estado);
    List<Inscripcion> buscarPorNombreUsuario(String nombre);
    // Las inscripciones de un usuario ("Mis eventos")
    List<Inscripcion> buscarPorUsuario(Integer idUsuario);
    long contarInscritos(Integer idEvento);        // cuántos INSCRITO tiene el evento
    long contarEnEspera(Integer idEvento);         // cuántos EN_LISTA_ESPERA tiene el evento
    /*
     * Inscribe al usuario: si hay cupo queda INSCRITO (y se le genera su QR);
     * si no, queda EN_LISTA_ESPERA. Lanza IllegalStateException con el motivo si no se puede:
     * evento cancelado o terminado, ya inscrito, o choque de horario con otro evento al que ya está inscrito.
     */
    Inscripcion inscribir(Integer idEvento, Integer idUsuario);
    // El INVITADO solicita; el organizador acepta (queda INSCRITO o EN_LISTA_ESPERA) o rechaza
    Inscripcion solicitar(Integer idEvento, Integer idUsuario);
    Inscripcion aceptarSolicitud(Integer idInscripcion);
    Inscripcion rechazarSolicitud(Integer idInscripcion);
    List<Inscripcion> buscarSolicitudes(Integer idEvento);   // idEvento null = de todos los eventos
    /*
     * Cancela la inscripción. Si estaba INSCRITO, el primero de la lista de espera
     * sube a INSCRITO. Regresa la inscripción que subió (o null si nadie subió).
     */
    Inscripcion cancelar(Integer idInscripcion);
    boolean existePorEvento(Integer idEvento);
    boolean existePorUsuario(Integer idUsuario);
}
