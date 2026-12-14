package itch.tspw.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import itch.tspw.model.TipoUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.TipoUsuarioRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.IUsuarioService;

/*
 * Se ejecuta una vez al arrancar la aplicación:
 *  1) Crea los 5 tipos de usuario si no existen.
 *  2) Si no hay ningún ADMINISTRADOR, crea uno (usuario: admin, contraseña: admin123).
 *  3) Si eventoitch.usuarios-prueba=true, crea un usuario de prueba de cada tipo (si no existen).
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    @Autowired
    private TipoUsuarioRepository tipoRepo;
    @Autowired
    private UsuarioRepository usuarioRepo;
    @Autowired
    private IUsuarioService usuarioService;

    @Value("${eventoitch.usuarios-prueba:false}")
    private boolean usuariosPrueba;

    @Override
    public void run(String... args) {
        crearTipo(TipoUsuario.ADMINISTRADOR, "Puede hacer todo y cambia los roles de los usuarios");
        crearTipo(TipoUsuario.ORGANIZADOR, "Agenda, eventos, inscripciones, asistencia, clima, notificaciones, reportes y constancias");
        crearTipo(TipoUsuario.DOCENTE, "Ve y descarga su constancia, y busca y ve la asistencia de los alumnos");
        crearTipo(TipoUsuario.ESTUDIANTE, "Se inscribe a eventos; ve su asistencia, su QR, sus notificaciones y su constancia");
        crearTipo(TipoUsuario.INVITADO, "Ve sus eventos, su asistencia, su QR y su constancia (lo inscribe el organizador)");

        if (usuarioRepo.countByTipoUsuario_Nombre(TipoUsuario.ADMINISTRADOR) == 0) {
            crearUsuario("Administrador", "del Sistema", null, null, TipoUsuario.ADMINISTRADOR, "admin", "admin123");
            System.out.println(">>> Se creó el administrador: usuario 'admin', contraseña 'admin123' (cámbiala después)");
        }
        if (usuariosPrueba) {
            crearUsuario("Laura", "Méndez Ruiz", null, "MERL850101AB1", TipoUsuario.ORGANIZADOR, "organizador", "organizador123");
            crearUsuario("Jorge", "Salgado Pineda", null, "SAPJ800202CD2", TipoUsuario.DOCENTE, "docente", "docente123");
            crearUsuario("María Fernanda", "Ramírez Núñez", "21520001", null, TipoUsuario.ESTUDIANTE, "21520001", "estudiante123");
            crearUsuario("José Luis", "Gómez Díaz", "21520002", null, TipoUsuario.ESTUDIANTE, "21520002", "estudiante123");
            crearUsuario("Ana", "Torres Vega", null, "TOVA900303EF3", TipoUsuario.INVITADO, "TOVA900303EF3", "invitado123");
        }
    }

    private void crearTipo(String nombre, String descripcion) {
        if (tipoRepo.findByNombre(nombre) == null) tipoRepo.save(new TipoUsuario(nombre, descripcion));
    }

    private void crearUsuario(String nombre, String apellidos, String control, String rfc, String tipo,
                              String username, String password) {
        if (usuarioService.buscarPorUsername(username) != null) return;
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setNumeroControl(control);
        u.setRfc(rfc);
        if (control != null) u.setCarrera("Ingeniería en Sistemas Computacionales");
        usuarioService.guardar(u, tipoRepo.findByNombre(tipo).getIdTipoUsuario(), username, password);
    }
}
