package cl.duoc.huertohogar.config;

import cl.duoc.huertohogar.model.*;
import cl.duoc.huertohogar.repository.CategoriaRepository;
import cl.duoc.huertohogar.repository.ProductoRepository;
import cl.duoc.huertohogar.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/** Carga cuentas de prueba (una por rol) y un catálogo de ejemplo la primera vez que se inicia la aplicación. */
@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final PasswordEncoder encoder;

    public DataInitializer(UsuarioRepository usuarios, CategoriaRepository categorias,
                           ProductoRepository productos, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.productos = productos;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // Cuentas de prueba (una por rol). Se crean si su correo no existe, así no se duplican al reiniciar.
        crearUsuario("111111111", "Admin", "Huerto Hogar", "admin@duoc.cl", "admin123", Rol.ADMIN,
                "Región Metropolitana de Santiago", "Santiago", "Av. Libertador Bernardo O'Higgins 1234");
        crearUsuario("222222222", "Valentina", "Soto Muñoz", "vendedor@duoc.cl", "vende123", Rol.VENDEDOR,
                "Región de Valparaíso", "Viña del Mar", "Calle Valparaíso 567");
        crearUsuario("333333333", "Pedro", "Hacker Díaz", "cliente@gmail.com", "cliente123", Rol.CLIENTE,
                "Región del Biobío", "Concepción", "Av. Paicaví 890, depto 31");

        if (categorias.count() == 0) {
            Map<String, Categoria> cat = new HashMap<>();
            for (String nombre : new String[]{"Semillas", "Sustratos", "Herramientas", "Fertilizantes"}) {
                cat.put(nombre, categorias.save(new Categoria(nombre)));
            }
            crear("SE001", "Semillas de Tomate Limachino", "Semillas", 2500, 45, 10, true, 1990,
                    "https://images.unsplash.com/photo-1592841200221-a6898f307baa?auto=format&fit=crop&w=400&q=80",
                    "Semillas orgánicas de alta germinación.", cat);
            crear("SU001", "Kit Sustrato Orgánico 10L", "Sustratos", 8990, 12, 5, false, null,
                    "https://images.unsplash.com/photo-1416879595882-3373a0480b5b?auto=format&fit=crop&w=400&q=80",
                    "Mezcla nutritiva ideal para maceteros.", cat);
            crear("HE001", "Macetero Cerámica Biodegradable", "Herramientas", 4500, 4, 5, true, 3490,
                    "https://images.unsplash.com/photo-1485955900006-10f4d324d411?auto=format&fit=crop&w=400&q=80",
                    "Ecológico y resistente a la intemperie.", cat);
            crear("FE001", "Fertilizante Humus de Lombriz 5kg", "Fertilizantes", 6200, 2, 3, true, 4990,
                    "https://images.unsplash.com/photo-1585320806297-9794b3e4eeae?auto=format&fit=crop&w=400&q=80",
                    "Aporte de nitrógeno natural para tus plantas.", cat);
            crear("SE002", "Semillas de Albahaca Silvestre", "Semillas", 1800, 30, 8, false, null,
                    "https://images.unsplash.com/photo-1618160702438-9b02ab6515c9?auto=format&fit=crop&w=400&q=80",
                    "Aromática y fácil de cultivar en casa.", cat);
            log.info("Categorías y productos de ejemplo creados");
        }

        // Bases creadas con versiones anteriores: se completa el código de los productos que no lo tienen.
        productos.findAll().stream().filter(p -> p.getCodigo() == null).forEach(p -> {
            p.setCodigo(String.format("P%03d", p.getId()));
            productos.save(p);
        });
    }

    private void crearUsuario(String run, String nombre, String apellido, String correo, String clave, Rol rol,
                              String region, String comuna, String direccion) {
        if (usuarios.existsByCorreoIgnoreCase(correo) || usuarios.existsByRunIgnoreCase(run)) {
            return;
        }
        Usuario u = new Usuario(nombre, apellido, correo, encoder.encode(clave), rol);
        u.setRun(run);
        u.setRegion(region);
        u.setComuna(comuna);
        u.setDireccion(direccion);
        usuarios.save(u);
        log.info("Usuario de prueba creado: {} ({})", correo, rol);
    }

    private void crear(String codigo, String nombre, String categoria, int precio, int stock, int stockCritico,
                       boolean oferta, Integer precioOferta, String imagen, String descripcion, Map<String, Categoria> cat) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setStockCritico(stockCritico);
        p.setNombre(nombre);
        p.setCategoria(cat.get(categoria));
        p.setPrecio(precio);
        p.setStock(stock);
        p.setOferta(oferta);
        p.setPrecioOferta(precioOferta);
        p.setImagen(imagen);
        p.setDescripcion(descripcion);
        productos.save(p);
    }
}
