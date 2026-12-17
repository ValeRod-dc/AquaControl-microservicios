package cl.duoc.usuariosacceso.servicio;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.usuariosacceso.dto.PerfilUpdateRequest;
import cl.duoc.usuariosacceso.dto.CambiarPasswordRequest;
import cl.duoc.usuariosacceso.dto.UsuarioCreateRequest;
import cl.duoc.usuariosacceso.dto.UsuarioResponse;
import cl.duoc.usuariosacceso.dto.UsuarioUpdateRequest;
import cl.duoc.usuariosacceso.error.OperacionNoPermitidaException;
import cl.duoc.usuariosacceso.error.ContrasenaActualInvalidaException;
import cl.duoc.usuariosacceso.error.RecursoDuplicadoException;
import cl.duoc.usuariosacceso.error.RecursoNoEncontradoException;
import cl.duoc.usuariosacceso.modelo.Rol;
import cl.duoc.usuariosacceso.modelo.Usuario;
import cl.duoc.usuariosacceso.repositorio.RolRepository;
import cl.duoc.usuariosacceso.repositorio.UsuarioRepository;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class UsuarioService {

    private static final Set<String> ROLES_VALIDOS = Set.of("OPERARIO", "SUPERVISOR", "JEFATURA");

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final CatalogoPuntosClient catalogo;

    public UsuarioService(
            UsuarioRepository usuarios,
            RolRepository roles,
            PasswordEncoder passwordEncoder,
            CatalogoPuntosClient catalogo) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.catalogo = catalogo;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(UsuarioResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return UsuarioResponse.desde(buscarEntidad(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest solicitud, Jwt jwt) {
        String correo = normalizarCorreo(solicitud.correo());
        validarCorreoDisponible(correo, null);
        Rol rol = buscarRol(solicitud.rol());
        validarAsignaciones(solicitud.granjaIds(), solicitud.puntoIds(), jwt);
        Usuario usuario = new Usuario(solicitud.nombre().trim(), correo,
                passwordEncoder.encode(solicitud.contrasena()), rol, solicitud.granjaIds(),
                solicitud.puntoIds() == null ? Set.of() : solicitud.puntoIds());
        return UsuarioResponse.desde(usuarios.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest solicitud, Jwt jwt) {
        Usuario usuario = buscarEntidad(id);
        String correo = normalizarCorreo(solicitud.correo());
        validarCorreoDisponible(correo, id);
        Rol rol = buscarRol(solicitud.rol());
        Set<Long> puntoIds = solicitud.puntoIds() == null ? usuario.getPuntoIds() : solicitud.puntoIds();
        validarAsignaciones(solicitud.granjaIds(), puntoIds, jwt);
        protegerUltimaJefatura(usuario,
                solicitud.activo() && "JEFATURA".equals(rol.getCodigo()));
        usuario.actualizar(solicitud.nombre().trim(), correo, rol, solicitud.activo(), solicitud.granjaIds(),
                puntoIds);
        if (solicitud.contrasena() != null && !solicitud.contrasena().isBlank()) {
            usuario.cambiarPassword(passwordEncoder.encode(solicitud.contrasena()));
        }
        return UsuarioResponse.desde(usuario);
    }

    @Transactional
    public void desactivar(Long id) {
        Usuario usuario = buscarEntidad(id);
        protegerUltimaJefatura(usuario, false);
        usuario.desactivar();
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, PerfilUpdateRequest solicitud) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        String correo = normalizarCorreo(solicitud.correo());
        validarCorreoDisponible(correo, usuario.getId());
        usuario.actualizarPerfil(solicitud.nombre().trim(), correo);
        return UsuarioResponse.desde(usuario);
    }

    @Transactional
    public void cambiarContrasena(Long id, CambiarPasswordRequest solicitud) {
        Usuario usuario = buscarEntidad(id);
        if (!passwordEncoder.matches(solicitud.contrasenaActual(), usuario.getPasswordHash())) {
            throw new ContrasenaActualInvalidaException();
        }
        if (passwordEncoder.matches(solicitud.nuevaContrasena(), usuario.getPasswordHash())) {
            throw new OperacionNoPermitidaException("La nueva contraseña debe ser diferente a la actual");
        }
        usuario.cambiarPassword(passwordEncoder.encode(solicitud.nuevaContrasena()));
        usuarios.save(usuario);
    }

    private Usuario buscarEntidad(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private Rol buscarRol(String codigo) {
        String rol = codigo.trim().toUpperCase(Locale.ROOT);
        if (!ROLES_VALIDOS.contains(rol)) {
            throw new RecursoNoEncontradoException("El rol indicado no existe");
        }
        return roles.findByCodigo(rol)
                .orElseThrow(() -> new RecursoNoEncontradoException("El rol indicado no existe"));
    }

    private void validarCorreoDisponible(String correo, Long idActual) {
        usuarios.findByCorreoIgnoreCase(correo).ifPresent(existente -> {
            if (!existente.getId().equals(idActual)) {
                throw new RecursoDuplicadoException("Ya existe un usuario con ese correo");
            }
        });
    }

    private void protegerUltimaJefatura(Usuario usuario, boolean seguiraJefaturaActivo) {
        if ("JEFATURA".equals(usuario.getRol().getCodigo()) && usuario.isActivo() && !seguiraJefaturaActivo
                && usuarios.countByRolCodigoAndActivoTrue("JEFATURA") <= 1) {
            throw new OperacionNoPermitidaException("No se puede desactivar la última cuenta de jefatura activa");
        }
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private void validarAsignaciones(Set<Long> granjaIds, Set<Long> puntoIds, Jwt jwt) {
        if (granjaIds.isEmpty() && (puntoIds == null || puntoIds.isEmpty())) {
            return;
        }
        Set<Long> granjasValidas = new java.util.HashSet<>();
        Set<Long> puntosValidos = new java.util.HashSet<>();
        catalogo.listar(jwt).forEach(punto -> {
            puntosValidos.add(punto.id());
            granjasValidas.add(punto.granjaId());
        });
        if (!granjasValidas.containsAll(granjaIds)) {
            throw new RecursoNoEncontradoException(
                    "Una o más granjas asignadas no existen en granjas-puntos");
        }
        if (puntoIds != null && !puntosValidos.containsAll(puntoIds)) {
            throw new RecursoNoEncontradoException(
                    "Uno o más puntos asignados no existen en granjas-puntos");
        }
    }
}
