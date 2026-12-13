# Integración EFT 1.1

Esta rama mantiene el identificador cl.duoc.tutorvirtual. La edición de evaluación independiente utiliza cl.duoc.tutorvirtual.eft y se instala por separado. Para actualizar una instalación 1.0 se requiere la clave de firma original.

## Android y Supabase

Abrir la raíz en Android Studio con SDK 36. Configurar local.properties (excluido del paquete) con sdk.dir, SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY de un entorno de ensayo. Usar exclusivamente la clave pública. Ejecutar gradlew.bat :app:assembleDebug. Android 8 o superior.

Aplicar las migraciones en orden en una instancia de ensayo. El trigger new_auth_profile asigna STUDENT. Los demás perfiles se asignan desde administración autorizada. Para recuperar contraseña se necesita correo habilitado y una plantilla de recuperación que incluya el código {{ .Token }}. Verificar registro, confirmación, recuperación y políticas de acceso con cuentas sintéticas.

- POST /auth/v1/token, /signup, /recover y /verify bajo /auth/v1. PUT /auth/v1/user actualiza la contraseña tras verificar el código.
- Bajo /rest/v1 se consultan profiles, academic_programs, milestones, submissions, faq_entries, academic_calendar, institutional_calendar_events, submission_files y reviews. PATCH profiles modifica el nombre. POST rpc/set_my_submission y rpc/submit_review actualizan avances y revisiones.
- Archivos privados mediante /storage/v1/object/evidence y /storage/v1/object/authenticated/evidence. La sesión se cifra mediante Android Keystore. La preferencia de tema es local.
- Feriados por Retrofit en GET https://date.nager.at/api/v3/PublicHolidays/{year}/CL (nombre en español mediante localName) con cliente separado.

## Calendario Spring Boot

Java 17, Maven y PostgreSQL mediante PostgREST. Dentro de backend ejecutar mvn clean package. Desde la raíz ejecutar java -jar backend/target/calendario-1.1.jar tras definir SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY en el entorno del proceso. Probar http://127.0.0.1:8091/estado. El servidor escucha en loopback.

La ruta /rest/v1/institutional_calendar_events admite GET y POST. PATCH, PUT y DELETE requieren ?id=eq.123, sustituyendo 123 por un identificador real de ensayo. PUT se adapta a PATCH. Event valida título, nota y rango de fechas, calcula el año y fija el origen de las altas. El servicio reenvía el token de usuario y conserva las políticas RLS.

Para conectar Android, exponer el servicio con HTTPS de confianza bajo control del equipo. Definir CALENDAR_URL en local.properties con la URL base HTTPS del servicio y recompilar. Para desarrollo local se puede usar un proxy TLS hacia 127.0.0.1:8091. La URL debe ser accesible desde el dispositivo. Sin CALENDAR_URL la app usa Supabase directamente. No se verificó el CRUD completo desde Android a través de Spring.


## Pruebas

Desde la raíz ejecutar gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease. En backend ejecutar mvn test con Java 17. Las pruebas locales cubren reglas de acceso, roles, fechas y feriados. Quedan pendientes la verificación integrada con usuarios de ensayo, los permisos de cámara y la meta de cobertura de la lógica.

## Paneles de gestión

Aplicar 20261213130000_management_panels.sql después de la migración de roles. La aplicación usa las funciones POST /rest/v1/rpc/eft_dashboard, eft_change_role y eft_manage_faq con la sesión de Supabase. El calendario mantiene su conexión independiente.

Coordinación puede consultar estudiantes, docentes y el estado de cada hito desde Seguimiento. El porcentaje refleja los hitos aprobados sobre todos los hitos de los programas asignados, incluidos los que aún no tienen envío. Administración puede buscar perfiles y cambiar el rol de otra cuenta. Los cambios no reasignan tutorías. Las FAQ pueden crearse, editarse, archivarse y restaurarse. Los eventos documentales siguen protegidos.

Probar permisos con supabase/tests/eft_panels.sql en una base aislada. La prueba revierte sus cambios. Usar cuentas de ensayo para la demostración y evitar modificar perfiles reales.
