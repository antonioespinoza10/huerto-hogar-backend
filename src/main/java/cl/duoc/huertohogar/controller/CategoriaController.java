package cl.duoc.huertohogar.controller;

import cl.duoc.huertohogar.dto.CategoriaRequest;
import cl.duoc.huertohogar.model.Categoria;
import cl.duoc.huertohogar.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías", description = "CRUD de categorías. Lectura pública; escritura solo ADMIN.")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar categorías", description = "Listado público de categorías del catálogo.")
    @ApiResponse(responseCode = "200", description = "Listado de categorías")
    public List<Categoria> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una categoría", description = "Datos de una categoría por su id.")
    @ApiResponse(responseCode = "200", description = "Categoría encontrada")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    public Categoria obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crear categoría (ADMIN)", description = "El nombre es obligatorio y no puede repetirse.")
    @ApiResponse(responseCode = "201", description = "Creada")
    @ApiResponse(responseCode = "400", description = "Nombre vacío")
    @ApiResponse(responseCode = "403", description = "Sin permisos")
    @ApiResponse(responseCode = "409", description = "Nombre repetido")
    public Categoria crear(@Valid @RequestBody CategoriaRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualizar categoría (ADMIN)", description = "Cambia el nombre; no puede quedar igual a otra categoría.")
    @ApiResponse(responseCode = "200", description = "Actualizada")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    @ApiResponse(responseCode = "409", description = "Nombre repetido")
    public Categoria actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Eliminar categoría (ADMIN)", description = "No permite eliminar categorías con productos asociados.")
    @ApiResponse(responseCode = "204", description = "Eliminada")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    @ApiResponse(responseCode = "409", description = "Tiene productos asociados")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
