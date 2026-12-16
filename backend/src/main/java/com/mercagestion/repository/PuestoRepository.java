package com.mercagestion.repository;

import com.mercagestion.entity.Puesto;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PuestoRepository extends JpaRepository<Puesto, Long> {

    boolean existsByCodigo(String codigo);

    @Query("select p from Puesto p left join fetch p.socio where p.estado = :estado order by p.codigo")
    List<Puesto> listarPorEstado(@Param("estado") Estado estado);

    @Query("select p.codigo from Puesto p where p.codigo like :patron")
    List<String> codigosConPrefijo(@Param("patron") String patron);

    @Query("select p.socio.id as socioId, count(p) as total from Puesto p "
            + "where p.socio.id in :ids group by p.socio.id")
    List<ConteoPuestos> contarPorSocios(@Param("ids") Collection<Long> ids);

    @Query(value = "select p from Puesto p left join fetch p.socio s "
            + "where (:socioId = 0L or s.id = :socioId) "
            + "and (:filtrarTipo = false or p.tipoPropietario = :tipo) "
            + "and (:filtrarEstado = false or p.estado = :estado) "
            + "and (lower(p.codigo) like :patron or lower(coalesce(p.sector, '')) like :patron "
            + "or lower(coalesce(p.rubro, '')) like :patron or lower(coalesce(s.nombres, '')) like :patron "
            + "or lower(coalesce(s.apellidos, '')) like :patron or coalesce(s.dni, '') like :patron)",
            countQuery = "select count(p) from Puesto p left join p.socio s "
            + "where (:socioId = 0L or s.id = :socioId) "
            + "and (:filtrarTipo = false or p.tipoPropietario = :tipo) "
            + "and (:filtrarEstado = false or p.estado = :estado) "
            + "and (lower(p.codigo) like :patron or lower(coalesce(p.sector, '')) like :patron "
            + "or lower(coalesce(p.rubro, '')) like :patron or lower(coalesce(s.nombres, '')) like :patron "
            + "or lower(coalesce(s.apellidos, '')) like :patron or coalesce(s.dni, '') like :patron)")
    Page<Puesto> buscar(@Param("patron") String patron,
                        @Param("socioId") Long socioId,
                        @Param("filtrarTipo") boolean filtrarTipo,
                        @Param("tipo") TipoPropietario tipo,
                        @Param("filtrarEstado") boolean filtrarEstado,
                        @Param("estado") Estado estado,
                        Pageable pageable);
}
