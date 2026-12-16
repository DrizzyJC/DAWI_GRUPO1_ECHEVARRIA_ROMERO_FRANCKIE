package com.mercagestion.repository;

import com.mercagestion.entity.Rol;
import com.mercagestion.enums.NombreRol;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(NombreRol nombre);
}
