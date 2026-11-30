package cl.duoc.usuariosacceso.servicio;

import java.util.Locale;
import java.util.Set;

import cl.duoc.usuariosacceso.error.RecursoNoEncontradoException;
import cl.duoc.usuariosacceso.modelo.Rol;
import cl.duoc.usuariosacceso.modelo.Usuario;
import cl.duoc.usuariosacceso.repositorio.RolRepository;
import cl.duoc.usuariosacceso.repositorio.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final String correo;
    private final String contrasena;
    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAdminInitializer(
            @Value("${app.bootstrap-admin.email:}") String correo,
            @Value("${app.bootstrap-admin.password:}") String contrasena,
            UsuarioRepository usuarios,
            RolRepository roles,
            PasswordEncoder passwordEncoder) {
        this.correo = correo.trim().toLowerCase(Locale.ROOT);
        this.contrasena = contrasena;
        this.usuarios = usuarios;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (correo.isBlank() && contrasena.isBlank()) {
            return;
        }
        if (correo.isBlank() || contrasena.isBlank() || contrasena.length() < 8) {
            throw new IllegalStateException(
                    "Configura APP_BOOTSTRAP_ADMIN_EMAIL y APP_BOOTSTRAP_ADMIN_PASSWORD (mínimo 8 caracteres)");
        }
        if (usuarios.count() > 0) {
            return;
        }
        Rol jefatura = roles.findByCodigo("JEFATURA")
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el rol JEFATURA; ejecuta primero database/schema.sql"));
        usuarios.save(new Usuario("Administrador AquaControl", correo,
                passwordEncoder.encode(contrasena), jefatura, Set.of()));
    }
}
