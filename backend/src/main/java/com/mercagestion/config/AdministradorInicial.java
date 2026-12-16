package com.mercagestion.config;

import com.mercagestion.entity.Rol;
import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.NombreRol;
import com.mercagestion.repository.RolRepository;
import com.mercagestion.repository.UsuarioRepository;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AdministradorInicial implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdministradorInicial(RolRepository rolRepository,
                                UsuarioRepository usuarioRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.admin.username}") String username,
                                @Value("${app.admin.password}") String password) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        for (NombreRol nombre : NombreRol.values()) {
            if (rolRepository.findByNombre(nombre).isEmpty()) {
                rolRepository.save(Rol.builder().nombre(nombre).build());
            }
        }
        if (usuarioRepository.count() > 0) {
            return;
        }
        Rol administrador = rolRepository.findByNombre(NombreRol.ADMINISTRADOR)
                .orElseThrow(() -> new IllegalStateException("No existe el rol ADMINISTRADOR."));
        usuarioRepository.save(Usuario.builder()
                .username(username.trim().toLowerCase(Locale.ROOT))
                .passwordHash(passwordEncoder.encode(password))
                .nombreCompleto("Administrador del sistema")
                .activo(true)
                .rol(administrador)
                .build());
        log.warn("Se creó el usuario administrador inicial «{}». Cambie su contraseña después del primer ingreso.", username);
    }
}
