package com.mercagestion.entity;

import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "puesto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Puesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo", nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(name = "sector", length = 40)
    private String sector;

    @Column(name = "rubro", length = 60)
    private String rubro;

    @Column(name = "area_m2", precision = 6, scale = 2)
    private BigDecimal areaM2;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 12, columnDefinition = "varchar(12)")
    @Builder.Default
    private Estado estado = Estado.ACTIVO;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_propietario", nullable = false, length = 12, columnDefinition = "varchar(12)")
    private TipoPropietario tipoPropietario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "socio_id")
    private Socio socio;
}
