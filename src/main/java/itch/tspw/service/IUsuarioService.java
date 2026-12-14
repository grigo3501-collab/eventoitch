package itch.tspw.service;

import java.util.List;
import itch.tspw.model.Autenticacion;
import itch.tspw.model.TipoUsuario;
import itch.tspw.model.Usuario;

public interface IUsuarioService {
    List<Usuario> buscarTodos();
    Usuario buscarPorId(Integer id);
    // Filtra por texto (nombre, apellidos, no. de control o RFC) y/o por tipo; si vienen vacíos no se aplican
    List<Usuario> buscar(String texto, String tipo);
    // Usuarios ACTIVOS de esos tipos (ej. DOCENTE e INVITADO)
    List<Usuario> buscarActivosPorTipos(List<String> tipos);
    List<Usuario> buscarActivos();
    // El usuario que inició sesión con ese username (o null)
    Usuario buscarPorUsername(String username);
    Autenticacion buscarAutenticacion(Integer idUsuario);
    List<TipoUsuario> buscarTipos();
    TipoUsuario buscarTipo(String nombre);

    /*
     * Registro público. El tipo se decide con el identificador:
     *  - Número de control (ej. 21520123) -> ESTUDIANTE
     *  - RFC (ej. GOLJ800101AB1)          -> INVITADO
     * El username es el mismo identificador. Lanza IllegalStateException si algo no es válido.
     */
    Usuario registrar(Usuario usuario, String identificador, String password);

    /*
     * Alta o edición desde el módulo de Usuarios (solo ADMINISTRADOR).
     * Si password viene vacío al editar, se conserva la contraseña anterior.
     */
    Usuario guardar(Usuario usuario, Integer idTipoUsuario, String username, String password);

    // El administrador cambia el tipo de usuario (rol)
    void cambiarRol(Integer idUsuario, Integer idTipoUsuario);
    // ACTIVO <-> INACTIVO (un usuario inactivo no puede iniciar sesión)
    void cambiarEstado(Integer idUsuario);
    // Cambia la contraseña revisando la actual. Lanza IllegalStateException si la actual no coincide
    void cambiarPassword(Integer idUsuario, String actual, String nueva);
    // Datos que el usuario puede cambiar de su perfil
    void actualizarPerfil(Integer idUsuario, String email, String telefono, String carrera, String fotografia);
    // Guarda la fecha y hora del último inicio de sesión
    void registrarAcceso(String username);

    // ¿Qué tipo de identificador es? "CONTROL", "RFC" o null si no es válido
    String tipoIdentificador(String identificador);
}
