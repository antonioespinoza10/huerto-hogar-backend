package cl.duoc.huertohogar.validation;

/**
 * Reglas de validación compartidas (Anexo 1 del caso).
 * Se usan en los DTO con @Pattern para que el backend rechace con 400 lo mismo que el frontend.
 */
public final class Reglas {

    /** Solo correos @duoc.cl, @profesor.duoc.cl y @gmail.com. */
    public static final String CORREO_PERMITIDO =
            "^[A-Za-z0-9._%+-]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$";
    public static final String MENSAJE_CORREO =
            "Solo se aceptan correos @duoc.cl, @profesor.duoc.cl o @gmail.com";

    private Reglas() {
    }
}
