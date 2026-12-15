package cl.duoc.huertohogar;

import cl.duoc.huertohogar.dto.BoletaRequest;
import cl.duoc.huertohogar.dto.BoletaResponse;
import cl.duoc.huertohogar.dto.CategoriaRequest;
import cl.duoc.huertohogar.dto.ProductoRequest;
import cl.duoc.huertohogar.dto.UsuarioRequest;
import cl.duoc.huertohogar.exception.RecursoNoEncontradoException;
import cl.duoc.huertohogar.exception.ReglaNegocioException;
import cl.duoc.huertohogar.model.EstadoBoleta;
import cl.duoc.huertohogar.model.Rol;
import cl.duoc.huertohogar.security.JwtService;
import cl.duoc.huertohogar.service.*;
import cl.duoc.huertohogar.validation.RunValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Lógica de negocio de los servicios")
class ReglasNegocioTest extends BaseTest {

    @Autowired BoletaService boletaService;
    @Autowired ProductoService productoService;
    @Autowired CategoriaService categoriaService;
    @Autowired UsuarioService usuarioService;

    private BoletaRequest compra(BoletaRequest.Item... items) {
        return new BoletaRequest(List.of(items), new BoletaRequest.Despacho("Pedro", "Hacker", "cliente@gmail.com",
                "Av. Siempre Viva 123", null, "Región Metropolitana de Santiago", "Cerrillos", null));
    }

    private int stock(Long id) {
        return productoRepository.findById(id).orElseThrow().getStock();
    }

    @Test
    @DisplayName("Una compra usa el precio de oferta, calcula el total en el servidor y descuenta el stock")
    void compraDescuentaStock() {
        BoletaResponse b = boletaService.crear(compra(
                new BoletaRequest.Item(tomate.getId(), 3),
                new BoletaRequest.Item(humus.getId(), 2)), "cliente@gmail.com");

        assertThat(b.total()).isEqualTo(3 * 1990 + 2 * 6200);
        assertThat(b.detalles()).hasSize(2);
        assertThat(b.usuarioId()).isEqualTo(cliente.getId());
        assertThat(stock(tomate.getId())).isEqualTo(42);
        assertThat(stock(humus.getId())).isZero();
    }

    @Test
    @DisplayName("Sin stock suficiente la compra se rechaza y no se descuenta nada (transacción completa)")
    void stockInsuficiente() {
        assertThatThrownBy(() -> boletaService.crear(compra(
                new BoletaRequest.Item(tomate.getId(), 1),
                new BoletaRequest.Item(humus.getId(), 3)), "cliente@gmail.com"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Stock insuficiente para Humus de Lombriz");
        assertThat(stock(tomate.getId())).isEqualTo(45);
        assertThat(boletaRepository.count()).isZero();
    }

    @Test
    @DisplayName("Anular una boleta PAGADA devuelve el stock; una boleta anulada ya no cambia de estado")
    void anularDevuelveStock() {
        BoletaResponse b = boletaService.crear(compra(new BoletaRequest.Item(tomate.getId(), 5)), "cliente@gmail.com");
        assertThat(stock(tomate.getId())).isEqualTo(40);
        boletaService.cambiarEstado(b.id(), EstadoBoleta.ANULADA);
        assertThat(stock(tomate.getId())).isEqualTo(45);
        assertThatThrownBy(() -> boletaService.cambiarEstado(b.id(), EstadoBoleta.ENVIADA))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("Flujo de estados: PAGADA → ENVIADA → ENTREGADA; una boleta enviada no se puede anular ni eliminar")
    void flujoDeEstados() {
        BoletaResponse b = boletaService.crear(compra(new BoletaRequest.Item(tomate.getId(), 1)), "cliente@gmail.com");
        boletaService.cambiarEstado(b.id(), EstadoBoleta.ENVIADA);
        assertThatThrownBy(() -> boletaService.cambiarEstado(b.id(), EstadoBoleta.ANULADA))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("solo se anulan boletas PAGADAS");
        assertThatThrownBy(() -> boletaService.eliminar(b.id()))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("Solo se pueden eliminar boletas ANULADAS");
        assertThat(boletaService.cambiarEstado(b.id(), EstadoBoleta.ENTREGADA).estado()).isEqualTo(EstadoBoleta.ENTREGADA);
        assertThat(stock(tomate.getId())).isEqualTo(44);
    }

    @Test
    @DisplayName("No se elimina una categoría con productos ni se repiten nombres")
    void reglasCategoria() {
        assertThatThrownBy(() -> categoriaService.eliminar(semillas.getId()))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("2 producto(s)");
        assertThatThrownBy(() -> categoriaService.crear(new CategoriaRequest("semillas")))
                .isInstanceOf(ReglaNegocioException.class);
        categoriaService.eliminar(herramientas.getId());
        assertThat(categoriaRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("El precio de oferta debe ser menor al normal y no se borra un producto con ventas")
    void reglasProducto() {
        assertThatThrownBy(() -> productoService.crear(new ProductoRequest("HE100", "Pala", "", 3000, 5, null, true, 3500, null, herramientas.getId())))
                .isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> productoService.crear(new ProductoRequest("HE100", "Pala", "", 3000, 5, null, false, null, null, 999L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
        // Producto gratis (precio 0) permitido; el stock crítico propio define la alerta
        var gratis = productoService.crear(new ProductoRequest("he101", "Muestra gratis", "", 0, 10, 10, false, null, null, herramientas.getId()));
        assertThat(gratis.getCodigo()).isEqualTo("HE101");

        boletaService.crear(compra(new BoletaRequest.Item(tomate.getId(), 1)), "cliente@gmail.com");
        assertThatThrownBy(() -> productoService.eliminar(tomate.getId()))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("ventas registradas");
        assertThat(productoService.stockCritico()).extracting("nombre").containsExactly("Humus de Lombriz", "Muestra gratis");
    }

    @Test
    @DisplayName("Usuarios: el admin no se elimina a sí mismo, crea vendedores, no repite correo/RUN y no borra clientes con compras")
    void reglasUsuario() {
        assertThatThrownBy(() -> usuarioService.eliminar(admin.getId(), "admin@duoc.cl"))
                .isInstanceOf(ReglaNegocioException.class);
        var nuevo = usuarioService.crear(new UsuarioRequest("19011029K", "Luis", "Pérez", "luis@duoc.cl", "clave123", null,
                Rol.VENDEDOR, "Región de Ñuble", "Chillán", "Calle 1"));
        assertThat(nuevo.rol()).isEqualTo(Rol.VENDEDOR);
        assertThatThrownBy(() -> usuarioService.crear(new UsuarioRequest("123456785", "Otro", "X", "luis@duoc.cl", "clave123", null,
                Rol.CLIENTE, "Región de Ñuble", "Chillán", "Calle 1")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("correo");
        assertThatThrownBy(() -> usuarioService.crear(new UsuarioRequest("19011029K", "Otro", "X", "otro@duoc.cl", "clave123", null,
                Rol.CLIENTE, "Región de Ñuble", "Chillán", "Calle 1")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("RUN");
        assertThatThrownBy(() -> usuarioService.crear(new UsuarioRequest("123456785", "Otro", "X", "otro@duoc.cl", "clavedemasiadolarga", null,
                Rol.CLIENTE, "Región de Ñuble", "Chillán", "Calle 1")))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("entre 4 y 10");

        boletaService.crear(compra(new BoletaRequest.Item(tomate.getId(), 1)), "cliente@gmail.com");
        assertThatThrownBy(() -> usuarioService.eliminar(cliente.getId(), "admin@duoc.cl"))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("compra(s) registrada(s)");
        usuarioService.eliminar(nuevo.id(), "admin@duoc.cl");
        assertThat(usuarioRepository.findById(nuevo.id())).isEmpty();
    }

    @Test
    @DisplayName("Validación del RUN (módulo 11) y de la clave JWT al arrancar")
    void validacionesDeSeguridad() {
        assertThat(RunValidator.esValido("19011029K")).isTrue();
        assertThat(RunValidator.esValido("111111111")).isTrue();
        assertThat(RunValidator.esValido("190110292")).isFalse();
        assertThat(RunValidator.esValido("19.011.029-K")).isFalse();
        assertThat(RunValidator.esValido("12345")).isFalse();
        assertThatThrownBy(() -> new JwtService("", 60, 7)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService("Y2xhdmVjb3J0YQ==", 60, 7)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("al menos 32 bytes");
    }
}
