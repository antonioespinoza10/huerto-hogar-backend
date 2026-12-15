package cl.duoc.huertohogar.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import cl.duoc.huertohogar.dto.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;

import java.util.Map;
import org.springframework.context.annotation.Configuration;

/** Configuración de Swagger: título de la API y botón "Authorize" para probar con el token JWT. */
@Configuration
public class OpenApiConfig {

    /**
     * Todas las respuestas de error (4xx y 5xx) se documentan con el mismo esquema ErrorResponse
     * {fecha, estado, error, mensaje, detalles}, que es lo que realmente devuelve GlobalExceptionHandler.
     */
    @Bean
    public OpenApiCustomizer erroresConFormatoUnico() {
        return openApi -> {
            Map<String, Schema> esquemas = ModelConverters.getInstance().read(ErrorResponse.class);
            esquemas.forEach(openApi.getComponents()::addSchemas);
            openApi.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(op ->
                    op.getResponses().forEach((codigo, respuesta) -> {
                        if (codigo.startsWith("4") || codigo.startsWith("5")) {
                            respuesta.setContent(new Content().addMediaType("application/json",
                                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))));
                        } else if (codigo.equals("204")) {
                            respuesta.setContent(null);
                        }
                    })));
        };
    }

    @Bean
    public OpenAPI huertoHogarOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("HuertoHogar API")
                        .version("v1")
                        .description("API REST de la tienda HuertoHogar: productos, categorías, usuarios y boletas. "
                                + "Para los endpoints protegidos, inicia sesión en /api/v1/auth/login, copia el token "
                                + "y pégalo en el botón Authorize. Cuentas de prueba: admin@duoc.cl / admin123 (ADMIN), "
                                + "vendedor@duoc.cl / vende123 (VENDEDOR) y cliente@gmail.com / cliente123 (CLIENTE).")
                        .contact(new Contact().name("Equipo HuertoHogar - DSY1104 Sección 003D")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
