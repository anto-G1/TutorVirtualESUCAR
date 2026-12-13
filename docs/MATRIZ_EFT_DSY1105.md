# Cierre EFT DSY1105

## Auditoría inicial

Checkout local limpio en `feature/hito3-supabase-integracion`, commit `ee2c5ab`. La línea base se obtuvo con `gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug`. Gradle informó éxito y reutilizó la ejecución unitaria. Sus XML registraban 4 pruebas, sin fallos ni errores. El APK archivado coincide con el SHA-256 del expediente de entrega.

La matriz usa los requisitos de la misión. Falta cotejarla con la rúbrica oficial.

| Requisito | Evidencia y estado |
| --- | --- |
| Navegación y diseño | MainActivity selecciona la experiencia conectada. ConnectedEsucarApp adapta la navegación a teléfono y tablet. AppearancePreference persiste el tema. |
| Auth y perfil | EsucarApi y EsucarRepository ya autentican y leen el perfil. SecureSession cifra tokens con AES-GCM en Android Keystore. PostgREST permite actualizar el nombre visible del perfil propio. El cierre de sesión actual elimina la sesión local. |
| Cuatro roles y RLS | El esquema base admite STUDENT y TEACHER. La migración [eft_roles_profile_and_events](../supabase/migrations/20261213005621_eft_roles_profile_and_events.sql) añade COORDINATOR y ADMIN y limita la edición de perfil al nombre propio. |
| CRUD eventos | El calendario existente consulta PostgREST. Android conecta altas, edición y bajas a PostgREST y exige una fila devuelta para confirmar una mutación. Falta validar el flujo en un Supabase de ensayo. |
| Feriados Chile | ChileHolidayViewModel usa Retrofit con cliente propio y consulta de Chile sin credenciales de ESUCAR. ChileHolidayTest comprueba filtrado; el endpoint público respondió para Chile en 2026. |
| Cámara y FileProvider | EvidencePicker reutiliza el flujo de evidencias privadas. Usa cámara externa y un directorio dedicado de caché. Compila en Debug. Queda por verificar captura, cancelación, rotación y subida con cuenta sintética. |
| Validadores | El repositorio valida tipos y tamaño de evidencia. La migración establece límites de nombre, título y nota; conserva la restricción de rango de fechas del calendario. |
| MVVM y CI | EsucarViewModel coordina operaciones con el repositorio. Los feriados tienen estado independiente. La definición de Android CI incluye pruebas unitarias y compilaciones Debug/Release. |
| Cobertura | Se habilitó el informe unitario Debug de Android. El primer informe registró 17 de 3.957 líneas cubiertas (0,43%). El objetivo del 80% sigue abierto. |
| APK existente | Expediente previo registra siete pruebas en Lenovo. El SHA-256 del respaldo coincide con la copia validada. Las verificaciones nuevas se ejecutan sobre Debug. |

## Decisiones de permisos

STUDENT conserva sus evidencias y entregas. TEACHER conserva las revisiones sobre estudiantes asignados. COORDINATOR administra altas y cambios de eventos de gestión. ADMIN añade la baja de esos eventos. La migración conserva los registros de origen documental y mantiene el rol fuera de los campos editables por la aplicación.

## Reproducción

- Android. Ejecutar gradlew.bat :app:createDebugUnitTestCoverageReport :app:assembleDebug. El informe completo está en app/build/reports/coverage/test/debug/index.html.
- PostgreSQL. Ejecutar [eft_roles_events.sql](../supabase/tests/eft_roles_events.sql) con psql y ON_ERROR_STOP en un entorno aislado con las migraciones aplicadas. La prueba crea cuatro identidades sintéticas dentro de una transacción y revierte sus datos.
- Dispositivo. Probar inicio de sesión, perfil, cámara, feriados y permisos de calendario desde Debug contra el entorno aislado. Conservar el APK 1.0 firmado como referencia de entrega.

## Verificación final local

- Gradle compiló Debug y el APK de instrumentación. Las pruebas unitarias registraron 8 casos, 0 fallos y 0 errores.
- JaCoCo registró 27 de 4091 líneas (0,66 %) y 34 de 1192 ramas (2,85 %) en el módulo completo. El objetivo de 80 % queda pendiente.
- PostgreSQL embebido ejecutó la cadena completa de migraciones y la prueba de cuatro roles con rollback. Se usaron esquemas mínimos de Auth y Storage y se omitió la orden de carga de pgcrypto en ese entorno. Queda pendiente la integración con GoTrue, PostgREST y Storage en Supabase de ensayo.
- ADB no registró dispositivos disponibles. La compilación del APK de instrumentación se verificó sin ejecutar pruebas en dispositivo.
