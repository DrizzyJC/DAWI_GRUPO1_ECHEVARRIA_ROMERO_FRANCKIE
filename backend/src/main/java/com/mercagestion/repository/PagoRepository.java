package com.mercagestion.repository;

import com.mercagestion.entity.Pago;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    @Query("select p from Pago p join fetch p.usuario left join fetch p.socio "
            + "where p.fechaHora >= :desde and p.fechaHora < :hasta order by p.fechaHora asc")
    List<Pago> listarEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("select linea.pago.id, count(linea.id) from PagoItem linea "
            + "where linea.pago.fechaHora >= :desde and linea.pago.fechaHora < :hasta group by linea.pago.id")
    List<Object[]> contarItemsPorPago(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("select linea.itemDeuda.id, linea.pago.id from PagoItem linea where linea.itemDeuda.id in :itemIds")
    List<Object[]> buscarPagosDeItems(@Param("itemIds") Collection<Long> itemIds);
}
