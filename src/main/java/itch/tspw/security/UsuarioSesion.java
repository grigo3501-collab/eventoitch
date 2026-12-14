package itch.tspw.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import itch.tspw.model.Usuario;
import itch.tspw.service.IUsuarioService;

// Para saber, desde cualquier controlador, quién inició sesión y qué rol tiene
@Component
public class UsuarioSesion {

    @Autowired
    private IUsuarioService usuarioService;

    // username de la sesión (o null si nadie ha iniciado sesión)
    public String getUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return null;
        return auth.getName();
    }

    // El usuario que inició sesión (o null)
    public Usuario getUsuario() {
        String username = getUsername();
        return username == null ? null : usuarioService.buscarPorUsername(username);
    }

    // true si el usuario de la sesión tiene alguno de esos roles
    public boolean tieneRol(String... roles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) return false;
        for (String rol : roles) {
            if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(rol))) return true;
        }
        return false;
    }
}
