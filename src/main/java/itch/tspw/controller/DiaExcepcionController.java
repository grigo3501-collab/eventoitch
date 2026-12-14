package itch.tspw.controller;

import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.service.ICalendarioService;

// Solo ADMINISTRADOR: habilita sábados o domingos para que se puedan agendar eventos
@Controller
@RequestMapping("/diaexcepcion")
public class DiaExcepcionController {

    @Autowired
    private ICalendarioService calendarioService;

    @GetMapping("/listardiaexcepcion")
    public String listar(Model model) {
        model.addAttribute("dias", calendarioService.buscarExcepciones());
        return "diaexcepcion/tablaDiaExcepcion";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha,
                          @RequestParam(required = false) String motivo, RedirectAttributes attr) {
        try {
            calendarioService.habilitar(fecha, motivo);
            attr.addFlashAttribute("msj", "Día habilitado: ya se pueden agendar eventos ese día");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/diaexcepcion/listardiaexcepcion";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        calendarioService.eliminarExcepcion(id); // borrado lógico: estatus = 0
        attr.addFlashAttribute("msj", "El día ya no está habilitado");
        return "redirect:/diaexcepcion/listardiaexcepcion";
    }
}
