package com.mercagestion.security;

public final class Roles {

    public static final String ADMIN = "hasRole('ADMINISTRADOR')";
    public static final String ADMIN_O_CAJERO = "hasAnyRole('ADMINISTRADOR', 'CAJERO')";

    private Roles() {
    }
}
