package cl.duoc.huertohogar.repository;

import cl.duoc.huertohogar.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findByCategoriaId(Long categoriaId);
    long countByCategoriaId(Long categoriaId);
    Optional<Producto> findByCodigoIgnoreCase(String codigo);

    /** Productos cuyo stock es igual o menor a su stock crítico (5 si el producto no define uno). */
    @Query("select p from Producto p where p.stock <= coalesce(p.stockCritico, 5) order by p.stock asc")
    List<Producto> findStockCritico();
}
