package com.mercagestion.config;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RutasSpaConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        List.of("/", "/login", "/socios", "/puestos", "/motivos", "/usuarios", "/deudas", "/cuentas", "/pagos", "/reportes")
                .forEach(ruta -> registry.addViewController(ruta).setViewName("forward:/index.html"));
    }
}
