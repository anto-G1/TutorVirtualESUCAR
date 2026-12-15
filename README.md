# Tutor Virtual ESUCAR

## Integrantes

- Antonia Gutiérrez
- Rosa Toro
- Javiera Reyes

## Evaluación 1.2.2 · diciembre de 2026

[APK para la defensa con Spring Boot](entregables/1.2/ESUCAR-USB-1.2.2.apk) · [APK independiente del cable](entregables/1.2/ESUCAR-EFT-1.2.2.apk)

Consultar primero la [guía de ejecución, firma y pruebas](docs/GUIA_EFT_1_2.md). Las instrucciones y los APK de las versiones 1.0 y 1.1 que aparecen más abajo son antecedentes. La guía documenta la versión 1.2.1. La actualización 1.2.2 corrige la creación y edición de eventos y el envío de cambios de FAQ. Se aprobaron 55 pruebas unitarias Android y se verificó la creación, edición y eliminación de un evento en la tablet con la edición independiente.

La edición USB usa el servicio Spring Boot para el calendario y la edición portátil conecta el calendario directamente a Supabase. El registro y la recuperación requieren que el servicio de correo tenga cuota disponible. Se verificaron el registro y la recuperación por código temporal en la tablet. [Correos](docs/Correos-ESUCAR.md) · [Prueba de PDF](evidencias/1.2/Prueba-PDF.txt).

### Defensa individual

[Presentación](entregables/1.2/ESUCAR-Defensa.pptx) · [Guion](entregables/1.2/ESUCAR-Guion.pdf) · [Ensayo de 15 minutos](docs/Ensayo-ESUCAR.md)


Aplicación **Android (Kotlin + Jetpack Compose)** para apoyar el seguimiento académico de trabajos de título de estudiantes de la Escuela de Suboficiales. Este repositorio contiene el código fuente de una **versión académica en evaluación**, no una publicación oficial de la institución.

## Versión 1.1 EFT

La [guía de integración](docs/INTEGRACION_EFT.md) describe el registro y la recuperación por código, los cuatro perfiles, la gestión del calendario, los feriados de Chile y el servicio opcional de Spring Boot. El proyecto conserva el identificador de la app original.

> **Antecedentes de la versión 1.0 (4 de diciembre de 2026):** APK Release firmado y validado manualmente en una tablet Lenovo por el equipo; todavía **no existe una descarga oficial publicada**. El proyecto está en el [PR #9](https://github.com/anto-G1/TutorVirtualESUCAR/pull/9) y requiere revisión antes de integrarse.

## Funcionalidades del recorrido conectado

- Inicio y cierre de sesión mediante **Supabase Auth**; roles `STUDENT` y `TEACHER` aplicados en el servidor.
- Consulta de programas, hitos, FAQ y calendario en **PostgreSQL** mediante API REST.
- Actualización de avances por estudiante con validación del servidor y políticas **RLS**.
- Adjuntos PDF/JPEG/PNG (máximo 10 MB) mediante **Supabase Storage privado**.
- Envío a revisión, observaciones y aprobación por el profesor guía asignado; historial visible para estudiante y docente.
- Modo claro/oscuro y vistas adaptadas a tablet. El proyecto incluye otras pantallas heredadas del MVP, cuya integración completa no está cubierta por estas pruebas.

## Arquitectura y tecnologías

- Android SDK: `minSdk 26`, `targetSdk 36`; compilación `compileSdk 36`.
- Kotlin, Jetpack Compose, Material 3, ViewModel y corrutinas; clientes Retrofit/OkHttp para Supabase REST/Auth/Storage.
- Supabase: Auth, PostgreSQL, RLS y Storage (`evidence` privado).
- GitHub Actions: `:app:testDebugUnitTest`, `:app:assembleDebug` y `:app:assembleRelease`. **El APK que compila CI no se firma con la clave privada del equipo**.
- Firma Release manual desde Android Studio y verificación de certificado mediante `apksigner`.

## Compilar en un entorno de desarrollo

1. Abrir el proyecto con Android Studio y un SDK compatible.
2. Configurar en `local.properties` (archivo ignorado por Git):
   ```properties
   SUPABASE_URL=https://TU-PROYECTO.supabase.co
   SUPABASE_PUBLISHABLE_KEY=sb_publishable_TU_CLAVE_PUBLICA
   ```
3. No configurar `service_role`, claves secretas, contraseñas ni tokens en Android.
4. Ejecutar:
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
   ```
5. La variante Release producida por Gradle puede aparecer como `app-release-unsigned.apk`. **No distribuirla como APK firmado.**

## Pruebas realizadas

- **Pruebas automatizadas de autorización:** suite `supabase/tests/Test-SupabaseSecurity.ps1` ejecutada con cuatro cuentas sintéticas en un proyecto Supabase separado. Según su salida de terminal, pasó autenticación, aislamiento RLS/Storage, permisos docente y conservación de la entrega aprobada. Los resultados no sustituyen una auditoría independiente.
- **Pruebas de aceptación del APK Release:** el equipo informó siete comprobaciones satisfactorias en Lenovo: apertura, login, hitos, lectura de PDF, evaluaciones, temas claro/oscuro y persistencia/cambio de sesión.
- **Integración continua:** último flujo CI del commit de ícono institucional completado correctamente. El CI no prueba la instalación física.

Más detalles: [Validación de aprobación y seguridad](docs/VALIDACION_APROBACION_Y_SEGURIDAD.md), [Pruebas de evidencias](docs/PRUEBAS_EVIDENCIAS_SUPABASE.md) y [Preparación de APK firmado](docs/PUBLICACION_APK_RELEASE.md).

## Entrega y distribución

Ver [Expediente de entrega candidata](docs/ENTREGA_CANDIDATA_1_0.md) y [Notas de versión](docs/NOTAS_RELEASE_1_0.md). **No publicar un GitHub Release en este repositorio público** hasta obtener la autorización correspondiente para distribuir la aplicación con el escudo institucional. Nunca subir el archivo `.jks` ni sus contraseñas.

## Limitaciones y seguridad

- Se desactivó temporalmente la optimización R8 en `release` tras un cierre `IllegalAccessError` observado en Lenovo con la versión optimizada. El APK posterior abrió correctamente; queda pendiente aislar la regla o dependencia responsable.
- La subida de objetos a Storage y el registro en PostgreSQL no son una transacción atómica; existen riesgos de objetos huérfanos frente a interrupciones.
- Descargas temporales: falta limpieza automática y revisión de su ciclo de vida.
- Hay advertencias de seguridad de Supabase aún por revisar antes de uso institucional; la suite de ensayo no constituye una auditoría de producción.
- No está autorizada ni garantizada la difusión pública del escudo/identidad de la Escuela.

## Paneles de Coordinación y Administración

[APK USB con paneles](entregables/eft/ESUCAR-USB.apk) · [Configuración y permisos](docs/INTEGRACION_EFT.md)

La versión de demostración cl.duoc.tutorvirtual.usb requiere el túnel USB y el servicio HTTPS local de la demostración en el puerto 18443 para gestionar el calendario. El certificado de confianza es específico del equipo de prueba. Para otros equipos, compilar el código fuente con la configuración indicada en la guía.

SHA-256 de ESUCAR-USB.apk: 406BD2BB3F846C19ACA313505ACEC6C8A1B2B6C673B389B690EC56547D1B25B0

## APK de evaluación anterior a los paneles

[Descargar ESUCAR EFT 1.1](entregables/eft/ESUCAR-EFT-1.1.apk). Esta edición firmada se instala en paralelo con la 1.0. Usa el identificador cl.duoc.tutorvirtual.eft y conexión directa a Supabase. La rama conserva cl.duoc.tutorvirtual al compilar. La clave de evaluación eft.jks se mantiene fuera de Git en work/firma del entorno de preparación.

SHA-256 del APK: BD31E622276A2ED2646922AB69FF7B015464AB11B4B48A3B36F3381082AE2C25
