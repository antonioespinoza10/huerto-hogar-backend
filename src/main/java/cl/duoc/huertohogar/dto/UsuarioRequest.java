package cl.duoc.huertohogar.dto;

import cl.duoc.huertohogar.model.Rol;
import cl.duoc.huertohogar.validation.Reglas;
import cl.duoc.huertohogar.validation.RunValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Alta o edición de usuarios por el administrador. En edición, password vacío = se mantiene la actual. */
public record UsuarioRequest(
        @Schema(example = "19011029K") @NotBlank(message = "El RUN es obligatorio") @Size(min = 7, max = 9, message = "El RUN debe tener entre 7 y 9 caracteres") @RunValido String run,
        @Schema(example = "Luis") @NotBlank(message = "El nombre es obligatorio") @Size(max = 50, message = "El nombre admite hasta 50 caracteres") String nombre,
        @Schema(example = "Pérez Soto") @NotBlank(message = "Los apellidos son obligatorios") @Size(max = 100, message = "Los apellidos admiten hasta 100 caracteres") String apellido,
        @Schema(example = "luis@duoc.cl") @NotBlank(message = "El correo es obligatorio") @Size(max = 100, message = "El correo admite hasta 100 caracteres") @Email(message = "Correo inválido")
        @Pattern(regexp = Reglas.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Reglas.MENSAJE_CORREO) String correo,
        @Schema(example = "clave123", description = "Entre 4 y 10 caracteres. Al editar, vacío mantiene la actual.") String password,
        @Past(message = "La fecha de nacimiento debe ser anterior a hoy") LocalDate fechaNacimiento,
        @NotNull(message = "El rol es obligatorio") Rol rol,
        @Schema(example = "Región Metropolitana de Santiago") @NotBlank(message = "La región es obligatoria") @Size(max = 60) String region,
        @Schema(example = "Santiago") @NotBlank(message = "La comuna es obligatoria") @Size(max = 60) String comuna,
        @Schema(example = "Av. Siempre Viva 123") @NotBlank(message = "La dirección es obligatoria") @Size(max = 300, message = "La dirección admite hasta 300 caracteres") String direccion) {
}
