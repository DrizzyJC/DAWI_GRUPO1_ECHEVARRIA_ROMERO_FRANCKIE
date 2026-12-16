package com.mercagestion.repository;

import com.mercagestion.entity.MotivoCobro;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MotivoCobroRepository extends JpaRepository<MotivoCobro, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<MotivoCobro> findAllByOrderByNombreAsc();

    List<MotivoCobro> findByActivoTrueOrderByNombreAsc();
}
