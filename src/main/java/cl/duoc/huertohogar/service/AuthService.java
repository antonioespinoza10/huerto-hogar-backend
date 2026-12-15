package cl.duoc.huertohogar.service;

import cl.duoc.huertohogar.dto.AuthResponse;
import cl.duoc.huertohogar.dto.LoginRequest;
import cl.duoc.huertohogar.dto.RefreshRequest;
import cl.duoc.huertohogar.dto.RegistroRequest;
import cl.duoc.huertohogar.dto.UsuarioResponse;
import cl.duoc.huertohogar.exception.RecursoNoEncontradoException;
import cl.duoc.huertohogar.exception.ReglaNegocioException;
import cl.duoc.huertohogar.model.Rol;
import cl.duoc.huertohogar.model.Usuario;
import cl.duoc.huertohogar.repository.UsuarioRepository;
import cl.duoc.huertohogar.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(req.correo().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Correo o contraseña incorrectos"));
        return emitirTokens(usuario);
    }

    /** Registro público: siempre crea una cuenta con rol CLIENTE. */
    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        String correo = req.correo().trim().toLowerCase();
        String run = req.run().trim().toUpperCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        if (usuarioRepository.existsByRunIgnoreCase(run)) {
            throw new ReglaNegocioException("Ese RUN ya está registrado");
        }
        Usuario usuario = new Usuario(req.nombre().trim(), req.apellido().trim(), correo,
                passwordEncoder.encode(req.password()), Rol.CLIENTE);
        usuario.setRun(run);
        usuario.setFechaNacimiento(req.fechaNacimiento());
        usuario.setRegion(req.region());
        usuario.setComuna(req.comuna());
        usuario.setDireccion(req.direccion().trim());
        return emitirTokens(usuarioRepository.save(usuario));
    }

    /**
     * Renueva la sesión con rotación del refresh token:
     * 1) verifica firma, vencimiento y tipo; 2) compara su jti con el guardado en el usuario;
     * 3) emite un token de acceso y un refresh NUEVOS y guarda el nuevo jti, así el refresh anterior queda invalidado.
     * Si alguien reutiliza un refresh viejo, se revoca la sesión completa por seguridad.
     */
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthResponse renovar(RefreshRequest req) {
        Claims claims;
        try {
            claims = jwtService.claimsDe(req.refreshToken(), JwtService.TIPO_REFRESH);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Refresh token inválido o expirado");
        }
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(claims.getSubject())
                .orElseThrow(() -> new BadCredentialsException("El usuario ya no existe"));
        if (usuario.getRefreshJti() == null || !usuario.getRefreshJti().equals(claims.getId())) {
            usuario.setRefreshJti(null); // posible robo: se cierra la sesión en todos lados
            usuarioRepository.save(usuario);
            throw new BadCredentialsException("Refresh token ya utilizado o revocado. Inicia sesión nuevamente");
        }
        return emitirTokens(usuario);
    }

    /** Cerrar sesión: revoca el refresh token vigente (el de acceso expira solo en minutos). */
    @Transactional
    public void cerrarSesion(String correo) {
        usuarioRepository.findByCorreoIgnoreCase(correo).ifPresent(u -> {
            u.setRefreshJti(null);
            usuarioRepository.save(u);
        });
    }

    public UsuarioResponse usuarioActual(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private AuthResponse emitirTokens(Usuario usuario) {
        String jti = UUID.randomUUID().toString();
        usuario.setRefreshJti(jti);
        usuarioRepository.save(usuario);
        return new AuthResponse(
                jwtService.generarTokenAcceso(usuario),
                jwtService.generarTokenRefresh(usuario, jti),
                "Bearer",
                jwtService.segundosAcceso(),
                UsuarioResponse.de(usuario));
    }
}
