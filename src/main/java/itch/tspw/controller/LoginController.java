package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;
import itch.tspw.util.Utileria;
import itch.tspw.model.Usuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IUsuarioService;

@Controller
public class LoginController {

    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private UsuarioSesion sesion;
    
    // Carpeta donde se guardan las fotos
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // Nuestra página de login (el POST a /login lo procesa Spring Security)
    @GetMapping("/login")
    public String login() {
        // Si ya inició sesión, no tiene caso mostrar el login
        return sesion.getUsername() != null ? "redirect:/" : "login";
    }

    // Formulario para crear una cuenta
    @GetMapping("/registro")
    public String registro(Model model) {
        if (sesion.getUsername() != null) return "redirect:/";
        model.addAttribute("usuario", new Usuario());
        return "registro";
    }

    /*
     * Crea la cuenta. Con número de control queda como ESTUDIANTE y con RFC como INVITADO.
     * El username para entrar es ese mismo número de control o RFC.
     */
    @PostMapping("/registro")
    public String guardarRegistro(Usuario usuario, @RequestParam(required = false) String identificador,
                                  @RequestParam(required = false) String password,
                                  @RequestParam(required = false) String confirmar,
                                  @RequestParam(required = false) MultipartFile archivoFoto,
                                  Model model, RedirectAttributes attr) {
        String foto = null;
        try {
            if (password == null || !password.equals(confirmar)) {
                throw new IllegalStateException("Las contraseñas no coinciden");
            }
            // La foto es opcional: si no manda una, se queda la imagen por defecto
            usuario.setFotografia("no-image.png");
            if (archivoFoto != null && !archivoFoto.isEmpty()) {
                if (archivoFoto.getContentType() == null || !archivoFoto.getContentType().startsWith("image/")) {
                    throw new IllegalStateException("La fotografía debe ser una imagen (JPG o PNG)");
                }
                foto = Utileria.guardarArchivo(archivoFoto, rutaImagenes);
                if (foto != null) usuario.setFotografia(foto);
            }
            Usuario u = usuarioService.registrar(usuario, identificador, password);
            attr.addFlashAttribute("msj", "Cuenta creada como " + u.getRol()
                    + ". Ya puedes iniciar sesión con " + u.getIdentificador() + " y tu contraseña.");
            return "redirect:/login";
        } catch (IllegalStateException e) {
            // Si la cuenta no se creó, se borra la foto que se alcanzó a guardar
            if (foto != null) Utileria.eliminarArchivo(foto, rutaImagenes);
            usuario.setFotografia("no-image.png");
            String msj = e.getMessage();
            if (archivoFoto != null && !archivoFoto.isEmpty()) msj += ". Vuelve a elegir tu foto.";
            model.addAttribute("error", msj);
            model.addAttribute("usuario", usuario);
            model.addAttribute("identificador", identificador);
            return "registro";
        }
    }

    // Página que sale cuando el rol del usuario no tiene permiso (en vez de la página blanca).
    // @RequestMapping (sin GET) porque también puede llegar desde un formulario POST
    @RequestMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }

}
