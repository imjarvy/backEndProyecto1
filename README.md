# ms_security

Backend REST para gestionar usuarios, autenticación JWT mediante cookie y
sesiones asociadas a usuarios. La aplicación usa Spring Boot, Spring Security,
JPA y MySQL.

## Configuración

Configura estas variables antes de iniciar la aplicación:

| Variable | Obligatoria | Descripción |
|---|---:|---|
| `JWT_SECRET` | Sí | Clave aleatoria para firmar JWT, con al menos 32 bytes UTF-8. No uses una clave de ejemplo ni la guardes en el repositorio. |
| `COOKIE_SECURE` | No | `true` por defecto. Mantén este valor en producción; para desarrollo local sobre HTTP puedes establecer `false`. |
| `JWT_COOKIE_NAME` | No | Nombre de la cookie JWT; por defecto `AUTH_TOKEN`. |
| `SEED_ADMIN_PASSWORD` | No | Contraseña inicial del usuario administrador semilla. |

La conexión a MySQL se configura mediante `spring.datasource.*` en
`src/main/resources/application.properties`. CORS permite actualmente
`http://localhost:4200` y credenciales.
Todas las rutas de los controladores REST reciben automáticamente el prefijo
`/api`. Al agregar un controlador o una ruta, no incluyas `/api` en sus
anotaciones de mapping; por ejemplo, `@RequestMapping("/reports")` se publica
como `/api/reports`. Las rutas públicas existentes conservan sus URLs actuales.
Al iniciar, la aplicación migra automáticamente la columna antigua
`permissions.model` a `permissions.entity` y elimina el índice único antiguo
de `permissions(url, method)` si detecta ese esquema.

## Flujo de autenticación normal

### 1. Obtener el token CSRF

Antes de enviar operaciones `POST`, `PUT`, `PATCH` o `DELETE`, el cliente debe
solicitar un token CSRF:

```http
GET /api/auth/csrf
```

La respuesta contiene un token y el servidor establece la cookie `XSRF-TOKEN`.
El frontend debe conservar las cookies y enviar el token recibido en el
encabezado `X-XSRF-TOKEN` para las operaciones que modifican datos.

### 2. Iniciar sesión

```http
POST /api/auth/login
Content-Type: application/json
X-XSRF-TOKEN: <csrf-token>
Cookie: XSRF-TOKEN=<csrf-cookie>

{
  "email": "persona@example.com",
  "password": "contraseña"
}
```

Las credenciales se validan en `AuthService`. Si son correctas:

1. `JwtService` crea un JWT de 15 minutos. El `sub` identifica al usuario, el
   claim `email` contiene el correo y el `jti` identifica esta instancia del
   token.
2. `SessionService` registra el `jti`, la expiración y el usuario en la tabla
   `sessions`.
3. `AuthController` devuelve `204 No Content` y establece el JWT en una cookie
   `HttpOnly`, `SameSite=Lax`, con ruta `/api` y atributo `Secure` según
   `COOKIE_SECURE`.

El JWT no se devuelve en el cuerpo JSON ni debe guardarse en `localStorage` ni
añadirse manualmente a `Authorization: Bearer`. El navegador lo envía como
cookie.

### 3. Mantener y comprobar la sesión

El frontend debe configurar sus peticiones HTTP con `withCredentials: true`
(o la opción equivalente del cliente HTTP) tanto para obtener como para enviar
cookies en solicitudes al backend.

Al cargar o recargar la aplicación puede consultar:

```http
GET /api/auth/session
```

- `200 OK`: devuelve la identidad básica, por ejemplo
  `{"id": 12, "email": "persona@example.com"}`.
- `401 Unauthorized`: no hay autenticación válida.

El token se obtiene de la cookie mediante `CookieBearerTokenResolver`. Además
de validar firma, emisor y expiración del JWT, `JwtConfig` comprueba que exista
una sesión cuyo `jti`, usuario y expiración coincidan. Así, quitar la sesión
del registro invalida el token inmediatamente, aunque su JWT todavía no haya
expirado.

### 4. Cerrar sesión

```http
POST /api/auth/logout
X-XSRF-TOKEN: <csrf-token>
Cookie: AUTH_TOKEN=<jwt>; XSRF-TOKEN=<csrf-cookie>
```

El backend elimina de `sessions` el registro correspondiente al `jti` del JWT
autenticado y expira la cookie. Si no se envía un JWT válido, el endpoint puede
limitarse a expirar la cookie del navegador; no hay una sesión autenticada que
revocar en ese caso.

## Usuarios

Las operaciones de usuarios están bajo `/api/users` y sujetas al sistema de
permisos dinámicos configurado en Spring Security, excepto la consulta de roles
del usuario autenticado, que requiere autenticación pero no un permiso dinámico:

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/users` | Crea un usuario; la contraseña se almacena codificada con BCrypt. |
| `GET` | `/api/users` | Lista usuarios autorizados. |
| `GET` | `/api/users/{id}` | Consulta un usuario. |
| `PUT` | `/api/users/{id}` | Actualiza datos básicos y, si se envía, contraseña. |
| `DELETE` | `/api/users/{id}` | Elimina el usuario. |
| `GET` | `/api/users/me/roles` | Devuelve los nombres de roles del usuario autenticado como `{"roles":["ADMIN"]}`. |
| `GET` | `/api/users/{id}/detail` | Consulta usuario y perfil. |
| `GET` | `/api/users/{id}/detail-with-sessions` | Consulta usuario y metadatos de sesiones propias. |
| `GET` | `/api/users/{id}/detail-with-roles` | Consulta usuario y roles. |

La entidad `User` tiene una relación uno-a-muchos con `Session`. La ruta de
detalle con sesiones compara el identificador de ruta con el usuario autenticado;
no permite consultar las sesiones de otra identidad.

## Registro público

El registro se realiza mediante `POST /api/auth/register`. Este endpoint recibe
`name`, `email` y `password`, crea el usuario con la contraseña protegida por
BCrypt, le asigna el rol `CONSULTOR` y crea una sesión pendiente de segundo
factor. La respuesta es `401` con un `challengeId`; todavía no se establece la
cookie `AUTH_TOKEN`.

Al igual que las demás operaciones `POST`, el frontend debe solicitar primero
`GET /api/auth/csrf` y enviar el token CSRF en `X-XSRF-TOKEN`. El registro
requiere que el rol `CONSULTOR` exista, condición garantizada por el seeder de
la aplicación. Los endpoints administrativos bajo `/api/users` continúan
protegidos.

## Resolución interna de destinatarios de chat

El microservicio de negocio puede resolver usuarios elegibles para chat mediante
`POST /api/internal/users/lookup-by-email`. Este endpoint es exclusivamente
servicio a servicio y requiere el encabezado `X-Service-Token`. Configure una
credencial dedicada en ms_security mediante la variable de entorno
`SECURITY_INTERNAL_BUSINESS_SERVICE_TOKEN` y la misma credencial en el gestor de
secretos de ms_negocio. No reutilice `BUSINESS_SERVICE_TOKEN`, que autentica las
llamadas salientes de ms_security hacia ms_negocio. Si la credencial entrante no
está configurada, el endpoint deniega el acceso.

### Configuración local del token

Spring resuelve la propiedad `security.internal.business-service-token` desde la
variable de entorno `SECURITY_INTERNAL_BUSINESS_SERVICE_TOKEN`; no es necesario
añadir esta propiedad a `application.properties`. Spring Boot y Maven no cargan
automáticamente un archivo `.env`.

- **VS Code o terminal de Windows:** agrega `SECURITY_INTERNAL_BUSINESS_SERVICE_TOKEN`
  a las variables de entorno de tu cuenta de Windows. Cierra y vuelve a abrir
  VS Code o la terminal y luego inicia ms_security con la configuración de Java
  existente o con `.\mvnw.cmd spring-boot:run`. No escribas el secreto en
  `launch.json`.
- **Docker:** inyecta la variable al crear el contenedor desde el gestor de
  secretos o con `--env-file` apuntando a un archivo protegido fuera del
  repositorio. Al cambiarla, recrea el contenedor para que reciba el valor
  actualizado. No la pongas en `Dockerfile`, argumentos de build ni en un
  archivo del repositorio. El Dockerfile actual también requiere el
  `application.properties` local ignorado por Git para las opciones de base de
  datos y JWT; ese archivo es independiente de este token.

Para reiniciar en desarrollo, detén ms_security y vuelve a iniciarlo después de
configurar la variable. El endpoint rechaza la petición si la variable o el
encabezado falta, o si el token no coincide; un JWT normal de usuario tampoco
autoriza esta ruta. El autorizador no registra el token. Puedes comprobar los
casos de credencial ausente e inválida con:

```powershell
.\mvnw.cmd "-Dtest=InternalUserControllerTests" test
```

Ejemplo sin credenciales reales:

```http
POST /api/internal/users/lookup-by-email
Content-Type: application/json
X-Service-Token: <credencial-configurada-en-el-secreto-del-servicio>

{"email":"persona@example.com"}
```

Respuesta para un FAN elegible:

```json
{"userId":123,"profileType":"FAN"}
```

`userId` es el identificador `Long` del usuario. `profileType` se determina a
partir del rol asignado (`FAN` o `PLAYER`); las cuentas sin uno de esos roles no
son elegibles y reciben `404`, igual que un correo inexistente. Una cuenta con
ambos roles también se considera ambigua y no elegible. Los correos se recortan
y se pasan a `UserRepository.findByEmail`; se conserva la capitalización porque
los flujos existentes no convierten los correos a minúsculas. Un correo vacío o
inválido produce `400`. El modelo de `User` no define un estado de cuenta
activa, por lo que la respuesta no incluye `isActive`. El endpoint no registra
el correo ni devuelve otros datos del usuario.

## Segundo factor de autenticación

El login básico y el registro básico requieren un código de seis dígitos. El
código se almacena como hash BCrypt en la sesión y vence después de cinco
minutos. Para completarlo, el frontend debe enviar el código a
`POST /api/auth/2fa/verify`:

```json
{
  "challengeId": "identificador-del-desafio",
  "code": "123456"
}
```

Solo después de una validación correcta se activa la sesión, se genera el JWT y
se establece la cookie `AUTH_TOKEN`. Un código incorrecto, expirado o ya
consumido no puede activar la sesión.

El código se solicita al microservicio de notificaciones mediante
`POST http://localhost:8000/2fa/request` y se valida mediante
`POST http://localhost:8000/2fa/verify`. La URL puede cambiarse con la
propiedad `NOTIFICATION_BASE_URL`. El microservicio externo conserva el hash
del código y no lo devuelve al backend; por eso `code_2fa` queda reservado para
una futura estrategia local y el desafío externo se guarda en
`two_fa_challenge_id`. OAuth no utiliza este flujo: sus sesiones se crean
activas inmediatamente después de validar el proveedor externo.

## Sesiones

El registro `Session` representa una sesión activa o un desafío pendiente:
guarda el `jti` (en la columna `token`), la expiración, el estado `active`, el
hash del código 2FA, su expiración y el identificador del desafío. La respuesta
`SessionResponseDTO` solo expone `id` y `expiration`.

Las rutas de administración de sesión están bajo
`/api/users/{userId}/sessions`:

| Método | Ruta | Resultado |
|---|---|---|
| `POST` | `/api/users/{userId}/sessions` | Crea un registro de sesión. |
| `GET` | `/api/users/{userId}/sessions` | Lista metadatos de sesiones. |
| `GET` | `/api/users/{userId}/sessions/{sessionId}` | Consulta una sesión. |
| `PUT` | `/api/users/{userId}/sessions/{sessionId}` | Actualiza identificador/expiración. |
| `DELETE` | `/api/users/{userId}/sessions/{sessionId}` | Elimina el registro y revoca el JWT asociado. |

El DTO de escritura espera:

```json
{
  "tokenId": "identificador-jti",
  "expiration": "2026-10-29T18:30:00"
}
```

La expiración debe estar en el futuro. Todas las rutas de sesión verifican que
`userId` coincida con el usuario autenticado y también requieren el permiso de
ruta correspondiente. Los registros que crea automáticamente el login son los
que vinculan las sesiones con JWT emitidos por el backend.

## Archivos principales de autenticación y sesiones

| Archivo | Responsabilidad |
|---|---|
| `src/main/java/com/uc/ms_security/controller/AuthController.java` | Endpoints de login, CSRF, estado de sesión y logout; emisión y expiración de cookie. |
| `src/main/java/com/uc/ms_security/service/AuthService.java` | Verifica credenciales y registra la sesión después de un login válido. |
| `src/main/java/com/uc/ms_security/service/JwtService.java` | Emite JWT con `sub`, `email`, expiración y `jti`. |
| `src/main/java/com/uc/ms_security/dto/auth/AuthResponseDTO.java` | Respuesta interna de login con token, tipo, `jti` y expiración; el controlador solo envía el token en cookie. |
| `src/main/java/com/uc/ms_security/config/JwtConfig.java` | Configura firma y validación de JWT, incluida la comprobación de sesión activa. |
| `src/main/java/com/uc/ms_security/authorization/CookieBearerTokenResolver.java` | Resuelve el JWT desde la cookie de autenticación. |
| `src/main/java/com/uc/ms_security/config/SecurityConfig.java` | Configura autorización, CSRF, CORS y estado stateless de Spring Security. |
| `src/main/java/com/uc/ms_security/entity/User.java` | Usuario y relación uno-a-muchos con sesiones. |
| `src/main/java/com/uc/ms_security/entity/Session.java` | Persistencia de `jti`, expiración y usuario propietario. |
| `src/main/java/com/uc/ms_security/repository/SessionRepository.java` | Consultas y revocación de registros de sesión. |
| `src/main/java/com/uc/ms_security/service/SessionService.java` | Creación en login, revocación y operaciones de sesión con verificación de propietario. |
| `src/main/java/com/uc/ms_security/controller/SessionController.java` | Endpoints CRUD de sesiones. |
| `src/main/java/com/uc/ms_security/dto/session/SessionRequestDTO.java` | Contrato de escritura de sesión (`tokenId`, `expiration`). |
| `src/main/java/com/uc/ms_security/dto/session/SessionResponseDTO.java` | Contrato de respuesta sin bearer token ni código 2FA. |
| `src/main/java/com/uc/ms_security/mapper/SessionMapper.java` | Mapeo entre entidad y DTO de sesión. |
| `src/main/java/com/uc/ms_security/controller/UserController.java` | Endpoints de usuario y consulta de sesiones del usuario autenticado. |
| `src/main/java/com/uc/ms_security/service/UserService.java` | Lógica de usuarios y comprobación de identidad para detalle con sesiones. |
| `src/main/java/com/uc/ms_security/exception/GlobalExceptionHandler.java` | Respuestas de error, incluido `403 Forbidden` por acceso denegado. |
| `src/main/resources/application.properties` | Configuración de JWT, cookie y conexión. |
| `src/test/java/com/uc/ms_security/controller/AuthSecurityTests.java` | Pruebas web de cookie, autenticación, sesión activa y logout. |
| `src/test/java/com/uc/ms_security/service/AuthServiceTests.java` | Pruebas de login y registro de la sesión. |
| `src/test/java/com/uc/ms_security/service/SessionServiceTests.java` | Pruebas del registro/revocación y de aislamiento entre usuarios. |
| `src/test/java/com/uc/ms_security/service/UserServiceSessionAuthorizationTests.java` | Prueba del control de identidad en el detalle de usuario con sesiones. |

## Datos de sesiones existentes y pruebas

La configuración de JPA usa `ddl-auto=update`; no elimina automáticamente
columnas o datos antiguos. Las filas históricas creadas antes de almacenar el
`jti` pueden contener el JWT anterior en la columna `token` y no se consideran
sesiones activas por la nueva validación. La columna histórica `code_2fa` puede
seguir en la base de datos. No se borran esos datos automáticamente; planifica
una migración y rotación de tokens por separado si deben retirarse.

Ejecuta la suite de pruebas con:

```powershell
.\mvnw.cmd test
```

Las pruebas incluyen validación de JWT con sesión activa/inactiva, revocación al
cerrar sesión, registro del `jti`, y rechazo de acceso de un usuario a sesiones
de otra identidad.
