package cl.duoc.huertohogar.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Datos para crear o editar un producto (reglas del Anexo 1: código mín. 3, nombre máx. 100, precio y stock desde 0). */
public record ProductoRequest(
        @Schema(example = "SE006") @NotBlank(message = "El código es obligatorio") @Size(min = 3, max = 30, message = "El código debe tener al menos 3 caracteres") String codigo,
        @Schema(example = "Semillas de Cilantro") @NotBlank(message = "El nombre es obligatorio") @Size(max = 100, message = "El nombre admite hasta 100 caracteres") String nombre,
        @Schema(example = "Ideal para maceteros") @Size(max = 500, message = "La descripción admite hasta 500 caracteres") String descripcion,
        @Schema(example = "1500", description = "Pesos chilenos. 0 = producto gratis") @NotNull(message = "El precio es obligatorio") @PositiveOrZero(message = "El precio no puede ser negativo") Integer precio,
        @Schema(example = "20") @NotNull(message = "El stock es obligatorio") @PositiveOrZero(message = "El stock no puede ser negativo") Integer stock,
        @Schema(example = "5", description = "Opcional: alerta cuando el stock sea igual o menor") @PositiveOrZero(message = "El stock crítico no puede ser negativo") Integer stockCritico,
        Boolean oferta,
        @Positive(message = "El precio de oferta debe ser mayor a 0") Integer precioOferta,
        @Size(max = 500) String imagen,
        @NotNull(message = "La categoría es obligatoria") Long categoriaId) {
}
