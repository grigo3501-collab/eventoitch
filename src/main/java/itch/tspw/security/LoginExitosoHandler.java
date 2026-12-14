package itch.tspw.security;

import java.io.IOException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import itch.tspw.service.IUsuarioService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Se ejecuta cuando alguien inicia sesión bien: guarda su último acceso y lo manda al inicio
@Component
public class LoginExitosoHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private IUsuarioService usuarioService;

    public LoginExitosoHandler() {
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        usuarioService.registrarAcceso(authentication.getName());
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
