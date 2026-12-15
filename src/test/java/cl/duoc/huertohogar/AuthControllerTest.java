package cl.duoc.huertohogar;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Autenticación con JWT")
class AuthControllerTest extends BaseTest {

    private String cuerpo(Object o) throws Exception {
        return json.writeValueAsString(o);
    }

    private Map<String, Object> registro(String run, String correo, String password) {
        Map<String, Object> m = new HashMap<>();
        m.put("run", run);
        m.put("nombre", "Ana");
        m.put("apellido", "Rojas Díaz");
        m.put("correo", correo);
        m.put("password", password);
        m.put("region", "Región de Valparaíso");
        m.put("comuna", "Valparaíso");
        m.put("direccion", "Av. Brasil 100");
        return m;
    }

    private JsonNode login(String correo, String clave) throws Exception {
        String r = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("correo", correo, "password", clave))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(r);
    }

    @Test
    @DisplayName("Login correcto entrega token de acceso, refresh token y el rol del usuario (sin contraseña)")
    void loginCorrecto() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("correo", "ADMIN@duoc.cl", "password", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario.rol").value("ADMIN"))
                .andExpect(jsonPath("$.usuario.run").value("111111111"))
                .andExpect(jsonPath("$.usuario.password").doesNotExist());
    }

    @Test
    @DisplayName("Login: contraseña incorrecta 401; dominio de correo no permitido o clave fuera de 4-10 caracteres 400")
    void loginIncorrecto() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("correo", "admin@duoc.cl", "password", "mala1"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("correo", "admin@hotmail.com", "password", "clavemuylarga1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.length()").value(2));
    }

    @Test
    @DisplayName("El registro crea una cuenta CLIENTE con la contraseña cifrada y sus datos de despacho")
    void registroCreaCliente() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(registro("19011029K", "Ana@Duoc.cl", "secreto1"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.correo").value("ana@duoc.cl"))
                .andExpect(jsonPath("$.usuario.comuna").value("Valparaíso"));
        String guardada = usuarioRepository.findByCorreoIgnoreCase("ana@duoc.cl").orElseThrow().getPassword();
        assertThat(guardada).isNotEqualTo("secreto1").startsWith("$2");
    }

    @Test
    @DisplayName("El registro rechaza correo o RUN repetidos (409) y datos inválidos: RUN, dominio, largos (400)")
    void registroInvalido() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(registro("19011029K", "admin@duoc.cl", "secreto1"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(registro("111111111", "otra@gmail.com", "secreto1"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ese RUN ya está registrado"));
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(registro("190110292", "ana@yahoo.com", "123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.length()").value(3));
    }

    @Test
    @DisplayName("Rotación: el refresh entrega tokens nuevos y el refresh usado ya no sirve (401); un token de acceso no sirve como refresh")
    void renovarTokenConRotacion() throws Exception {
        JsonNode sesion = login("cliente@gmail.com", "cliente123");
        String refreshViejo = sesion.get("refreshToken").asText();

        String r = mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("refreshToken", refreshViejo))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String refreshNuevo = json.readTree(r).get("refreshToken").asText();
        assertThat(refreshNuevo).isNotEqualTo(refreshViejo);

        // Reutilizar el refresh anterior: se rechaza y se revoca la sesión completa
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("refreshToken", refreshViejo))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("refreshToken", refreshNuevo))))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("refreshToken", sesion.get("token").asText()))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Cerrar sesión revoca el refresh token")
    void logoutRevocaRefresh() throws Exception {
        JsonNode sesion = login("vendedor@duoc.cl", "vende123");
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + sesion.get("token").asText()))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(Map.of("refreshToken", sesion.get("refreshToken").asText()))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("/auth/me devuelve el usuario del token; sin token o con token alterado responde 401")
    void usuarioActual() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(vendedor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("vendedor@duoc.cl"));
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        // Token alterado: se cambia el contenido (payload) sin volver a firmarlo
        String[] partes = bearer(vendedor).substring(7).split("\\.");
        String payloadFalso = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin@duoc.cl\",\"rol\":\"ADMIN\",\"tipo\":\"access\"}".getBytes());
        String alterado = partes[0] + "." + payloadFalso + "." + partes[2];
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + alterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Token inválido"));
    }
}
