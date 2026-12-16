package com.mercagestion.service;

import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Rol;
import com.mercagestion.entity.Socio;
import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.EstadoItem;
import com.mercagestion.enums.NombreRol;
import com.mercagestion.enums.TipoPropietario;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

final class Datos {

    static final Clock RELOJ = Clock.fixed(Instant.parse("2026-03-10T15:00:00Z"), ZoneId.of("America/Lima"));

    private Datos() {
    }

    static Usuario administrador() {
        return Usuario.builder().id(1L).username("admin").passwordHash("hash").nombreCompleto("Administrador del sistema")
                .rol(Rol.builder().id(1L).nombre(NombreRol.ADMINISTRADOR).build()).build();
    }

    static Usuario cajero() {
        return Usuario.builder().id(2L).username("cajero").passwordHash("hash").nombreCompleto("Cajero de turno")
                .rol(Rol.builder().id(2L).nombre(NombreRol.CAJERO).build()).build();
    }

    static Socio socio(long id, String dni, String nombres, String apellidos) {
        return Socio.builder().id(id).dni(dni).nombres(nombres).apellidos(apellidos).estado(Estado.ACTIVO)
                .fechaRegistro(LocalDateTime.of(2026, 1, 5, 9, 0)).build();
    }

    static Puesto puestoDeSocio(long id, String codigo, String sector, Socio socio) {
        return Puesto.builder().id(id).codigo(codigo).sector(sector).estado(Estado.ACTIVO)
                .tipoPropietario(TipoPropietario.SOCIO).socio(socio).build();
    }

    static Puesto puestoDeAsociacion(long id, String codigo, String sector) {
        return Puesto.builder().id(id).codigo(codigo).sector(sector).estado(Estado.ACTIVO)
                .tipoPropietario(TipoPropietario.ASOCIACION).build();
    }

    static MotivoCobro motivo(long id, String nombre) {
        return MotivoCobro.builder().id(id).nombre(nombre).activo(true).build();
    }

    static ItemDeuda item(long id, Puesto puesto, MotivoCobro motivo, String importe, EstadoItem estado) {
        Deuda deuda = Deuda.builder().id(id).puesto(puesto).fechaEmision(LocalDate.of(2026, 3, 1)).usuario(administrador()).build();
        ItemDeuda item = ItemDeuda.builder().id(id).deuda(deuda).motivoCobro(motivo)
                .importe(new BigDecimal(importe)).estado(estado).build();
        deuda.getItems().add(item);
        return item;
    }
}
