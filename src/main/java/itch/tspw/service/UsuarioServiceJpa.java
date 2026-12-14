package itch.tspw.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import itch.tspw.model.Autenticacion;
import itch.tspw.model.TipoUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.AutenticacionRepository;
import itch.tspw.repository.TipoUsuarioRepository;
import itch.tspw.repository.UsuarioRepository;

@Service
public class UsuarioServiceJpa implements IUsuarioService {

    // Número de control: 8 o 9 dígitos, puede empezar con una letra (ej. 21520123, C21520123)
    private static final String REGEX_CONTROL = "^[A-Z]?\\d{8,9}$";
    // RFC: 3 o 4 letras, 6 dígitos de la fecha y 3 de homoclave (ej. GOLJ800101AB1)
    private static final String REGEX_RFC = "^[A-ZÑ&]{3,4}\\d{6}[A-Z0-9]{3}$";

    @Autowired
    private UsuarioRepository usuarioRepo;
    @Autowired
    private AutenticacionRepository autenticacionRepo;
    @Autowired
    private TipoUsuarioRepository tipoRepo;
    @Autowired
    private PasswordEncoder passwordEncoder;   // encripta con BCrypt

    public List<Usuario> buscarTodos() { return usuarioRepo.findAllByOrderByNombreAscApellidosAsc(); }

    public Usuario buscarPorId(Integer id) { return id == null ? null : usuarioRepo.findById(id).orElse(null); }

    public List<Usuario> buscar(String texto, String tipo) {
        List<Usuario> lista = (texto != null && !texto.isBlank())
                ? usuarioRepo.buscarPorTexto(texto.trim())
                : buscarTodos();
        if (tipo != null && !tipo.isBlank()) {
            lista = lista.stream().filter(u -> tipo.equals(u.getRol())).toList();
        }
        return lista;
    }

    public List<Usuario> buscarActivosPorTipos(List<String> tipos) {
        return usuarioRepo.findByTipoUsuario_NombreInAndEstadoOrderByNombreAscApellidosAsc(tipos, 1);
    }

    public List<Usuario> buscarActivos() { return usuarioRepo.findByEstadoOrderByNombreAscApellidosAsc(1); }

    public Usuario buscarPorUsername(String username) {
        if (username == null) return null;
        Autenticacion a = autenticacionRepo.findByUsernameIgnoreCase(username);
        return a != null ? a.getUsuario() : null;
    }

    public Autenticacion buscarAutenticacion(Integer idUsuario) {
        return autenticacionRepo.findByUsuario_IdUsuario(idUsuario);
    }

    public List<TipoUsuario> buscarTipos() { return tipoRepo.findAllByOrderByNombreAsc(); }

    public TipoUsuario buscarTipo(String nombre) { return tipoRepo.findByNombre(nombre); }

    public String tipoIdentificador(String identificador) {
        if (identificador == null) return null;
        String id = identificador.trim().toUpperCase();
        if (id.matches(REGEX_CONTROL)) return "CONTROL";
        if (id.matches(REGEX_RFC)) return "RFC";
        return null;
    }

    @Transactional
    public Usuario registrar(Usuario usuario, String identificador, String password) {
        String id = identificador == null ? "" : identificador.trim().toUpperCase();
        String tipoId = tipoIdentificador(id);
        if (tipoId == null) {
            throw new IllegalStateException("Escribe un número de control (ej. 21520123) o un RFC válido (ej. GOLJ800101AB1)");
        }
        validarPassword(password);
        if (autenticacionRepo.existsByUsernameIgnoreCase(id)) {
            throw new IllegalStateException("Ya existe una cuenta con " + id);
        }
        // Número de control = ESTUDIANTE, RFC = INVITADO
        if (tipoId.equals("CONTROL")) {
            usuario.setNumeroControl(id);
            usuario.setRfc(null);
            usuario.setTipoUsuario(tipoRepo.findByNombre(TipoUsuario.ESTUDIANTE));
        } else {
            usuario.setRfc(id);
            usuario.setNumeroControl(null);
            usuario.setTipoUsuario(tipoRepo.findByNombre(TipoUsuario.INVITADO));
        }
        usuario.setIdUsuario(null);
        usuario.setEstado(1);
        if (usuario.getFotografia() == null) usuario.setFotografia("no-image.png");
        limpiar(usuario);
        usuarioRepo.save(usuario);

        Autenticacion a = new Autenticacion();
        a.setUsuario(usuario);
        a.setUsername(id);
        a.setPasswordHash(passwordEncoder.encode(password));
        a.setRol(usuario.getRol());
        autenticacionRepo.save(a);
        return usuario;
    }

    @Transactional
    public Usuario guardar(Usuario usuario, Integer idTipoUsuario, String username, String password) {
        TipoUsuario tipo = idTipoUsuario == null ? null : tipoRepo.findById(idTipoUsuario).orElse(null);
        if (tipo == null) throw new IllegalStateException("Selecciona el tipo de usuario");
        limpiar(usuario);
        // Valida el formato del número de control y del RFC (si se escribieron)
        if (usuario.getNumeroControl() != null && !"CONTROL".equals(tipoIdentificador(usuario.getNumeroControl()))) {
            throw new IllegalStateException("El número de control no es válido (ej. 21520123)");
        }
        if (usuario.getRfc() != null && !"RFC".equals(tipoIdentificador(usuario.getRfc()))) {
            throw new IllegalStateException("El RFC no es válido (ej. GOLJ800101AB1)");
        }
        // Que no se repitan
        Usuario otro = usuario.getNumeroControl() == null ? null : usuarioRepo.findByNumeroControlIgnoreCase(usuario.getNumeroControl());
        if (otro != null && !otro.getIdUsuario().equals(usuario.getIdUsuario())) {
            throw new IllegalStateException("Ya existe un usuario con el número de control " + usuario.getNumeroControl());
        }
        otro = usuario.getRfc() == null ? null : usuarioRepo.findByRfcIgnoreCase(usuario.getRfc());
        if (otro != null && !otro.getIdUsuario().equals(usuario.getIdUsuario())) {
            throw new IllegalStateException("Ya existe un usuario con el RFC " + usuario.getRfc());
        }
        // El username: el que se escribió o, si viene vacío, el número de control / RFC
        String user = (username == null || username.isBlank()) ? usuario.getIdentificador() : username.trim();
        if (user == null || user.isBlank()) throw new IllegalStateException("Escribe el usuario (username) para iniciar sesión");
        Autenticacion a = usuario.getIdUsuario() == null ? null : autenticacionRepo.findByUsuario_IdUsuario(usuario.getIdUsuario());
        Autenticacion conEseUser = autenticacionRepo.findByUsernameIgnoreCase(user);
        if (conEseUser != null && (a == null || !conEseUser.getIdAutenticacion().equals(a.getIdAutenticacion()))) {
            throw new IllegalStateException("El usuario (username) " + user + " ya está ocupado");
        }
        boolean nuevo = (a == null);
        if (nuevo || (password != null && !password.isBlank())) validarPassword(password);

        // Al editar se conservan la foto y el estado si no vienen en el formulario
        if (usuario.getIdUsuario() != null) {
            Usuario anterior = buscarPorId(usuario.getIdUsuario());
            if (anterior != null) {
                if (usuario.getFotografia() == null) usuario.setFotografia(anterior.getFotografia());
                if (usuario.getEstado() == null) usuario.setEstado(anterior.getEstado());
            }
        }
        if (usuario.getFotografia() == null) usuario.setFotografia("no-image.png");
        if (usuario.getEstado() == null) usuario.setEstado(1);
        usuario.setTipoUsuario(tipo);
        usuarioRepo.save(usuario);

        if (nuevo) {
            a = new Autenticacion();
            a.setUsuario(usuario);
        }
        a.setUsername(user);
        a.setRol(tipo.getNombre());
        if (password != null && !password.isBlank()) a.setPasswordHash(passwordEncoder.encode(password));
        autenticacionRepo.save(a);
        return usuario;
    }

    @Transactional
    public void cambiarRol(Integer idUsuario, Integer idTipoUsuario) {
        Usuario u = buscarPorId(idUsuario);
        TipoUsuario tipo = idTipoUsuario == null ? null : tipoRepo.findById(idTipoUsuario).orElse(null);
        if (u == null || tipo == null) throw new IllegalStateException("Selecciona un usuario y un tipo válidos");
        // No se puede dejar el sistema sin administradores
        if (u.esDeTipo(TipoUsuario.ADMINISTRADOR) && !tipo.getNombre().equals(TipoUsuario.ADMINISTRADOR)
                && usuarioRepo.countByTipoUsuario_Nombre(TipoUsuario.ADMINISTRADOR) <= 1) {
            throw new IllegalStateException("Debe quedar al menos un ADMINISTRADOR");
        }
        u.setTipoUsuario(tipo);
        usuarioRepo.save(u);
        // El rol de la autenticación siempre es el mismo que el tipo de usuario
        Autenticacion a = autenticacionRepo.findByUsuario_IdUsuario(idUsuario);
        if (a != null) {
            a.setRol(tipo.getNombre());
            autenticacionRepo.save(a);
        }
    }

    @Transactional
    public void cambiarEstado(Integer idUsuario) {
        Usuario u = buscarPorId(idUsuario);
        if (u == null) return;
        if (Integer.valueOf(1).equals(u.getEstado()) && u.esDeTipo(TipoUsuario.ADMINISTRADOR)
                && usuarioRepo.countByTipoUsuario_Nombre(TipoUsuario.ADMINISTRADOR) <= 1) {
            throw new IllegalStateException("No puedes desactivar al único ADMINISTRADOR");
        }
        u.setEstado(Integer.valueOf(1).equals(u.getEstado()) ? 0 : 1);
        usuarioRepo.save(u);
    }

    @Transactional
    public void cambiarPassword(Integer idUsuario, String actual, String nueva) {
        Autenticacion a = autenticacionRepo.findByUsuario_IdUsuario(idUsuario);
        if (a == null) throw new IllegalStateException("El usuario no tiene cuenta");
        if (actual == null || !passwordEncoder.matches(actual, a.getPasswordHash())) {
            throw new IllegalStateException("La contraseña actual no es correcta");
        }
        validarPassword(nueva);
        a.setPasswordHash(passwordEncoder.encode(nueva));
        autenticacionRepo.save(a);
    }

    @Transactional
    public void actualizarPerfil(Integer idUsuario, String email, String telefono, String carrera, String fotografia) {
        Usuario u = buscarPorId(idUsuario);
        if (u == null) return;
        u.setEmail(vacioANull(email));
        u.setTelefono(vacioANull(telefono));
        u.setCarrera(vacioANull(carrera));
        if (fotografia != null) u.setFotografia(fotografia);
        usuarioRepo.save(u);
    }

    @Transactional
    public void registrarAcceso(String username) {
        Autenticacion a = autenticacionRepo.findByUsernameIgnoreCase(username);
        if (a != null) {
            a.setUltimoAcceso(LocalDateTime.now());
            autenticacionRepo.save(a);
        }
    }

    // La contraseña debe tener al menos 6 caracteres
    private void validarPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new IllegalStateException("La contraseña debe tener al menos 6 caracteres");
        }
    }

    // Quita espacios, pasa a mayúsculas el no. de control y el RFC, y deja en null lo vacío
    private void limpiar(Usuario u) {
        u.setNombre(u.getNombre() == null ? null : u.getNombre().trim());
        u.setApellidos(u.getApellidos() == null ? null : u.getApellidos().trim());
        u.setNumeroControl(vacioANull(u.getNumeroControl() == null ? null : u.getNumeroControl().toUpperCase()));
        u.setRfc(vacioANull(u.getRfc() == null ? null : u.getRfc().toUpperCase()));
        u.setEmail(vacioANull(u.getEmail()));
        u.setTelefono(vacioANull(u.getTelefono()));
        u.setCarrera(vacioANull(u.getCarrera()));
        if (u.getNombre() == null || u.getNombre().isBlank() || u.getApellidos() == null || u.getApellidos().isBlank()) {
            throw new IllegalStateException("Escribe el nombre y los apellidos");
        }
    }

    private String vacioANull(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }
}
