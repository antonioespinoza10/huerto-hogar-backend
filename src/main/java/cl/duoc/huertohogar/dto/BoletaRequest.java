package cl.duoc.huertohogar.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/** Compra enviada por el checkout: productos del carrito + datos de despacho. El total lo calcula el servidor. */
public record BoletaRequest(
        @NotEmpty(message = "El carrito está vacío") List<@Valid Item> items,
        @NotNull(message = "Faltan los datos de despacho") @Valid Despacho despacho) {

    public record Item(
            @NotNull(message = "Falta el producto") Long productoId,
            @NotNull @Positive(message = "La cantidad debe ser mayor a 0") Integer cantidad) {
    }

    public record Despacho(
            @NotBlank(message = "El nombre es obligatorio") @Size(max = 50, message = "El nombre admite hasta 50 caracteres") String nombre,
            @NotBlank(message = "Los apellidos son obligatorios") @Size(max = 100, message = "Los apellidos admiten hasta 100 caracteres") String apellido,
            @NotBlank(message = "El correo es obligatorio") @Size(max = 100) @Email(message = "Correo inválido") String correo,
            @NotBlank(message = "La calle es obligatoria") @Size(max = 150, message = "La calle admite hasta 150 caracteres") String calle,
            @Size(max = 60) String departamento,
            @NotBlank(message = "La región es obligatoria") String region,
            @NotBlank(message = "La comuna es obligatoria") String comuna,
            @Size(max = 300, message = "Las indicaciones admiten hasta 300 caracteres") String indicaciones) {
    }
}
