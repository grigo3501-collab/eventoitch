package itch.tspw.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoEspacio;
import itch.tspw.model.TipoEspacio;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.IEventoService;
import itch.tspw.util.Utileria;

@Controller
@RequestMapping("/espacio")
public class EspacioController {

    @Autowired
    private IEspacioService espacioService;
    @Autowired
    private IEventoService eventoService; // para revisar si el espacio está en uso
    @Autowired
    private IAgendaService agendaService; // para revisar si el espacio está en la agenda

    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // Lista todos o filtra por nombre
    @GetMapping("/listarespacio")
    public String listar(@RequestParam(required = false) String nombre, Model model) {
        List<Espacio> lista = (nombre == null || nombre.isBlank())
                ? espacioService.buscarTodos()
                : espacioService.buscarPorNombre(nombre.trim());
        model.addAttribute("espacios", lista);
        model.addAttribute("nombre", nombre);
        return "espacio/tablaEspacio";
    }

    @GetMapping("/crearespacio")
    public String crear(Model model) {
        model.addAttribute("espacio", new Espacio());
        cargarCombos(model);
        return "espacio/formEspacio";
    }

    @GetMapping("/editarespacio/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("espacio", espacioService.buscarPorId(id));
        cargarCombos(model);
        return "espacio/formEspacio";
    }

    // Recibe el formulario y la foto (campo "archivoImagen")
    @PostMapping("/guardar")
    public String guardar(Espacio espacio,
                          @RequestParam("archivoImagen") MultipartFile archivo,
                          Model model, RedirectAttributes attr) {
        // No se permite otro espacio ACTIVO con el mismo nombre
        Espacio existente = espacioService.buscarPorNombreExacto(espacio.getNombre());
        if (existente != null && !existente.getIdEspacio().equals(espacio.getIdEspacio())) {
            model.addAttribute("error", "Ya existe un espacio con el nombre " + espacio.getNombre());
            model.addAttribute("espacio", espacio);
            cargarCombos(model);
            return "espacio/formEspacio";
        }
        if (!archivo.isEmpty()) {
            // Si ya tenía foto, se borra la anterior
            if (espacio.getIdEspacio() != null) {
                Espacio anterior = espacioService.buscarPorId(espacio.getIdEspacio());
                if (anterior != null) Utileria.eliminarArchivo(anterior.getFotoLugar(), rutaImagenes);
            }
            String nombreFoto = Utileria.guardarArchivo(archivo, rutaImagenes);
            if (nombreFoto != null) espacio.setFotoLugar(nombreFoto);
        }
        // Si existía eliminado (estatus 0), el servicio lo reactiva
        boolean reactivado = espacioService.guardar(espacio);
        attr.addFlashAttribute("msj", reactivado
                ? "El espacio ya existía y estaba eliminado: se reactivó con los datos nuevos"
                : "Espacio guardado correctamente");
        return "redirect:/espacio/listarespacio";
    }

    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("espacio", espacioService.buscarPorId(id));
        return "espacio/detalleEspacio";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        // No se puede eliminar si hay eventos o agenda activos en este espacio
        if (eventoService.existePorEspacio(id) || agendaService.existePorEspacio(id)) {
            attr.addFlashAttribute("error", "No se puede eliminar: el espacio tiene eventos o agenda asignados");
            return "redirect:/espacio/listarespacio";
        }
        try {
            // Borrado lógico: estatus = 0. La foto se conserva por si se reactiva después
            espacioService.eliminar(id);
            attr.addFlashAttribute("msj", "Espacio eliminado");
        } catch (DataIntegrityViolationException ex) {
            attr.addFlashAttribute("error", "No se puede eliminar: el espacio está en uso");
        }
        return "redirect:/espacio/listarespacio";
    }

    // Manda al formulario las opciones de los combos (valores de los enum)
    private void cargarCombos(Model model) {
        model.addAttribute("tipos", TipoEspacio.values());
        model.addAttribute("estados", EstadoEspacio.values());
    }
}
