package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.CodigoQr;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.service.ICodigoQrService;
import itch.tspw.service.IEventoService;

@Controller
@RequestMapping("/codigoqr")
public class CodigoQrController {

    @Autowired
    private ICodigoQrService codigoQrService;
    @Autowired
    private IEventoService eventoService; // combo para filtrar por evento

    // Lista los códigos generados, todos o los de un evento
    @GetMapping("/listarcodigoqr")
    public String listar(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("codigos", idEvento == null
                ? codigoQrService.buscarTodos()
                : codigoQrService.buscarPorEvento(idEvento));
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        return "codigoqr/tablaCodigoQr";
    }

    // Verifica un código sin registrar asistencia: dice si es válido y de quién es
    @GetMapping("/verificar")
    public String verificar(@RequestParam(required = false) String codigo, Model model) {
        if (codigo != null && !codigo.isBlank()) {
            CodigoQr qr = codigoQrService.buscarPorHash(codigo.trim());
            if (qr == null) {
                model.addAttribute("error", "El código no existe");
            } else {
                model.addAttribute("qr", qr);
                boolean valido = !qr.isExpirado() && qr.getInscripcion().getEstado() == EstadoInscripcion.INSCRITO;
                model.addAttribute("valido", valido);
            }
        }
        model.addAttribute("codigo", codigo);
        return "codigoqr/verificarCodigoQr";
    }

    // Genera un QR nuevo para la inscripción (el anterior deja de servir)
    @GetMapping("/regenerar")
    public String regenerar(@RequestParam Integer id, RedirectAttributes attr) {
        CodigoQr qr = codigoQrService.buscarPorInscripcion(id);
        if (qr == null || qr.getInscripcion().getEstado() != EstadoInscripcion.INSCRITO) {
            attr.addFlashAttribute("error", "Solo se puede regenerar el QR de una inscripción con estado INSCRITO");
        } else {
            codigoQrService.generarPara(qr.getInscripcion());
            attr.addFlashAttribute("msj", "Se generó un código QR nuevo; el anterior ya no sirve");
        }
        return "redirect:/inscripcion/detalle/" + id;
    }
}
