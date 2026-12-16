package com.mercagestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pago_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pago_id", nullable = false)
    private Pago pago;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_deuda_id", nullable = false, unique = true)
    private ItemDeuda itemDeuda;

    @Column(name = "importe_pagado", nullable = false, precision = 10, scale = 2)
    private BigDecimal importePagado;
}
