# FEM — Fondo de Empleados

Aplicación académica para gestionar empleados, afiliaciones, préstamos, firmas OTP y descuentos de nómina. El proyecto está desarrollado con Java 17 y Spring Boot, organizado en servicios que se comunican mediante API REST.

> **Proyecto formativo:** esta aplicación es un ejercicio académico; no es un producto real de Microsoft.

## Contenido

- [Requisitos](#requisitos)
- [Arquitectura y módulos](#arquitectura-y-módulos)
- [Instalación paso a paso](#instalación-paso-a-paso)
- [Iniciar la aplicación](#iniciar-la-aplicación)
- [Recorrido por los módulos](#recorrido-por-los-módulos)
- [Capturas de pantalla](#capturas-de-pantalla)
- [Flujo de una solicitud de préstamo](#flujo-de-una-solicitud-de-préstamo)
- [Configuración disponible](#configuración-disponible)
- [Solución de problemas](#solución-de-problemas)

## Requisitos

Instala o verifica estos componentes antes de iniciar:

1. **Java JDK 17** o superior. Comprueba la versión con `java -version`.
2. **Apache Maven** compatible con Java 17. Comprueba la instalación con `mvn -version`.
3. **MySQL 8** en ejecución.
4. Un esquema FEM de MySQL compatible con el código y, para ver registros en las tablas, datos de prueba.
5. Un navegador web actualizado.

El proyecto no incluye en este repositorio un archivo SQL completo para crear todas las tablas y cargar datos. Debes solicitar el script o respaldo de la base al equipo del proyecto y utilizarlo en el paso de inicialización de MySQL. Crear solo la base de datos vacía no es suficiente: los servicios tienen `spring.jpa.hibernate.ddl-auto: validate`, que verifica las tablas existentes, pero no las crea.

## Arquitectura y módulos

```text
Navegador
   │
   ▼
Portal web y API Gateway :8090
   ├── REST ──► Empleados :8081
   ├── REST ──► Préstamos :8082
   └── REST ──► Firmas OTP :8083
                       │
                       ▼
                  MySQL: fem
```

| Módulo | Puerto | Responsabilidad |
|---|---:|---|
| `fem-common` | — | Excepciones compartidas, formato de error y cálculo de amortización francesa. Es una biblioteca común, no un proceso independiente. |
| `fem-empleados-service` | `8081` | Cargos, empleados, afiliaciones, aportes y estado de cuenta. |
| `fem-prestamos-service` | `8082` | Tipos y solicitudes de préstamo, simulación de cuotas, plan de pagos, libranza, descuentos y reportes. Consulta empleados mediante REST. |
| `fem-firmas-service` | `8083` | Solicitudes de actualización de datos, OTP, firma del empleado y gerente y generación de PDF. |
| `fem-portal-web` | `8090` | Entrega la interfaz web y enruta las solicitudes `/api` al microservicio correspondiente. |

Cada servicio ejecutable se organiza en capas: `controller` recibe las solicitudes HTTP, `service` aplica las reglas de negocio, `repository` consulta o guarda información, `model` representa entidades y `dto` define los datos de entrada y salida.

**Nota sobre la base de datos:** en la configuración actual los servicios utilizan la misma base MySQL `fem`. La separación del proyecto está en las aplicaciones y responsabilidades; no hay una base de datos física independiente por servicio.

## Instalación paso a paso

### Paso 1. Obtener el proyecto y abrir la carpeta raíz

Abre en una terminal la carpeta que contiene el `pom.xml` principal y los módulos `fem-common`, `fem-empleados-service`, `fem-prestamos-service`, `fem-firmas-service` y `fem-portal-web`.

Todos los comandos siguientes deben ejecutarse desde esa carpeta raíz para que Maven y la importación de `.env` encuentren los archivos esperados.

### Paso 2. Crear la base de datos

Inicia MySQL. Si la base todavía no existe, puedes crearla con:

```sql
CREATE DATABASE fem
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Después importa el script o respaldo de esquema y datos iniciales que entregue el equipo. El nombre configurado por defecto es `fem`; si tu base tiene otro nombre, actualiza `DB_NAME` en el archivo `.env`.

### Paso 3. Configurar la conexión

Crea un archivo llamado `.env` en la carpeta raíz. Utiliza tus propios valores locales:

```properties
DB_HOST=localhost
DB_PORT=3306
DB_NAME=fem
DB_USER=root
DB_PASSWORD=CAMBIA_ESTE_VALOR

EMPLEADOS_SERVICE_URL=http://localhost:8081
PRESTAMOS_SERVICE_URL=http://localhost:8082
FIRMAS_SERVICE_URL=http://localhost:8083

WHATSAPP_PROVIDER=simulated
```

`DB_PASSWORD` debe ser la clave configurada en tu instalación de MySQL. No publiques ni compartas ese valor. El archivo `.env` está excluido de Git por `.gitignore`; no lo agregues al repositorio.

Los servicios cargan `.env` si se inicia la aplicación desde la raíz del proyecto. También puedes definir estas variables en el entorno de ejecución.

### Paso 4. Compilar el proyecto

Desde PowerShell, CMD o la terminal integrada de VS Code, ejecuta:

```powershell
mvn clean install
```

Maven compila e instala los módulos del proyecto en el orden de sus dependencias. Si la compilación falla, revisa primero `java -version`, `mvn -version` y que la carpeta raíz contenga el `pom.xml`.

### Paso 5. Confirmar la preparación de MySQL

Antes de arrancar las aplicaciones, verifica que:

- MySQL esté iniciado y acepte conexiones en el host y puerto configurados.
- Exista la base `fem` (o la indicada por `DB_NAME`).
- Se hayan importado las tablas compatibles con esta versión del proyecto.
- El usuario de MySQL tenga permisos para consultar y modificar esas tablas.

Si falta una tabla, los servicios pueden detener el arranque por la validación del esquema. La aplicación no genera automáticamente las tablas.

## Iniciar la aplicación

### Opción A: iniciar los servicios con el script de Windows

Desde la carpeta raíz, ejecuta:

```powershell
.\start-fem.ps1
```

El script compila los módulos con las pruebas omitidas y abre una ventana para cada servicio. Si PowerShell bloquea la ejecución por la política local, puedes iniciarlo sin cambiar permanentemente la política:

```powershell
powershell -ExecutionPolicy Bypass -File .\start-fem.ps1
```

También está disponible `start-fem.bat`, que realiza una compilación Maven y abre las cuatro aplicaciones en ventanas CMD.

Espera a que cada ventana indique que Spring Boot inició correctamente. El hecho de que se abra una ventana no garantiza por sí solo que el servicio pudo conectarse a MySQL.

### Opción B: ejecutar los JAR manualmente

Después de compilar, abre cuatro terminales desde la raíz y ejecuta un comando en cada una:

```powershell
java -jar fem-empleados-service\target\fem-empleados-service-1.0.0.jar
```

```powershell
java -jar fem-prestamos-service\target\fem-prestamos-service-1.0.0.jar
```

```powershell
java -jar fem-firmas-service\target\fem-firmas-service-1.0.0.jar
```

```powershell
java -jar fem-portal-web\target\fem-portal-web-1.0.0.jar
```

Inicia primero los tres servicios de negocio y, después, el portal. Mantén las terminales abiertas mientras uses la aplicación. Para detener un servicio, usa `Ctrl+C` en su terminal.

### Paso 6. Abrir la interfaz

En el navegador, visita:

**<http://localhost:8090/index.html?v=20261210-polished-1>**

El portal sirve la interfaz y actúa como API Gateway. Las solicitudes del navegador bajo `/api` se reenvían a los servicios `8081`, `8082` o `8083`.

## Recorrido por los módulos

La interfaz presenta seis pestañas:

1. **Resumen y Consultas:** indicadores de empleados y préstamos, endeudamiento, estado de doble firma y recaudo por tipo de préstamo.
2. **Empleados y Cargos:** registro, consulta y administración de empleados y cargos. El empleado puede desactivarse sin eliminar su registro.
3. **Fondo y Ahorro:** afiliación al fondo, registro de aportes y consulta del estado de cuenta.
4. **Préstamos y Amortización:** parametrización de tipos, simulación y radicación de solicitudes, cálculo de cuotas, plan de pagos y opción de descuento por nómina.
5. **Firmas OTP y WhatsApp:** consulta y validación de firmas, firmas del empleado y gerente, actualizaciones de datos y bandeja de mensajes.
6. **Nómina y Reportes:** generación de descuentos por período, detalle por empleado y reportes de préstamos.

### Flujo sugerido para probarlo

1. Verifica que la base tenga cargos y, si el proyecto lo requiere, un empleado gerente activo para el proceso de firma.
2. Registra o selecciona un empleado activo.
3. Afílialo al fondo y define su aporte mensual.
4. Configura o selecciona un tipo de préstamo.
5. Simula el monto y el plazo; revisa la cuota y la tabla de amortización.
6. Radica la solicitud. El servicio valida empleado, afiliación, límites del tipo y capacidad de endeudamiento.
7. Solicita el código OTP del empleado y valida la firma.
8. Solicita y valida el OTP de la gerente. La solicitud pasa a aprobada cuando están registradas las dos firmas.
9. Si está disponible la opción, consulta o descarga el PDF del préstamo firmado.
10. Genera o consulta los descuentos de un período y revisa los reportes.

La regla de endeudamiento compara el 50 % del salario con la suma del aporte mensual, las cuotas vigentes y la nueva cuota. La amortización utiliza el sistema francés: la cuota es fija y la última cuota puede ajustarse para cerrar el saldo en cero.

## Capturas de pantalla

Las imágenes siguientes son capturas de la interfaz de cada módulo:

### Resumen y Consultas

![Captura de Resumen y Consultas](docs/capturas/01-resumen.png)

### Empleados y Cargos

![Captura de Empleados y Cargos](docs/capturas/02-empleados.png)

### Fondo y Ahorro

![Captura de Fondo y Ahorro](docs/capturas/03-fondo.png)

![Captura de la parte inferior de Fondo y Ahorro](docs/capturas/03-fondo-listado.png)

### Préstamos y Amortización

![Captura de Préstamos y Amortización](docs/capturas/04-prestamos.png)

### Firmas OTP y WhatsApp

![Captura de Firmas OTP y WhatsApp](docs/capturas/05-firmas.png)

### Nómina y Reportes

![Captura de Nómina y Reportes](docs/capturas/06-nomina.png)

Las capturas muestran la interfaz; las tablas aparecen vacías cuando la base de datos no contiene registros de prueba. En modo predeterminado, el envío de WhatsApp es **simulado**, no un envío real.

## Flujo de una solicitud de préstamo

```text
Navegador
  → Portal :8090
  → Préstamos :8082
  → Empleados :8081 (validación de empleado y afiliación)
  → Préstamos :8082 (reglas, cuota, registro y plan)
  → Firmas :8083 (OTP del empleado y de la gerente)
  → Préstamos/Nómina :8082 (descuentos del período)
```

El portal enruta las peticiones según la ruta `/api`. Los servicios intercambian información usando HTTP/REST; los módulos de negocio persisten los datos en MySQL conforme a la configuración actual.

## Configuración disponible

Los puertos y direcciones tienen valores predeterminados en `application.yml` y pueden ajustarse mediante variables de entorno:

| Variable | Valor predeterminado | Uso |
|---|---|---|
| `EMPLEADOS_PORT` | `8081` | Puerto del servicio de empleados. |
| `PRESTAMOS_PORT` | `8082` | Puerto del servicio de préstamos. |
| `FIRMAS_PORT` | `8083` | Puerto del servicio de firmas. |
| `PORTAL_PORT` | `8090` | Puerto del portal web. |
| `DB_HOST` | `localhost` | Servidor de MySQL. |
| `DB_PORT` | `3306` | Puerto de MySQL. |
| `DB_NAME` | `fem` | Nombre de la base de datos. |
| `DB_USER` / `DB_PASSWORD` | `root` / vacío | Credenciales locales de MySQL; configura una clave válida en `.env`. |
| `WHATSAPP_PROVIDER` | `simulated` | Proveedor de envío OTP. |

El servicio de firmas contempla proveedores configurables (simulado, CallMeBot, Meta o Twilio). Los modos reales requieren las credenciales correspondientes y su configuración externa; no son necesarios para probar el modo simulado.

## Solución de problemas

| Síntoma | Qué revisar |
|---|---|
| `mvn` o `java` no se reconoce | Instala Maven y JDK 17; cierra y vuelve a abrir la terminal para recargar `PATH`. |
| No conecta a MySQL | Revisa que el servidor esté iniciado y que `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` sean correctos. |
| Error de tabla o esquema al iniciar | Importa el esquema MySQL compatible. `ddl-auto: validate` no crea ni completa tablas. |
| El portal abre, pero muestra error al consultar | Verifica que los servicios de negocio estén iniciados en `8081`, `8082` y `8083`, y revisa los mensajes de sus terminales. |
| Los listados aparecen vacíos | Comprueba que se hayan importado datos de prueba o crea registros desde la interfaz, empezando por los cargos requeridos. |
| No llega un WhatsApp al teléfono | Comprueba `WHATSAPP_PROVIDER`. El valor predeterminado `simulated` registra mensajes para pruebas, pero no los envía por WhatsApp real. |
| Un puerto está ocupado | Detén la aplicación anterior que lo utiliza o configura un puerto diferente y actualiza también las URL de los servicios que se comunican entre sí. |

## Tecnologías principales

- Java 17
- Spring Boot 3.2.5
- Spring Web y Spring Data JPA
- Maven
- MySQL 8
- OpenPDF para el documento PDF
- HTML, CSS y JavaScript para la interfaz web
