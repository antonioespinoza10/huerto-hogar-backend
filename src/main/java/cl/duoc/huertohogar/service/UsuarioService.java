package cl.duoc.huertohogar.service;

import cl.duoc.huertohogar.dto.UsuarioRequest;
import cl.duoc.huertohogar.dto.UsuarioResponse;
import cl.duoc.huertohogar.exception.RecursoNoEncontradoException;
import cl.duoc.huertohogar.exception.ReglaNegocioException;
import cl.duoc.huertohogar.model.Rol;
import cl.duoc.huertohogar.model.Usuario;
import cl.duoc.huertohogar.repository.BoletaRepository;
import cl.duoc.huertohogar.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, BoletaRepository boletaRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.boletaRepository = boletaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest req) {
        String correo = req.correo().trim().toLowerCase();
        String run = req.run().trim().toUpperCase();
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        if (usuarioRepository.existsByRunIgnoreCase(run)) {
            throw new ReglaNegocioException("Ese RUN ya está registrado");
        }
        validarPassword(req.password(), true);
        Usuario u = new Usuario(req.nombre().trim(), req.apellido().trim(), correo,
                passwordEncoder.encode(req.password()), req.rol());
        aplicarDatos(u, req, run);
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest req, String correoActual) {
        Usuario u = buscar(id);
        String correo = req.correo().trim().toLowerCase();
        String run = req.run().trim().toUpperCase();
        usuarioRepository.findByCorreoIgnoreCase(correo)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> { throw new ReglaNegocioException("Ese correo ya está registrado"); });
        usuarioRepository.findByRunIgnoreCase(run)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> { throw new ReglaNegocioException("Ese RUN ya está registrado"); });
        if (u.getCorreo().equalsIgnoreCase(correoActual) && req.rol() != Rol.ADMIN) {
            throw new ReglaNegocioException("No puedes quitarte el rol de administrador a ti mismo");
        }
        u.setNombre(req.nombre().trim());
        u.setApellido(req.apellido().trim());
        u.setCorreo(correo);
        u.setRol(req.rol());
        aplicarDatos(u, req, run);
        if (req.password() != null && !req.password().isBlank()) {
            validarPassword(req.password(), false);
            u.setPassword(passwordEncoder.encode(req.password()));
            u.setRefreshJti(null); // al cambiar la contraseña se cierran sus sesiones
        }
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    /**
     * Reglas: un administrador no puede eliminarse a sí mismo, no se elimina al último administrador
     * y no se elimina un usuario con compras (se perdería el historial de boletas).
     */
    @Transactional
    public void eliminar(Long id, String correoActual) {
        Usuario u = buscar(id);
        if (u.getCorreo().equalsIgnoreCase(correoActual)) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta");
        }
        if (u.getRol() == Rol.ADMIN && usuarioRepository.countByRol(Rol.ADMIN) <= 1) {
            throw new ReglaNegocioException("Debe quedar al menos un administrador");
        }
        long compras = boletaRepository.countByUsuarioId(id);
        if (compras > 0) {
            throw new ReglaNegocioException("No se puede eliminar a " + u.getNombre() + " " + u.getApellido()
                    + ": tiene " + compras + " compra(s) registrada(s)");
        }
        usuarioRepository.delete(u);
    }

    private void aplicarDatos(Usuario u, UsuarioRequest req, String run) {
        u.setRun(run);
        u.setFechaNacimiento(req.fechaNacimiento());
        u.setRegion(req.region());
        u.setComuna(req.comuna());
        u.setDireccion(req.direccion().trim());
    }

    /** Contraseña entre 4 y 10 caracteres (Anexo 1). Al crear es obligatoria. */
    private void validarPassword(String password, boolean obligatoria) {
        if (password == null || password.isBlank()) {
            if (obligatoria) throw new ReglaNegocioException("La contraseña es obligatoria");
            return;
        }
        if (password.length() < 4 || password.length() > 10) {
            throw new ReglaNegocioException("La contraseña debe tener entre 4 y 10 caracteres");
        }
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario " + id + " no encontrado"));
    }
}
