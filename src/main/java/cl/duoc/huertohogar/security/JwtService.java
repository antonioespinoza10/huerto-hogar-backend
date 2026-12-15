package cl.duoc.huertohogar.security;

import cl.duoc.huertohogar.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Genera y valida los tokens JWT.
 * - Token de acceso: dura poco (por defecto 60 min) y se envía en cada solicitud.
 * - Token de renovación (refresh): dura más (por defecto 7 días), solo sirve para pedir tokens nuevos
 *   y lleva un identificador único (jti) que el servidor guarda para poder rotarlo y revocarlo.
 * Ambos van firmados con HS256. La clave secreta NO tiene valor por defecto: se lee de la variable
 * de entorno JWT_SECRET (archivo .env) y la aplicación no arranca si falta o es corta.
 */
@Service
public class JwtService {

    public static final String TIPO_ACCESO = "access";
    public static final String TIPO_REFRESH = "refresh";
    /** HS256 exige una clave de al menos 256 bits (32 bytes). */
    public static final int BYTES_MINIMOS = 32;

    private final SecretKey clave;
    private final Duration duracionAcceso;
    private final Duration duracionRefresh;

    public JwtService(@Value("${app.jwt.secret}") String secretoBase64,
                      @Value("${app.jwt.expiracion-minutos:60}") long minutosAcceso,
                      @Value("${app.jwt.refresh-dias:7}") long diasRefresh) {
        this.clave = crearClave(secretoBase64);
        this.duracionAcceso = Duration.ofMinutes(minutosAcceso);
        this.duracionRefresh = Duration.ofDays(diasRefresh);
    }

    /** Convierte la clave Base64 en una llave HMAC; si falta o es corta detiene el arranque con un mensaje claro. */
    static SecretKey crearClave(String secretoBase64) {
        if (secretoBase64 == null || secretoBase64.isBlank()) {
            throw new IllegalStateException("Falta la variable JWT_SECRET. Copia .env.example como .env y genera una clave con: openssl rand -base64 32");
        }
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(secretoBase64.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET debe estar en Base64 (genera una con: openssl rand -base64 32)");
        }
        if (bytes.length < BYTES_MINIMOS) {
            throw new IllegalStateException("JWT_SECRET es muy corta: debe tener al menos 32 bytes (openssl rand -base64 32)");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String generarTokenAcceso(Usuario usuario) {
        return generar(usuario, TIPO_ACCESO, duracionAcceso, null);
    }

    /** El refresh lleva el jti que se guarda en el usuario: solo el último emitido es válido. */
    public String generarTokenRefresh(Usuario usuario, String jti) {
        return generar(usuario, TIPO_REFRESH, duracionRefresh, jti);
    }

    public long segundosAcceso() {
        return duracionAcceso.toSeconds();
    }

    private String generar(Usuario usuario, String tipo, Duration duracion, String jti) {
        Instant ahora = Instant.now();
        var builder = Jwts.builder()
                .subject(usuario.getCorreo())          // sub: a quién pertenece
                .claim("rol", usuario.getRol().name()) // rol: ADMIN, VENDEDOR o CLIENTE
                .claim("nombre", usuario.getNombre())
                .claim("tipo", tipo)                   // access o refresh
                .issuedAt(Date.from(ahora))            // iat: cuándo se emitió
                .expiration(Date.from(ahora.plus(duracion))); // exp: cuándo vence
        if (jti != null) {
            builder.id(jti);                           // jti: identificador del refresh
        }
        return builder.signWith(clave).compact();
    }

    /** Verifica firma y vencimiento. Lanza JwtException si el token no es válido. */
    public Claims validar(String token) throws JwtException {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }

    /** Devuelve los claims si el token es válido y del tipo pedido; si no, lanza JwtException. */
    public Claims claimsDe(String token, String tipoEsperado) {
        Claims claims = validar(token);
        if (!tipoEsperado.equals(claims.get("tipo", String.class))) {
            throw new JwtException("Tipo de token incorrecto");
        }
        return claims;
    }

    /** Devuelve el correo si el token es válido y del tipo pedido; si no, lanza JwtException. */
    public String correoDe(String token, String tipoEsperado) {
        return claimsDe(token, tipoEsperado).getSubject();
    }
}
