package cl.duoc.huertohogar.controller;

import cl.duoc.huertohogar.dto.BoletaRequest;
import cl.duoc.huertohogar.dto.BoletaResponse;
import cl.duoc.huertohogar.dto.EstadoRequest;
import cl.duoc.huertohogar.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Boletas (órdenes)", description = "Compras de la tienda. Crear y ver las propias: cualquier usuario con sesión. "
        + "Ver todas: ADMIN y VENDEDOR. Cambiar estado y eliminar: ADMIN.")
public class BoletaController {

    private final BoletaService service;

    public BoletaController(BoletaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una compra", description = "En una sola transacción valida el stock, toma el precio vigente desde la base "
            + "(el precio no viaja desde el navegador), calcula el total, descuenta el stock y guarda la boleta con sus detalles.")
    @ApiResponse(responseCode = "201", description = "Compra registrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o carrito vacío")
    @ApiResponse(responseCode = "401", description = "Sin sesión")
    @ApiResponse(responseCode = "404", description = "Producto inexistente")
    @ApiResponse(responseCode = "409", description = "Stock insuficiente")
    public BoletaResponse crear(@Valid @RequestBody BoletaRequest req, Authentication auth) {
        return service.crear(req, auth.getName());
    }

    @GetMapping("/mis-boletas")
    @Operation(summary = "Compras del usuario actual", description = "Boletas del dueño del token, de la más reciente a la más antigua.")
    @ApiResponse(responseCode = "200", description = "Listado de sus boletas")
    @ApiResponse(responseCode = "401", description = "Sin sesión")
    public List<BoletaResponse> misBoletas(Authentication auth) {
        return service.misBoletas(auth.getName());
    }

    @GetMapping
    @Operation(summary = "Listar todas las boletas (ADMIN, VENDEDOR)", description = "Todas las órdenes de la tienda, de la más reciente a la más antigua.")
    @ApiResponse(responseCode = "200", description = "Listado de boletas")
    @ApiResponse(responseCode = "403", description = "El cliente no puede ver todas las órdenes")
    public List<BoletaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una boleta", description = "ADMIN y VENDEDOR ven cualquier boleta; el CLIENTE solo las suyas.")
    @ApiResponse(responseCode = "200", description = "Boleta con sus detalles")
    @ApiResponse(responseCode = "403", description = "La boleta pertenece a otro cliente")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    public BoletaResponse obtener(@PathVariable Long id, Authentication auth) {
        boolean puedeVerTodas = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_VENDEDOR"));
        return service.obtener(id, auth.getName(), puedeVerTodas);
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado (ADMIN)", description = "Flujo: PAGADA → ENVIADA → ENTREGADA. Solo una boleta PAGADA se puede ANULAR "
            + "y al anularla se devuelve el stock.")
    @ApiResponse(responseCode = "200", description = "Estado actualizado")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    @ApiResponse(responseCode = "409", description = "Cambio de estado no permitido")
    public BoletaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return service.cambiarEstado(id, req.estado());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar boleta (ADMIN)", description = "Solo se eliminan boletas ANULADAS; las ventas vigentes se conservan como historial.")
    @ApiResponse(responseCode = "204", description = "Eliminada")
    @ApiResponse(responseCode = "404", description = "No encontrada")
    @ApiResponse(responseCode = "409", description = "La boleta no está anulada")
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
