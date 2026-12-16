package com.mercagestion.repository;

import com.mercagestion.entity.Deuda;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeudaRepository extends JpaRepository<Deuda, Long> {
}
