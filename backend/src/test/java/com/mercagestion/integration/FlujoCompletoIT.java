package com.mercagestion.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mercagestion.entity.Rol;
import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.NombreRol;
import com.mercagestion.repository.RolRepository;
import com.mercagestion.repository.UsuarioRepository;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestConstructor;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class FlujoCompletoIT {

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    FlujoCompletoIT(MockMvc mockMvc,
            ObjectMapper objectMapper,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @BeforeEach
    void crearElCajero() {
        if (!usuarioRepository.existsByUsername("cajero")) {
            Rol rol = rolRepository.findByNombre(NombreRol.CAJERO).orElseThrow();
            usuarioRepository.save(Usuario.builder().username("cajero").passwordHash(passwordEncoder.encode("cajero12345"))
                    .nombreCompleto("Cajero de turno").activo(true).rol(rol).build());
        }
    }

    @Test
    void sinTokenLaApiResponde401() throws Exception {
        mockMvc.perform(get("/api/socios")).andExpect(status().isUnauthorized());
    }

    @Test
    void elInicioDeSesionDevuelveElTokenYElRol() throws Exception {
        JsonNode respuesta = enviar(post("/api/auth/login"), null,
                "{\"username\":\"admin\",\"password\":\"admin12345\"}", status().isOk());
        assertTrue(respuesta.get("token").asText().length() > 20);
        assertEquals("ADMINISTRADOR", respuesta.get("rol").asText());
    }

    @Test
    void unaContrasenaIncorrectaResponde401() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elCajeroNoPuedeRegistrarSocios() throws Exception {
        String token = iniciarSesion("cajero", "cajero12345");
        enviar(post("/api/socios"), token,
                "{\"dni\":\"87654321\",\"nombres\":\"Ana\",\"apellidos\":\"Cajera\"}", status().isForbidden());
        enviar(get("/api/socios"), token, null, status().isOk());
    }

    @Test
    void recorridoCompletoDeCobranza() throws Exception {
        String admin = iniciarSesion("admin", "admin12345");
        String cajero = iniciarSesion("cajero", "cajero12345");

        long motivoId = enviar(post("/api/motivos-cobro"), admin, "{\"nombre\":\"Cuota ordinaria\"}", status().isCreated())
                .get("id").asLong();
        String socioJson = "{\"dni\":\"40125874\",\"nombres\":\"Rosa\",\"apellidos\":\"Quispe\"}";
        long socioId = enviar(post("/api/socios"), admin, socioJson, status().isCreated()).get("id").asLong();
        enviar(post("/api/socios"), admin, socioJson, status().isConflict());

        JsonNode puesto = enviar(post("/api/puestos"), admin,
                "{\"sector\":\"Abarrotes\",\"tipoPropietario\":\"SOCIO\",\"socioId\":" + socioId + "}", status().isCreated());
        assertEquals("A-001", puesto.get("codigo").asText());
        enviar(post("/api/puestos"), admin, "{\"sector\":\"Frutas\",\"tipoPropietario\":\"SOCIO\"}", status().isBadRequest());

        JsonNode deuda = enviar(post("/api/deudas"), admin, "{\"puestoId\":" + puesto.get("id").asLong()
                + ",\"items\":[{\"motivoCobroId\":" + motivoId + ",\"importe\":30},{\"motivoCobroId\":" + motivoId
                + ",\"descripcion\":\"Extra\",\"importe\":12.50}]}", status().isCreated());
        assertEquals(2, deuda.get("totalItems").asInt());

        JsonNode cuenta = enviar(get("/api/socios/" + socioId + "/deudas"), cajero, null, status().isOk());
        assertEquals(42.5, cuenta.get("totalPendiente").asDouble(), 0.001);
        long primero = cuenta.get("items").get(0).get("id").asLong();
        long segundo = cuenta.get("items").get(1).get("id").asLong();

        JsonNode cajaAntes = enviar(get("/api/reportes/caja-diario"), cajero, null, status().isOk());
        String pagoJson = "{\"itemIds\":[" + primero + "," + segundo + "],\"medioPago\":\"EFECTIVO\"}";
        JsonNode pago = enviar(post("/api/pagos"), cajero, pagoJson, status().isCreated());
        assertEquals(42.5, pago.get("total").asDouble(), 0.001);
        enviar(post("/api/pagos"), cajero, pagoJson, status().isConflict());
        enviar(patch("/api/items-deuda/" + primero + "/anular"), admin, null, status().isConflict());

        JsonNode caja = enviar(get("/api/reportes/caja-diario"), cajero, null, status().isOk());
        assertEquals(cajaAntes.get("cantidadPagos").asInt() + 1, caja.get("cantidadPagos").asInt());
        assertEquals(cajaAntes.get("totalGeneral").asDouble() + 42.5, caja.get("totalGeneral").asDouble(), 0.001);
        JsonNode pendientes = enviar(get("/api/reportes/deudas-por-socio?socioId=" + socioId), cajero, null, status().isOk());
        assertEquals(0, pendientes.get("cantidadItems").asInt());

        byte[] pdf = mockMvc.perform(get("/api/reportes/caja-diario/exportar?formato=pdf")
                        .header("Authorization", "Bearer " + cajero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertEquals("%PDF", new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
        byte[] excel = mockMvc.perform(get("/api/reportes/deudas-por-socio/exportar?formato=excel")
                        .header("Authorization", "Bearer " + cajero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertEquals("PK", new String(excel, 0, 2, java.nio.charset.StandardCharsets.US_ASCII));
    }

    @Test
    void dosCajerosPagandoElMismoItemSoloRegistranUnPago() throws Exception {
        String admin = iniciarSesion("admin", "admin12345");
        String cajero = iniciarSesion("cajero", "cajero12345");
        long motivoId = enviar(post("/api/motivos-cobro"), admin, "{\"nombre\":\"Vigilancia\"}", status().isCreated())
                .get("id").asLong();
        long socioId = enviar(post("/api/socios"), admin,
                "{\"dni\":\"40999111\",\"nombres\":\"Julio\",\"apellidos\":\"Mamani\"}", status().isCreated()).get("id").asLong();
        long puestoId = enviar(post("/api/puestos"), admin,
                "{\"sector\":\"Pescados\",\"tipoPropietario\":\"SOCIO\",\"socioId\":" + socioId + "}", status().isCreated())
                .get("id").asLong();
        enviar(post("/api/deudas"), admin, "{\"puestoId\":" + puestoId + ",\"items\":[{\"motivoCobroId\":" + motivoId
                + ",\"importe\":20}]}", status().isCreated());
        long itemId = enviar(get("/api/socios/" + socioId + "/deudas"), cajero, null, status().isOk())
                .get("items").get(0).get("id").asLong();

        String pagoJson = "{\"itemIds\":[" + itemId + "],\"medioPago\":\"EFECTIVO\"}";
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        Callable<Integer> pagar = () -> {
            salida.await();
            return mockMvc.perform(post("/api/pagos").header("Authorization", "Bearer " + cajero)
                            .contentType(MediaType.APPLICATION_JSON).content(pagoJson))
                    .andReturn().getResponse().getStatus();
        };
        Future<Integer> primerCajero = hilos.submit(pagar);
        Future<Integer> segundoCajero = hilos.submit(pagar);
        salida.countDown();
        List<Integer> estados = List.of(primerCajero.get(30, TimeUnit.SECONDS), segundoCajero.get(30, TimeUnit.SECONDS))
                .stream().sorted().toList();
        hilos.shutdown();

        assertEquals(List.of(201, 409), estados);
    }

    private String iniciarSesion(String usuario, String clave) throws Exception {
        JsonNode respuesta = enviar(post("/api/auth/login"), null,
                "{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}", status().isOk());
        return respuesta.get("token").asText();
    }

    private JsonNode enviar(MockHttpServletRequestBuilder peticion, String token, String json, ResultMatcher estado)
            throws Exception {
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        String cuerpo = mockMvc.perform(peticion).andExpect(estado).andReturn().getResponse().getContentAsString();
        return cuerpo.startsWith("{") || cuerpo.startsWith("[") ? objectMapper.readTree(cuerpo) : objectMapper.nullNode();
    }
}
