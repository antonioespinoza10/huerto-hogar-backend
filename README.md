# HuertoHogar Backend 🌱

API REST de la tienda **HuertoHogar**, proyecto de **DSY1104 (Desarrollo Fullstack II, sección 003D, Duoc UC)** — versión final para la **Evaluación Final Transversal**.
Backend en **Spring Boot** conectado a **MySQL**, con seguridad **JWT por roles** (generación, verificación y renovación con rotación) y documentación en **Swagger**.

Frontend React: https://github.com/samu189/huerto-hogar

## 👥 Equipo

- Samuel Berrios
- Antonio Espinoza
- Tomás González Llanos

## 🛠️ Tecnologías

| Área | Herramienta |
|---|---|
| Lenguaje | Java 17 |
| Framework | Spring Boot 3.3.5 (Web, Data JPA, Validation, Security) |
| Base de datos | MySQL 8 (Hibernate crea las tablas automáticamente) |
| Seguridad | Spring Security + JWT (JJWT 0.12.6), contraseñas con BCrypt |
| Documentación | springdoc-openapi 2.6.0 (Swagger UI) |
| Pruebas | JUnit 5 + MockMvc + H2 en modo MySQL |

## 🚀 Cómo ejecutar

Requisitos: **Java 17+** y **MySQL 8** encendido (también sirve XAMPP). Maven no es necesario: el proyecto trae el Maven Wrapper.

1. **Crea el archivo `.env`** (la clave JWT ya no está en el código):

   ```bash
   cp .env.example .env          # en Windows: copy .env.example .env
   openssl rand -base64 32       # pega el resultado en JWT_SECRET=
   ```

   En PowerShell también puedes generar la clave con
   `[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])`.
   Si tu MySQL usa otro puerto (XAMPP a veces usa 3307) o tiene contraseña, ajusta `DB_URL` y `DB_PASSWORD` en el mismo archivo.

2. **Inicia la API:**

   ```bash
   .\mvnw.cmd spring-boot:run      # Windows
   ./mvnw spring-boot:run          # macOS / Linux
   ```

   También puedes abrir la carpeta en IntelliJ y ejecutar `HuertoHogarApplication` (el archivo `.env` se lee desde la carpeta del proyecto).

- La base `huertohogar` se crea sola y se cargan las cuentas de prueba y un catálogo de ejemplo.
- API: http://localhost:8080/api/v1 · Swagger: http://localhost:8080/swagger-ui.html
- Si falta `JWT_SECRET` (o mide menos de 32 bytes), la aplicación **no arranca**: así nunca queda una clave por defecto que permita forjar tokens.

### Cuentas de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | admin@duoc.cl | admin123 |
| Vendedor | vendedor@duoc.cl | vende123 |
| Cliente | cliente@gmail.com | cliente123 |

### Variables de entorno (archivo `.env`)

| Variable | Obligatoria | Uso |
|---|---|---|
| `JWT_SECRET` | Sí | Clave Base64 de al menos 32 bytes para firmar los tokens |
| `DB_URL` | No (3306 por defecto) | URL JDBC de MySQL |
| `DB_USER` | No (`root`) | Usuario de MySQL |
| `DB_PASSWORD` | No (vacía) | Contraseña de MySQL |

## 🔐 Seguridad y roles

| Recurso | Visitante | Cliente | Vendedor | Admin |
|---|---|---|---|---|
| Ver productos y categorías | ✅ | ✅ | ✅ | ✅ |
| Comprar, ver sus compras y el detalle de su boleta | ❌ | ✅ | ✅ | ✅ |
| Ver todas las órdenes y el stock crítico | ❌ | ❌ | ✅ | ✅ |
| CRUD de productos, categorías y usuarios; cambiar estado o eliminar órdenes | ❌ | ❌ | ❌ | ✅ |

- `POST /api/v1/auth/login` → `token` (60 min) y `refreshToken` (7 días). Las rutas protegidas usan `Authorization: Bearer <token>`.
- `POST /api/v1/auth/refresh` **rota** el refresh token: entrega uno nuevo y el anterior deja de servir (se guarda su `jti` en el usuario). Si alguien reutiliza un refresh viejo, se revoca la sesión.
- `POST /api/v1/auth/logout` revoca el refresh token.
- El JWT contiene `sub` (correo), `rol`, `nombre`, `tipo` (access/refresh), `iat` y `exp`, firmado con HS256.

## 📚 Endpoints (v1)

| Recurso | Endpoints |
|---|---|
| Autenticación | `POST /auth/login`, `POST /auth/registro`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/me` |
| Productos | `GET /productos`, `GET /productos/{id}`, `GET /productos/stock-critico` (ADMIN, VENDEDOR), `POST`, `PUT /{id}`, `DELETE /{id}` |
| Categorías | `GET /categorias`, `GET /categorias/{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Usuarios | `GET /usuarios`, `GET /usuarios/{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Boletas | `POST /boletas`, `GET /boletas/mis-boletas`, `GET /boletas`, `GET /boletas/{id}`, `PUT /boletas/{id}/estado`, `DELETE /boletas/{id}` |

Crear responde **201**, actualizar **200** y eliminar **204**. Todos los errores responden el mismo JSON:
`{ fecha, estado, error, mensaje, detalles }` (400 datos inválidos, 401 sin sesión, 403 sin permiso, 404 no existe, 409 regla de negocio).

## 🗄️ Modelo de datos y reglas de negocio

`usuario` 1─N `boleta` 1─N `detalle_boleta` N─1 `producto` N─1 `categoria`. Script de las tablas: [`database/schema.sql`](database/schema.sql).

- Una compra valida stock, usa el precio vigente de la base (no el del navegador), calcula el total y descuenta el stock en una sola transacción.
- Flujo de estados: `PAGADA → ENVIADA → ENTREGADA`. Solo se **anula** una boleta PAGADA (devuelve el stock) y solo se **elimina** una ANULADA.
- No se elimina un producto con ventas, una categoría con productos, un usuario con compras, la propia cuenta ni el último administrador (409).
- El cliente solo puede ver sus propias boletas (403 para las de otros).
- Validaciones del Anexo 1: RUN con dígito verificador (módulo 11), correos `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`, contraseña de 4 a 10 caracteres, largos máximos, código de producto mínimo 3 y precio desde 0.

## 🧪 Pruebas

```bash
.\mvnw.cmd test
```

23 pruebas en 3 clases: `AuthControllerTest` (JWT, rotación y logout), `SeguridadRolesTest` (permisos por rol y CRUD) y `ReglasNegocioTest` (reglas de negocio, RUN y clave JWT). Usan una base H2 en memoria y una clave de prueba propia (`application-test.properties`), así que no necesitan MySQL ni `.env`.

## 📁 Estructura

```text
src/main/java/cl/duoc/huertohogar/
├── controller/   # endpoints REST /api/v1 (documentados en Swagger)
├── service/      # lógica de negocio (@Transactional)
├── repository/   # acceso a datos (Spring Data JPA)
├── model/        # entidades: Usuario, Categoria, Producto, Boleta, DetalleBoleta
├── dto/          # datos de entrada y salida
├── security/     # JwtService, JwtAuthFilter, SecurityConfig
├── validation/   # @RunValido y reglas de correos permitidos
├── config/       # Swagger y datos iniciales
└── exception/    # manejo global de errores
```
