package itch.tspw.service;

import java.util.List;
import itch.tspw.model.CodigoQr;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;

public interface ICodigoQrService {
    List<CodigoQr> buscarTodos();
    List<CodigoQr> buscarPorEvento(Integer idEvento);
    CodigoQr buscarPorHash(String codigoHash);
    CodigoQr buscarPorInscripcion(Integer idInscripcion);
    // Genera (o regenera) el QR de una inscripción
    CodigoQr generarPara(Inscripcion inscripcion);
    // Deja vencido el QR (cuando la inscripción se cancela)
    void expirar(Inscripcion inscripcion);
    // Recalcula la expiración de los QR de un evento (si cambió su agenda)
    void actualizarExpiracion(Evento evento);
    void guardar(CodigoQr codigo);
}
