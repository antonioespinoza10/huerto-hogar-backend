package cl.duoc.huertohogar.dto;

import cl.duoc.huertohogar.validation.Reglas;
import cl.duoc.huertohogar.validation.RunValido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Registro público de clientes: mismos campos y reglas que la creación de usuarios del administrador (sin rol). */
public record RegistroRequest(
        @Schema(example = "19011029K") @NotBlank(message = "El RUN es obligatorio") @Size(min = 7, max = 9, message = "El RUN debe tener entre 7 y 9 caracteres") @RunValido String run,
        @Schema(example = "Ana") @NotBlank(message = "El nombre es obligatorio") @Size(max = 50, message = "El nombre admite hasta 50 caracteres") String nombre,
        @Schema(example = "Rojas Díaz") @NotBlank(message = "Los apellidos son obligatorios") @Size(max = 100, message = "Los apellidos admiten hasta 100 caracteres") String apellido,
        @Schema(example = "ana@gmail.com") @NotBlank(message = "El correo es obligatorio") @Size(max = 100, message = "El correo admite hasta 100 caracteres") @Email(message = "Correo inválido")
        @Pattern(regexp = Reglas.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Reglas.MENSAJE_CORREO) String correo,
        @Schema(example = "secreto1") @NotBlank(message = "La contraseña es obligatoria") @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres") String password,
        @Past(message = "La fecha de nacimiento debe ser anterior a hoy") LocalDate fechaNacimiento,
        @Schema(example = "Región Metropolitana de Santiago") @NotBlank(message = "La región es obligatoria") @Size(max = 60) String region,
        @Schema(example = "Santiago") @NotBlank(message = "La comuna es obligatoria") @Size(max = 60) String comuna,
        @Schema(example = "Av. Siempre Viva 123") @NotBlank(message = "La dirección es obligatoria") @Size(max = 300, message = "La dirección admite hasta 300 caracteres") String direccion) {
}
