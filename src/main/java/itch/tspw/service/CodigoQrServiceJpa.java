package itch.tspw.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import itch.tspw.model.Agenda;
import itch.tspw.model.CodigoQr;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.repository.CodigoQrRepository;

@Service
public class CodigoQrServiceJpa implements ICodigoQrService {

    @Autowired
    private CodigoQrRepository codigoRepo;
    @Autowired
    private IAgendaService agendaService; // para saber el último día del evento

    public List<CodigoQr> buscarTodos() { return codigoRepo.findAllByOrderByFechaGeneracionDesc(); }

    public List<CodigoQr> buscarPorEvento(Integer idEvento) {
        return codigoRepo.findByInscripcion_Evento_IdEventoOrderByFechaGeneracionDesc(idEvento);
    }

    public CodigoQr buscarPorHash(String codigoHash) { return codigoRepo.findByCodigoHash(codigoHash); }

    public CodigoQr buscarPorInscripcion(Integer idInscripcion) {
        return codigoRepo.findByInscripcion_IdInscripcion(idInscripcion);
    }

    public CodigoQr generarPara(Inscripcion inscripcion) {
        // Si la inscripción ya tenía QR se reutiliza el registro; si no, se crea uno nuevo
        CodigoQr qr = buscarPorInscripcion(inscripcion.getIdInscripcion());
        if (qr == null) {
            qr = new CodigoQr();
            qr.setInscripcion(inscripcion);
        }
        // 1) Cifrado: SHA-256 de datos de la inscripción + un número aleatorio (UUID),
        //    así nadie puede adivinar el código de otra persona
        String datos = inscripcion.getIdInscripcion() + "|" + inscripcion.getUsuario().getIdUsuario()
                + "|" + inscripcion.getEvento().getIdEvento() + "|" + UUID.randomUUID();
        String hash = sha256(datos);

        qr.setCodigoHash(hash);
        // 2) Imagen del QR con el hash adentro, convertida a Base64 para mostrarla en la página
        qr.setQrImagenBase64Url(generarImagenBase64(hash));
        qr.setFechaGeneracion(LocalDateTime.now());
        qr.setFechaExpiracion(calcularExpiracion(inscripcion.getEvento()));
        qr.setFueUsado(false);
        return codigoRepo.save(qr);
    }

    public void expirar(Inscripcion inscripcion) {
        CodigoQr qr = buscarPorInscripcion(inscripcion.getIdInscripcion());
        if (qr != null) {
            qr.setFechaExpiracion(LocalDateTime.now());
            codigoRepo.save(qr);
        }
    }

    public void actualizarExpiracion(Evento evento) {
        LocalDateTime nueva = calcularExpiracion(evento);
        for (CodigoQr qr : buscarPorEvento(evento.getIdEvento())) {
            // Solo los QR de inscripciones vigentes (los cancelados se quedan vencidos)
            if (qr.getInscripcion().getEstado() == EstadoInscripcion.INSCRITO) {
                qr.setFechaExpiracion(nueva);
                codigoRepo.save(qr);
            }
        }
    }

    public void guardar(CodigoQr codigo) { codigoRepo.save(codigo); }

    // El QR vence al terminar el último día del evento según su agenda.
    // Si el evento todavía no tiene agenda, se le dan 30 días.
    private LocalDateTime calcularExpiracion(Evento evento) {
        LocalDate ultimoDia = null;
        for (Agenda a : agendaService.buscarPorEvento(evento.getIdEvento())) {
            if (ultimoDia == null || a.getFechaFin().isAfter(ultimoDia)) ultimoDia = a.getFechaFin();
        }
        return ultimoDia != null ? ultimoDia.atTime(LocalTime.of(23, 59, 59)) : LocalDateTime.now().plusDays(30);
    }

    // Cifra el texto con SHA-256 y lo regresa en hexadecimal (64 caracteres)
    private String sha256(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cifrar el código", e);
        }
    }

    // Dibuja el QR (300x300) con la librería ZXing y lo regresa como "data:image/png;base64,..."
    private String generarImagenBase64(String contenido) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(salida.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar la imagen del QR", e);
        }
    }
}
