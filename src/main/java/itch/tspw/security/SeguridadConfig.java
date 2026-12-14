package itch.tspw.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import itch.tspw.model.Autenticacion;
import itch.tspw.repository.AutenticacionRepository;

/*
 * Configuración de Spring Security:
 *  - Quién puede entrar a cada dirección según su rol (tipo de usuario).
 *  - Nuestra página de login (/login) y la de "Acceso restringido" (/acceso-denegado).
 *  - Cómo se encriptan las contraseñas (BCrypt).
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    // Roles (son los nombres de los tipos de usuario)
    private static final String ADMIN = "ADMINISTRADOR";
    private static final String ORG = "ORGANIZADOR";
    private static final String DOCENTE = "DOCENTE";
    private static final String ESTUDIANTE = "ESTUDIANTE";
    private static final String INVITADO = "INVITADO";

    // Encriptador de contraseñas: se guardan como {bcrypt}$2a$10$...
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /*
     * Cómo Spring Security busca al usuario cuando inicia sesión:
     * en la tabla autenticaciones por username. Si el usuario está INACTIVO (estado 0) no puede entrar.
     */
    @Bean
    UserDetailsService userDetailsService(AutenticacionRepository autenticacionRepo) {
        return username -> {
            Autenticacion a = autenticacionRepo.findByUsernameIgnoreCase(username == null ? "" : username.trim());
            if (a == null) throw new UsernameNotFoundException("No existe el usuario " + username);
            boolean activo = a.getUsuario() != null && Integer.valueOf(1).equals(a.getUsuario().getEstado());
            return User.withUsername(a.getUsername())
                    .password(a.getPasswordHash())
                    .authorities(List.of(new SimpleGrantedAuthority(a.getRol())))
                    .disabled(!activo)
                    .build();
        };
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, LoginExitosoHandler loginExitoso) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                // ---- Público: sin iniciar sesión ----
                // Inicio con los eventos presentes y futuros, login, registro y páginas de error
                .requestMatchers("/", "/login", "/registro", "/acceso-denegado", "/error", "/favicon.ico").permitAll()
                .requestMatchers("/imagenes/**", "/css/**", "/js/**").permitAll()
                // Detalle de un evento y verificación de folios de constancias
                .requestMatchers("/evento/detalle/**", "/constancia/verificar").permitAll()

                // ---- Solo ADMINISTRADOR ----
                // ---- Lista de usuarios (estudiantes, docentes...): todos menos ESTUDIANTE e INVITADO; solo el admin la modifica ----
                .requestMatchers("/usuario/listarusuario", "/usuario/detalle/**").hasAnyAuthority(ADMIN, ORG, DOCENTE)
                .requestMatchers("/usuario/**", "/categoria/**", "/espacio/**", "/diaexcepcion/**").hasAuthority(ADMIN)
                // Solo el administrador edita o elimina asistencias
                .requestMatchers("/asistencia/editar/**", "/asistencia/actualizar", "/asistencia/eliminar").hasAuthority(ADMIN)

                // ---- DOCENTE: buscar y ver la asistencia de los alumnos ----
                .requestMatchers("/asistencia/listarasistencia", "/asistencia/porevento").hasAnyAuthority(ADMIN, ORG, DOCENTE)

                // ---- ORGANIZADOR (y ADMINISTRADOR) ----
                .requestMatchers("/evento/**", "/agenda/**", "/inscripcion/**", "/codigoqr/**", "/asistencia/**",
                        "/clima/**", "/notificacion/**", "/reporte/**",
                        "/constancia/generar", "/constancia/listarconstancia", "/constancia/eliminar").hasAnyAuthority(ADMIN, ORG)

                // ---- ESTUDIANTE: se inscribe solo y ve sus notificaciones ----
                .requestMatchers("/mi/inscribir", "/mi/cancelar", "/mi/notificaciones/**").hasAuthority(ESTUDIANTE)
                // ---- INVITADO: solicita inscribirse y el organizador la acepta ----
                .requestMatchers("/mi/solicitar").hasAuthority(INVITADO)

                // ---- Cualquier usuario con sesión: "Mis eventos", su QR, su asistencia, su constancia, su perfil ----
                .requestMatchers("/mi/**", "/constancia/pdf/**", "/perfil/**").authenticated()

                // Todo lo demás requiere iniciar sesión
                .anyRequest().authenticated())

            // Nuestra página de login (templates/login.html)
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(loginExitoso)      // guarda el último acceso y manda al inicio
                .failureUrl("/login?error")
                .permitAll())

            // Cerrar sesión: regresa al login con un mensaje
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?salir")
                .permitAll())

            // Si entra a algo que su rol no permite: nuestra página "Acceso restringido" (no la página blanca)
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));

        return http.build();
    }
}
