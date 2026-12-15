package cl.duoc.huertohogar.dto;

import cl.duoc.huertohogar.validation.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @Schema(example = "admin@duoc.cl") @NotBlank(message = "El correo es obligatorio") @Size(max = 100, message = "El correo admite hasta 100 caracteres") @Email(message = "Correo inválido")
        @Pattern(regexp = Reglas.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Reglas.MENSAJE_CORREO) String correo,
        @Schema(example = "admin123") @NotBlank(message = "La contraseña es obligatoria") @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres") String password) {
}
