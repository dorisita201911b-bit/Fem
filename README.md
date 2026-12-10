# Aplicación FEM — Fondo de Empleados (Microservicios en Java)

**Programa:** Tecnólogo en Análisis y Desarrollo de Software (ADSO) — SENA CIMM  
**Grupo:** Andrea Yuliana Martínez y Doris López  
**Énfasis tecnológico:** Arquitectura de Microservicios en Java 17+ + Spring Boot 3.2.5 + MySQL 8+

> *Nota académica: FEM es un escenario formativo de práctica; no corresponde a un producto real de Microsoft.*

---

## 1. Arquitectura de Microservicios y Capas

| Módulo | Puerto | Responsabilidad principal |
| :--- | :---: | :--- |
| `fem-common` | — | Excepciones de negocio, manejador global de errores en español y cálculo financiero (`AmortizacionUtil`). |
| `fem-empleados-service` | `8081` | Gestión de cargos, empleados (CRUD + borrado lógico), afiliación al fondo, aportes y estado de cuenta (`RF-01` a `RF-07`, `RN-01`). |
| `fem-prestamos-service` | `8082` | Tipos de préstamo, solicitud con amortización francesa, validación de endeudamiento (50%), plan de pagos, libranza, nómina y reportes (`RF-08` a `RF-12`, `RF-21` a `RF-23`, `RN-02` a `RN-05`, `RN-09`, `RN-10`). |
| `fem-firmas-service` | `8083` | Actualización de datos con firma OTP, doble firma en préstamos (empleado + gerente), reenvío tras 3 fallos, envío WhatsApp y exportación a PDF con OpenPDF (`RF-13` a `RF-20`, `RF-24`, `RN-06` a `RN-08`, `RN-11`). |
| `fem-portal-web` | `8090` | Puerta de enlace (`ApiGatewayController`) e interfaz web unificada en `http://localhost:8090/index.html?v=20261210-polished-1`. |

---

## 2. Cómo ejecutar desde Apache NetBeans

1. **Base de datos MySQL:** Asegúrate de ejecutar [01_schema_y_datos.sql](file:///c:/Users/Doris%20L%C3%B3pez/Videos/FEM/database/01_schema_y_datos.sql) en MySQL 8+.
2. **Credenciales en `.env`:** El archivo `.env` (ignorado en Git por [.gitignore](file:///c:/Users/Doris%20L%C3%B3pez/Videos/FEM/.gitignore)) ya tiene `DB_USER=root` y tu clave de MySQL, y los `application.yml` de todos los servicios lo cargan automáticamente con `spring.config.import`.
3. **Abrir proyectos en NetBeans:** Abre el proyecto raíz (`fem-parent`) y los 4 módulos ejecutables (`fem-empleados-service`, `fem-prestamos-service`, `fem-firmas-service`, `fem-portal-web`).
4. **Compilar:** Clic derecho en `fem-parent` → **Clean and Build**.
5. **Ejecutar:** Clic derecho → **Run** en cada uno de los 4 servicios (`fem-empleados-service`, `fem-prestamos-service`, `fem-firmas-service`, `fem-portal-web`).
6. **Abrir en el navegador:** `http://localhost:8090/index.html?v=20261210-polished-1`.

También puedes iniciarlos todos de una vez ejecutando `.\start-fem.ps1` o `start-fem.bat`.
