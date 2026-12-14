package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Notificacion;
import itch.tspw.model.Usuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.ICodigoQrService;
import itch.tspw.service.IConstanciaService;
import itch.tspw.service.IInscripcionService;
import itch.tspw.service.INotificacionService;
import itch.tspw.service.IUsuarioService;
import itch.tspw.util.Utileria;
import itch.tspw.dto.TarjetaEvento;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * "Mi cuenta": lo que ve cada participante (estudiante, invitado o docente) de SÍ MISMO.
 *  - /mi/eventos         : eventos a los que está inscrito
 *  - /mi/qr/{id}         : su código QR de una inscripción
 *  - /mi/asistencia      : sus asistencias
 *  - /mi/constancias     : sus constancias (ver y descargar)
 *  - /mi/notificaciones  : sus notificaciones (solo ESTUDIANTE)
 *  - /mi/inscribir       : el ESTUDIANTE se inscribe solo a un evento
 *  - /perfil             : sus datos y cambiar contraseña
 * Siempre se usa el usuario de la sesión, así nadie puede ver lo de otro.
 */
@Controller
public class MiController {

    @Autowired
    private UsuarioSesion sesion;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private ICodigoQrService codigoQrService;
    @Autowired
    private IAsistenciaService asistenciaService;
    @Autowired
    private IConstanciaService constanciaService;
    @Autowired
    private INotificacionService notificacionService;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private InicioController inicioController;   // reutiliza la lista de eventos presentes y futuros

    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    @GetMapping("/mi/eventos")
    public String misEventos(Model model) {
        Usuario yo = sesion.getUsuario();
        model.addAttribute("inscripciones", inscripcionService.buscarPorUsuario(yo.getIdUsuario()));
        return "mi/misEventos";
    }

    // Su código QR (solo si la inscripción es suya)
    @GetMapping("/mi/qr/{idInscripcion}")
    public String miQr(@PathVariable Integer idInscripcion, Model model) {
        Inscripcion ins = inscripcionPropia(idInscripcion);
        model.addAttribute("inscripcion", ins);
        model.addAttribute("qr", codigoQrService.buscarPorInscripcion(idInscripcion));
        model.addAttribute("asistencias", asistenciaService.buscarPorInscripcion(idInscripcion));
        return "mi/miQr";
    }

    @GetMapping("/mi/asistencia")
    public String miAsistencia(Model model) {
        Usuario yo = sesion.getUsuario();
        model.addAttribute("asistencias", asistenciaService.buscarPorUsuario(yo.getIdUsuario()));
        return "mi/miAsistencia";
    }

    @GetMapping("/mi/constancias")
    public String misConstancias(Model model) {
        Usuario yo = sesion.getUsuario();
        model.addAttribute("constancias", constanciaService.buscarPorUsuario(yo.getIdUsuario()));
        return "mi/misConstancias";
    }

    @GetMapping("/mi/notificaciones")
    public String misNotificaciones(Model model) {
        Usuario yo = sesion.getUsuario();
        model.addAttribute("notificaciones", notificacionService.buscar(yo.getIdUsuario(), null));
        return "mi/misNotificaciones";
    }

    @GetMapping("/mi/notificaciones/leer")
    public String leer(@RequestParam Integer id) {
        Notificacion n = notificacionService.buscarPorId(id);
        if (n != null && n.getUsuario() != null && n.getUsuario().getIdUsuario().equals(sesion.getUsuario().getIdUsuario())) {
            notificacionService.marcarLeida(id);
        }
        return "redirect:/mi/notificaciones";
    }

    // Formulario de inscripción del ESTUDIANTE: su nombre ya viene fijo, solo elige el evento
    @GetMapping("/mi/inscribir")
    public String formInscribir(@RequestParam(required = false) Integer idEvento, Model model) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        // Solo eventos presentes y futuros en los que todavía no está inscrito
        Map<Integer, String> eventos = new LinkedHashMap<>();
        for (TarjetaEvento t : inicioController.eventosPresentesYFuturos()) {
            if (t.getMiEstado() != null) continue;
            String lugar = t.getEvento().getEspacio() != null ? t.getEvento().getEspacio().getNombre() : "sin espacio";
            String libres = t.getLugaresLibres() != null ? t.getLugaresLibres() + " lugares libres" : "sin límite de cupo";
            eventos.put(t.getEvento().getIdEvento(), t.getEvento().getTitulo() + " - " + t.getPrimerDia().format(f)
                    + " - " + lugar + " (" + libres + ")");
        }
        model.addAttribute("yo", sesion.getUsuario());
        model.addAttribute("eventos", eventos);
        model.addAttribute("idEvento", idEvento);
        return "mi/formInscripcion";
    }

    // El ESTUDIANTE se inscribe (el usuario es siempre el de la sesión, no se puede cambiar)
    @PostMapping("/mi/inscribir")
    public String inscribir(@RequestParam(required = false) Integer idEvento, RedirectAttributes attr) {
        if (idEvento == null) {
            attr.addFlashAttribute("error", "Selecciona el evento");
            return "redirect:/mi/inscribir";
        }
        try {
            Inscripcion ins = inscripcionService.inscribir(idEvento, sesion.getUsuario().getIdUsuario());
            if (ins.getEstado() == EstadoInscripcion.INSCRITO) {
                attr.addFlashAttribute("msj", "Quedaste INSCRITO a \"" + ins.getEvento().getTitulo() + "\". Ya tienes tu código QR.");
            } else {
                attr.addFlashAttribute("aviso", "El cupo de \"" + ins.getEvento().getTitulo() + "\" está lleno: quedaste en LISTA DE ESPERA.");
            }
            return "redirect:/mi/eventos";
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
            return "redirect:/mi/inscribir?idEvento=" + idEvento;
        }
    }

    // El INVITADO solicita inscribirse; el organizador la acepta o la rechaza en "Solicitudes"
    @PostMapping("/mi/solicitar")
    public String solicitar(@RequestParam(required = false) Integer idEvento, RedirectAttributes attr) {
        try {
            Inscripcion ins = inscripcionService.solicitar(idEvento, sesion.getUsuario().getIdUsuario());
            attr.addFlashAttribute("msj", "Enviaste tu solicitud para \"" + ins.getEvento().getTitulo()
                    + "\". Cuando el organizador la acepte tendrás tu código QR.");
            return "redirect:/mi/eventos";
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }

    // El ESTUDIANTE cancela su propia inscripción
    @PostMapping("/mi/cancelar")
    public String cancelar(@RequestParam Integer id, RedirectAttributes attr) {
        inscripcionPropia(id);
        try {
            inscripcionService.cancelar(id);
            attr.addFlashAttribute("msj", "Cancelaste tu inscripción");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mi/eventos";
    }

    // ---------- Perfil ----------
    @GetMapping("/perfil")
    public String perfil(Model model) {
        Usuario yo = sesion.getUsuario();
        model.addAttribute("yo", yo);
        model.addAttribute("autenticacion", usuarioService.buscarAutenticacion(yo.getIdUsuario()));
        return "mi/perfil";
    }

    @PostMapping("/perfil/datos")
    public String guardarPerfil(@RequestParam(required = false) String email, @RequestParam(required = false) String telefono,
                                @RequestParam(required = false) String carrera,
                                @RequestParam(required = false) MultipartFile archivoFoto, RedirectAttributes attr) {
        Usuario yo = sesion.getUsuario();
        String fotoAnterior = yo.getFotografia();
        String foto = null;
        if (archivoFoto != null && !archivoFoto.isEmpty()) {
            if (archivoFoto.getContentType() == null || !archivoFoto.getContentType().startsWith("image/")) {
                attr.addFlashAttribute("error", "La fotografía debe ser una imagen (JPG o PNG)");
                return "redirect:/perfil";
            }
            foto = Utileria.guardarArchivo(archivoFoto, rutaImagenes);
        }
        usuarioService.actualizarPerfil(yo.getIdUsuario(), email, telefono, carrera, foto);
        // Si cambió la foto, se borra la anterior (la imagen por defecto no se borra)
        if (foto != null) Utileria.eliminarArchivo(fotoAnterior, rutaImagenes);
        attr.addFlashAttribute("msj", "Tus datos se guardaron");
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam String actual, @RequestParam String nueva, @RequestParam String confirmar,
                                  RedirectAttributes attr) {
        try {
            if (!nueva.equals(confirmar)) throw new IllegalStateException("La contraseña nueva y su confirmación no coinciden");
            usuarioService.cambiarPassword(sesion.getUsuario().getIdUsuario(), actual, nueva);
            attr.addFlashAttribute("msj", "Contraseña actualizada");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    // Regresa la inscripción solo si es del usuario de la sesión; si no, "Acceso restringido"
    private Inscripcion inscripcionPropia(Integer idInscripcion) {
        Inscripcion ins = inscripcionService.buscarPorId(idInscripcion);
        if (ins == null || !ins.getUsuario().getIdUsuario().equals(sesion.getUsuario().getIdUsuario())) {
            throw new AccessDeniedException("No es tu inscripción");
        }
        return ins;
    }
}
