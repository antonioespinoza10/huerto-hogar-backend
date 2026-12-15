package cl.duoc.huertohogar.dto;

import cl.duoc.huertohogar.model.Rol;
import cl.duoc.huertohogar.model.Usuario;

import java.time.LocalDate;

/** Datos públicos del usuario: nunca incluye la contraseña ni el identificador del refresh token. */
public record UsuarioResponse(Long id, String run, String nombre, String apellido, String correo, Rol rol,
                              LocalDate fechaNacimiento, String region, String comuna, String direccion) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellido(), u.getCorreo(), u.getRol(),
                u.getFechaNacimiento(), u.getRegion(), u.getComuna(), u.getDireccion());
    }
}
