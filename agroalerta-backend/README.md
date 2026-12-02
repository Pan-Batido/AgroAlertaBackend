# AgroAlerta · Backend (Spring Boot + MySQL)

API REST de la app AgroAlerta (DSY1105). Datos ficticios de "Agrícola FRUTIS".

> **Nota:** este código se escribió sin poder descargar dependencias Maven, por lo que **aún no se ha compilado ni ejecutado**. Primer paso: `mvn clean test`.

## Estructura
```
src/main/java/cl/duoc/agroalerta/agroalerta_backend/
├── config/       DataInitializer        (usuarios y datos base al arrancar)
├── controller/   Auth, Estacion, Lectura, Actuador, Alerta, Dispositivo
├── dto/          Login, Solicitudes (entrada), Respuestas (salida)
├── model/        Usuario, Rol, Dispositivo, Estacion, ParametroSensor, Lectura, Actuador, Alerta, AccionAlerta
├── repository/   un repositorio por entidad
├── security/     CustomUserDetailsService, JwtFilter, JwtUtil, SecurityConfig
├── service/      SensorService, LecturaService, AlertaService
└── AgroalertaBackendApplication.java
```

## Cómo ejecutarlo
Requisitos: JDK 17+, Maven 3.9+, MySQL 8.
1. Ejecutar `database/agroalerta_mysql_schema.sql` en MySQL (crea la BD `agroalerta`, tablas y datos de ejemplo).
2. Definir variables de entorno (ver `.env.example`): `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (mín. 32 caracteres). Opcional: `SEED_PASS_TECNICO`, `SEED_PASS_SUPERVISOR`, `SEED_PASS_GERENTE`.
3. `mvn spring-boot:run` → `http://localhost:8081` (desde el emulador Android: `http://10.0.2.2:8081/`).

Se crean los usuarios `tecnico`, `supervisor` y `gerente`; además cualquiera puede crear su cuenta con `POST /api/auth/registro`. Si no se definió `SEED_PASS_*`, las contraseñas aparecen **una sola vez** en el log.

## Roles
- **TECNICO**: ve BUENO/MALO y cambia el estado de los sensores (OK / EN_MANTENCION / ERROR).
- **SUPERVISOR**: ve valores y unidades, activa/desactiva actuadores y registra lecturas.
- **GERENTE**: ve el resumen del predio (`GET /api/resumen`).
- Todos reciben y aceptan alertas.

## Rol técnico vs supervisor
`GET /api/estaciones/{id}/sensores` decide según el rol del token:
- **TECNICO:** solo `estado` BUENO/MALO por sensor (no salen valores ni unidades).
- **SUPERVISOR:** `valor`, `unidad` y `estado`.

Un sensor es MALO si su valor está fuera del rango de la tabla `parametro_sensor`, o si la última lectura tiene más de 10 minutos (`agroalerta.lectura.max-antiguedad-min`). Para dejar sensores en BUENO hay que registrar una lectura reciente con `POST /api/lecturas`.

## Endpoints
| # | Ruta | Quién |
|---|---|---|
| 1 | `POST /api/auth/login` | público |
| 2 | `GET /api/auth/me` | logueado |
| 2b | `POST /api/auth/registro` `{username,password,nombre,rol}` | público (el rol lo elige quien se registra) |
| 2c | `PUT /api/estaciones/{id}/sensores/{codigo}/estado` `{"estado":"OK\|EN_MANTENCION\|ERROR"}` | TECNICO |
| 2d | `GET /api/resumen` | GERENTE |
| 3 | `POST /api/dispositivos` (token FCM) | logueado |
| 4 | `GET /api/estaciones` | logueado |
| 5 | `GET /api/estaciones/{id}/sensores` | logueado (según rol) |
| 6 | `GET /api/estaciones/{id}/lecturas` | SUPERVISOR |
| 7 | `GET /api/estaciones/{id}/actuadores` | logueado |
| 8 | `PATCH /api/actuadores/{id}` `{"activo":true}` | SUPERVISOR |
| 9 | `GET /api/alertas?severidad=&estado=&desde=&limite=` | logueado |
| 10 | `GET /api/alertas/{id}` | logueado |
| 11 | `POST /api/alertas/{id}/aceptar` `{"fechaDispositivo":<epoch ms>}` | logueado |
| 12 | `POST /api/lecturas` | SUPERVISOR |

Las rutas protegidas piden la cabecera `Authorization: Bearer <token>`. Fechas en epoch milisegundos (UTC).

```bash
curl -s -X POST localhost:8081/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"tecnico","password":"<clave>"}'
```

## Alertas por SMS
Cada usuario puede guardar su celular (formato `+56912345678`) al registrarse o con `PUT /api/auth/telefono`. Cuando se crea una alerta, el backend envía un SMS a todos los usuarios con celular, usando Twilio. Variables de entorno: `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM` (número Twilio). Si no están definidas, no se envía nada y el backend funciona igual.

## Alertas automáticas (al registrar una lectura)
- Temperatura ≤ 2 °C → HELADA crítica (≤ 4 °C → advertencia).
- Caudal fuera de rango → "Fuga / Obstrucción detectada".
- Estanque bajo 45 % → NIVEL_AGUA. Humedad de suelo bajo 40 % → HUMEDAD_SUELO.
- No se crea otra alerta del mismo tipo en la estación mientras haya una PENDIENTE.

Aceptar una alerta guarda quién, la hora real del toque en el teléfono y la hora del servidor; aceptar dos veces no duplica el registro.

## Pruebas
`mvn test` (usa H2 en memoria): login, 401/403/404/400, vista técnico vs supervisor, alerta de helada y aceptación idempotente.

## Limitaciones
- Los rangos y umbrales son valores de partida a validar con ASTI.
- El push por FCM no se envía: solo se guarda el token del dispositivo.
- `POST /api/lecturas` exige token de supervisor (no hay clave aparte para los sensores).
- El script SQL no se ha probado en un MySQL real.
