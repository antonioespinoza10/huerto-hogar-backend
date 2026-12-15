package cl.duoc.huertohogar;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Permisos por rol en la API")
class SeguridadRolesTest extends BaseTest {

    private String productoJson() throws Exception {
        return json.writeValueAsString(Map.of("codigo", "HE900", "nombre", "Pala", "precio", 3000, "stock", 10,
                "categoriaId", herramientas.getId()));
    }

    private String compraJson() throws Exception {
        return json.writeValueAsString(Map.of(
                "items", new Object[]{Map.of("productoId", tomate.getId(), "cantidad", 2)},
                "despacho", Map.of("nombre", "Pedro", "apellido", "Hacker", "correo", "cliente@gmail.com",
                        "calle", "Av. Siempre Viva 123", "region", "Región Metropolitana de Santiago", "comuna", "Cerrillos")));
    }

    private long comprarComo(String token) throws Exception {
        String creada = mvc.perform(post("/api/v1/boletas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(compraJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(3980))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(creada).get("id").asLong();
    }

    @Test
    @DisplayName("El catálogo es público: productos y categorías se leen sin token")
    void catalogoPublico() throws Exception {
        mvc.perform(get("/api/v1/productos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/v1/categorias")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/productos/" + tomate.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria.nombre").value("Semillas"));
        mvc.perform(get("/api/v1/productos/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Producto 999 no encontrado"));
    }

    @Test
    @DisplayName("Stock crítico: sin token 401, cliente 403, vendedor y admin 200")
    void stockCriticoProtegido() throws Exception {
        mvc.perform(get("/api/v1/productos/stock-critico")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/productos/stock-critico").header("Authorization", bearer(cliente))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/productos/stock-critico").header("Authorization", bearer(vendedor)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Humus de Lombriz"));
        mvc.perform(get("/api/v1/productos/stock-critico").header("Authorization", bearer(admin))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("CRUD de productos: sin token 401, cliente y vendedor 403; admin crea 201, edita 200 y elimina 204")
    void crudProductoSoloAdmin() throws Exception {
        mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(productoJson()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content(productoJson()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer(vendedor))
                        .contentType(MediaType.APPLICATION_JSON).content(productoJson()))
                .andExpect(status().isForbidden());
        String creado = mvc.perform(post("/api/v1/productos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(productoJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(creado).get("id").asLong();
        String editado = json.writeValueAsString(Map.of("codigo", "HE900", "nombre", "Pala grande", "precio", 3500,
                "stock", 8, "categoriaId", herramientas.getId()));
        mvc.perform(put("/api/v1/productos/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(editado))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Pala grande"));
        mvc.perform(delete("/api/v1/productos/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        // Código repetido: 409; código corto: 400
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("codigo", tomate.getCodigo(), "nombre", "X", "precio", 0, "stock", 0, "categoriaId", semillas.getId()))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/productos").header("Authorization", bearer(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("codigo", "AB", "nombre", "X", "precio", -1, "stock", 0, "categoriaId", semillas.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.length()").value(2));
    }

    @Test
    @DisplayName("Órdenes: el vendedor y el admin las ven; el cliente no (403)")
    void verOrdenes() throws Exception {
        mvc.perform(get("/api/v1/boletas").header("Authorization", bearer(vendedor))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/boletas").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/boletas").header("Authorization", bearer(cliente))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Usuarios: solo el admin accede; el vendedor recibe 403")
    void usuariosSoloAdmin() throws Exception {
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].refreshJti").doesNotExist());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(vendedor))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Cliente: compra, ve sus compras y el detalle de su boleta; no ve la de otro (403) ni cambia estados (403)")
    void clienteCompra() throws Exception {
        long id = comprarComo(bearer(cliente));

        mvc.perform(get("/api/v1/boletas/mis-boletas").header("Authorization", bearer(cliente)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/v1/boletas/" + id).header("Authorization", bearer(cliente)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.detalles[0].cantidad").value(2));
        var otro = usuario("19011029K", "Otro", "Cliente", "otro@gmail.com", "otro1234", cl.duoc.huertohogar.model.Rol.CLIENTE);
        mvc.perform(get("/api/v1/boletas/" + id).header("Authorization", bearer(otro)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/boletas/" + id).header("Authorization", bearer(vendedor)))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v1/boletas/" + id + "/estado").header("Authorization", bearer(cliente))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/boletas/" + id + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADA\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ENVIADA"));
    }

    @Test
    @DisplayName("Eliminar: usuario con compras 409 (no 401) y boleta pagada 409; boleta anulada 204")
    void eliminarConHistorial() throws Exception {
        long id = comprarComo(bearer(cliente));
        mvc.perform(delete("/api/v1/usuarios/" + cliente.getId()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No se puede eliminar a Pedro Hacker: tiene 1 compra(s) registrada(s)"));
        mvc.perform(delete("/api/v1/boletas/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/boletas/" + id + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ANULADA\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/boletas/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Comprar requiere sesión iniciada (401 sin token)")
    void comprarSinSesion() throws Exception {
        mvc.perform(post("/api/v1/boletas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
