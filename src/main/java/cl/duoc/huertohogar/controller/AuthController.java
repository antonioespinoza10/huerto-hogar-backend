package cl.duoc.huertohogar.controller;

import cl.duoc.huertohogar.dto.*;
import cl.duoc.huertohogar.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Login, registro, renovación con rotación del refresh token y cierre de sesión (JWT)")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida correo (@duoc.cl, @profesor.duoc.cl o @gmail.com) y contraseña (4 a 10 caracteres) "
            + "contra la contraseña cifrada con BCrypt. Devuelve un token de acceso (60 min) y un refresh token (7 días).")
    @ApiResponse(responseCode = "200", description = "Credenciales correctas")
    @ApiResponse(responseCode = "400", description = "Formato de correo o contraseña inválido")
    @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear cuenta de cliente", description = "Registra un usuario con rol CLIENTE (RUN válido, correo permitido, "
            + "región, comuna y dirección) e inicia su sesión.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "El correo o el RUN ya están registrados")
    public AuthResponse registrar(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar token (rotación)", description = "Con el refresh token vigente entrega un token de acceso nuevo "
            + "y un refresh token nuevo. El refresh usado queda invalidado: si se reutiliza, se revoca la sesión.")
    @ApiResponse(responseCode = "200", description = "Tokens renovados")
    @ApiResponse(responseCode = "401", description = "Refresh token inválido, expirado, ya utilizado o revocado")
    public AuthResponse renovar(@Valid @RequestBody RefreshRequest req) {
        return authService.renovar(req);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cerrar sesión", description = "Revoca el refresh token vigente del usuario.")
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    public void logout(Authentication auth) {
        authService.cerrarSesion(auth.getName());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Usuario actual", description = "Devuelve los datos del usuario dueño del token.")
    @ApiResponse(responseCode = "200", description = "Usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido")
    public UsuarioResponse yo(Authentication auth) {
        return authService.usuarioActual(auth.getName());
    }
}
