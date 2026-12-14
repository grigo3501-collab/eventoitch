package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.dto.ResultadoConstancias;
import itch.tspw.model.Constancia;
import itch.tspw.model.Evento;
import itch.tspw.model.PlantillaConstancia;
import itch.tspw.model.TipoUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.security.UsuarioSesion;
import org.springframework.security.access.AccessDeniedException;
import itch.tspw.service.IConstanciaService;
import itch.tspw.service.IEventoService;

@Controller
@RequestMapping("/constancia")
public class ConstanciaController {

    @Autowired
    private IConstanciaService constanciaService;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private UsuarioSesion sesion;

    // Lista de constancias; se puede filtrar por evento o por nombre del participante
    @GetMapping("/listarconstancia")
    public String listar(@RequestParam(required = false) Integer idEvento,
                         @RequestParam(required = false) String nombre, Model model) {
        model.addAttribute("constancias", constanciaService.buscar(idEvento, nombre));
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("nombre", nombre);
        return "constancia/tablaConstancia";
    }

    // Pantalla para generar: muestra los inscritos del evento y quién alcanza la asistencia mínima
    @GetMapping("/generar")
    public String formGenerar(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("plantillas", PlantillaConstancia.values());
        model.addAttribute("minimo", constanciaService.getAsistenciaMinima(idEvento));
        if (idEvento != null) {
            Evento evento = eventoService.buscarPorId(idEvento);
            model.addAttribute("evento", evento);
            if (evento != null) model.addAttribute("filas", constanciaService.elegibilidad(idEvento));
        }
        model.addAttribute("idEvento", idEvento);
        return "constancia/formConstancia";
    }

    // Genera todas las constancias del evento, o solo la de un participante si llega idInscripcion
    @PostMapping("/generar")
    public String generar(@RequestParam(required = false) Integer idEvento,
                          @RequestParam(required = false) Integer idInscripcion,
                          @RequestParam(required = false) PlantillaConstancia plantilla,
                          RedirectAttributes attr) {
        try {
            ResultadoConstancias r = constanciaService.generar(idEvento, idInscripcion, plantilla);
            if (r.getNuevas() + r.getReactivadas() > 0) {
                attr.addFlashAttribute("msj", r.getMensaje());
            } else {
                attr.addFlashAttribute("aviso", "No se generó ninguna constancia nueva. " + r.getMensaje());
            }
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return idEvento == null ? "redirect:/constancia/generar" : "redirect:/constancia/generar?idEvento=" + idEvento;
    }

    // Muestra el PDF en el navegador (se crea al momento con OpenPDF)
    @GetMapping("/pdf/{folio}")
    public ResponseEntity<byte[]> pdf(@PathVariable String folio,
                                      @RequestParam(defaultValue = "false") boolean descargar) {
        Constancia c = constanciaService.buscarPorFolio(folio);
        if (c == null) return ResponseEntity.notFound().build();
        // Cada quien solo puede ver SU constancia (el organizador y el administrador ven todas)
        Usuario yo = sesion.getUsuario();
        boolean gestiona = sesion.tieneRol(TipoUsuario.ADMINISTRADOR, TipoUsuario.ORGANIZADOR);
        if (!gestiona && (yo == null || !yo.getIdUsuario().equals(c.getUsuario().getIdUsuario()))) {
            throw new AccessDeniedException("No es tu constancia");
        }
        byte[] pdf = constanciaService.generarPdf(c);
        ContentDisposition cd = (descargar ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename("constancia-" + c.getFolioUnico() + ".pdf").build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .body(pdf);
    }

    // Verificar que un folio sea auténtico
    @GetMapping("/verificar")
    public String verificar(@RequestParam(required = false) String folio, Model model) {
        model.addAttribute("buscado", false);
        if (folio != null && !folio.isBlank()) {
            Constancia c = constanciaService.buscarPorFolio(folio);
            model.addAttribute("constancia", c);
            model.addAttribute("buscado", true);
        }
        model.addAttribute("folio", folio);
        return "constancia/verificarConstancia";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        constanciaService.eliminar(id);
        attr.addFlashAttribute("msj", "Constancia eliminada correctamente");
        return "redirect:/constancia/listarconstancia";
    }
}
