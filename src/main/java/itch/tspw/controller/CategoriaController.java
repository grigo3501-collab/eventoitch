package itch.tspw.controller;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Categoria;
import itch.tspw.service.ICategoriaService;
import itch.tspw.service.IEventoService;

@Controller
@RequestMapping("/categoria") // Todas las URLs empiezan con /categoria
public class CategoriaController {

    @Autowired
    private ICategoriaService categoriaService;
    @Autowired
    private IEventoService eventoService; // para revisar si la categoría está en uso

    // Lista todas, o filtra si llegan "tipo" (id/nombre) y "texto"
    @GetMapping("/listarcategoria")
    public String listar(@RequestParam(required = false) String tipo,
                         @RequestParam(required = false) String texto, Model model) {
        List<Categoria> lista;
        if (texto == null || texto.isBlank()) {
            lista = categoriaService.buscarTodas();
        } else if ("id".equals(tipo)) {
            lista = new ArrayList<>();
            try {
                Categoria c = categoriaService.buscarPorId(Integer.parseInt(texto.trim()));
                if (c != null) lista.add(c);
            } catch (NumberFormatException e) {
                model.addAttribute("error", "El id debe ser un número");
            }
        } else {
            lista = categoriaService.buscarPorNombre(texto.trim());
        }
        model.addAttribute("categorias", lista);
        model.addAttribute("tipo", tipo);
        model.addAttribute("texto", texto);
        return "categoria/tablaCategoria";
    }

    // Formulario vacío para crear
    @GetMapping("/crearcategoria")
    public String crear(Model model) {
        model.addAttribute("categoria", new Categoria());
        return "categoria/formCategoria";
    }

    // Mismo formulario, con los datos cargados para editar
    @GetMapping("/editarcategoria/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("categoria", categoriaService.buscarPorId(id));
        return "categoria/formCategoria";
    }

    // Recibe el formulario y guarda
    @PostMapping("/guardar")
    public String guardar(Categoria categoria, Model model, RedirectAttributes attr) {
        // No se permite otra categoría ACTIVA con el mismo nombre
        Categoria existente = categoriaService.buscarPorNombreExacto(categoria.getNombre());
        if (existente != null && !existente.getIdCategoria().equals(categoria.getIdCategoria())) {
            model.addAttribute("error", "Ya existe una categoría con el nombre " + categoria.getNombre());
            model.addAttribute("categoria", categoria);
            return "categoria/formCategoria";
        }
        // Si existía eliminada (estatus 0), el servicio la reactiva
        boolean reactivada = categoriaService.guardar(categoria);
        attr.addFlashAttribute("msj", reactivada
                ? "La categoría ya existía y estaba eliminada: se reactivó con los datos nuevos"
                : "Categoría guardada correctamente");
        return "redirect:/categoria/listarcategoria";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        // No se puede eliminar si algún evento activo la usa
        if (eventoService.existePorCategoria(id)) {
            attr.addFlashAttribute("error", "No se puede eliminar: la categoría tiene eventos asignados");
            return "redirect:/categoria/listarcategoria";
        }
        try {
            categoriaService.eliminar(id); // borrado lógico: estatus = 0
            attr.addFlashAttribute("msj", "Categoría eliminada");
        } catch (DataIntegrityViolationException e) {
            // Por si acaso MySQL rechaza el borrado por otra relación
            attr.addFlashAttribute("error", "No se puede eliminar: la categoría está en uso");
        }
        return "redirect:/categoria/listarcategoria";
    }
}
