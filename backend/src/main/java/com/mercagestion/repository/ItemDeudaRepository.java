package com.mercagestion.repository;

import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.TipoPropietario;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemDeudaRepository extends JpaRepository<ItemDeuda, Long> {

    @Query("select i from ItemDeuda i join fetch i.deuda d join fetch d.puesto p "
            + "left join fetch p.socio join fetch i.motivoCobro where i.id in :ids")
    List<ItemDeuda> buscarConDetalle(@Param("ids") Collection<Long> ids);

    @Query("select i from ItemDeuda i join fetch i.deuda d join fetch d.puesto p "
            + "join fetch i.motivoCobro m where p.socio.id = :socioId "
            + "order by d.fechaEmision desc, p.codigo asc, i.id asc")
    List<ItemDeuda> estadoCuentaSocio(@Param("socioId") Long socioId);

    @Query("select i from ItemDeuda i join fetch i.deuda d join fetch d.puesto p "
            + "join fetch i.motivoCobro m where p.tipoPropietario = :tipo "
            + "order by d.fechaEmision desc, p.codigo asc, i.id asc")
    List<ItemDeuda> estadoCuentaPorTipo(@Param("tipo") TipoPropietario tipo);

    @Query("select i from ItemDeuda i join fetch i.deuda d join fetch d.puesto p "
            + "left join fetch p.socio join fetch i.motivoCobro m where i.estado = :estado "
            + "order by d.fechaEmision asc, i.id asc")
    List<ItemDeuda> listarPorEstado(@Param("estado") EstadoItem estado);

    @Query("select i from ItemDeuda i join fetch i.deuda d join fetch d.puesto p "
            + "join fetch p.socio s join fetch i.motivoCobro m where i.estado = :estado and s.id = :socioId "
            + "order by d.fechaEmision asc, i.id asc")
    List<ItemDeuda> listarPorEstadoYSocio(@Param("estado") EstadoItem estado, @Param("socioId") Long socioId);
}
