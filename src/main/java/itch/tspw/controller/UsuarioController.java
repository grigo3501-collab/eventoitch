package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Autenticacion;
import itch.tspw.model.Usuario;
import itch.tspw.service.IUsuarioService;
import itch.tspw.util.Utileria;

// Módulo de Usuarios: solo el ADMINISTRADOR entra aquí (ver SeguridadConfig)
@Controller
@RequestMapping("/usuario")
public class UsuarioController {

    @Autowired
    private IUsuarioService usuarioService;

    // Carpeta donde se guardan las fotos (la misma de los espacios)
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // Lista; filtros opcionales por texto (nombre, no. de control o RFC) y por tipo
    @GetMapping("/listarusuario")
    public String listar(@RequestParam(required = false) String texto,
                         @RequestParam(required = false) String tipo, Model model) {
        model.addAttribute("usuarios", usuarioService.buscar(texto, tipo));
        model.addAttribute("tipos", usuarioService.buscarTipos());
        model.addAttribute("texto", texto);
        model.addAttribute("tipo", tipo);
        return "usuario/tablaUsuario";
    }

    @GetMapping("/crearusuario")
    public String crear(Model model) {
        model.addAttribute("usuario", new Usuario());
        model.addAttribute("tipos", usuarioService.buscarTipos());
        return "usuario/formUsuario";
    }

    @GetMapping("/editarusuario/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        Usuario u = usuarioService.buscarPorId(id);
        Autenticacion a = usuarioService.buscarAutenticacion(id);
        model.addAttribute("usuario", u);
        model.addAttribute("username", a != null ? a.getUsername() : "");
        model.addAttribute("idTipoUsuario", u.getTipoUsuario() != null ? u.getTipoUsuario().getIdTipoUsuario() : null);
        model.addAttribute("tipos", usuarioService.buscarTipos());
        return "usuario/formUsuario";
    }

    // Guarda (nuevo o editado). La contraseña se encripta; si al editar viene vacía, no se cambia
    @PostMapping("/guardar")
    public String guardar(Usuario usuario, @RequestParam(required = false) Integer idTipoUsuario,
                          @RequestParam(required = false) String username,
                          @RequestParam(required = false) String password,
                          @RequestParam(required = false) MultipartFile archivoFoto,
                          Model model, RedirectAttributes attr) {
        try {
            if (archivoFoto != null && !archivoFoto.isEmpty()) {
                String nombre = Utileria.guardarArchivo(archivoFoto, rutaImagenes);
                if (nombre != null) usuario.setFotografia(nombre);
            } else {
                usuario.setFotografia(null); // se conserva la que tenía
            }
            usuarioService.guardar(usuario, idTipoUsuario, username, password);
            attr.addFlashAttribute("msj", "Usuario guardado correctamente");
            return "redirect:/usuario/listarusuario";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("usuario", usuario);
            model.addAttribute("username", username);
            model.addAttribute("idTipoUsuario", idTipoUsuario);
            model.addAttribute("tipos", usuarioService.buscarTipos());
            return "usuario/formUsuario";
        }
    }

    // Cambia el rol (tipo de usuario) desde la tabla
    @PostMapping("/cambiarrol")
    public String cambiarRol(@RequestParam Integer idUsuario, @RequestParam Integer idTipoUsuario, RedirectAttributes attr) {
        try {
            usuarioService.cambiarRol(idUsuario, idTipoUsuario);
            attr.addFlashAttribute("msj", "Rol actualizado. El cambio aplica la próxima vez que el usuario inicie sesión");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuario/listarusuario";
    }

    // Candado: ACTIVO <-> INACTIVO (inactivo = no puede iniciar sesión)
    @GetMapping("/estado")
    public String cambiarEstado(@RequestParam Integer id, RedirectAttributes attr) {
        try {
            usuarioService.cambiarEstado(id);
            attr.addFlashAttribute("msj", "Estado del usuario actualizado");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuario/listarusuario";
    }

    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("usuario", usuarioService.buscarPorId(id));
        model.addAttribute("autenticacion", usuarioService.buscarAutenticacion(id));
        return "usuario/detalleUsuario";
    }
}
