# Notas de versión — Tutor Virtual ESUCAR v1.0 (candidata académica)

**Fecha de preparación:** 4 de diciembre de 2026  
**Estado:** versión candidata, no publicada como GitHub Release  
**Versión del proyecto:** `versionName 1.0` · `versionCode 1`  
**Android mínimo:** API 26 (Android 8.0)  
**Application ID:** `cl.duoc.tutorvirtual`  
**Distribución:** pendiente de autorización institucional para uso de escudo e identidad

## Novedades principales

- Inicio de sesión para estudiantes y profesores guía con Supabase Auth.
- Consulta de hitos académicos, FAQ y calendario institucional a través de API REST/ PostgreSQL.
- Registro persistente de avances según el usuario autenticado.
- Adjuntos PDF/JPG/PNG en Storage privado, con tamaño máximo de 10 MB.
- Entrega a revisión, observaciones, reenvío de versión y aprobación por docente asignado.
- Historial de comentarios y documentos en las pantallas de estudiante y profesor.
- Interfaz adaptable a tablet, modo claro/oscuro e iconografía institucional.

## Evidencias disponibles

- CI de GitHub Actions: `testDebugUnitTest`, `assembleDebug` y `assembleRelease` exitosos en la rama de integración.
- Prueba de seguridad sintética: cuatro identidades con permisos diferenciados y comprobaciones HTTP de autorización, RLS y Storage, ejecutadas en proyecto de ensayo. Se comunicó salida `OK Matriz completa`.
- Android Lenovo: la primera variante Release optimizada cerraba al iniciar con `IllegalAccessError`; tras desactivar temporalmente optimización R8, el equipo verificó firma con `apksigner`, instalación y apertura de la versión corregida.
- El equipo reportó siete comprobaciones funcionales satisfactorias en la Lenovo, incluyendo consulta de dos PDF y de su historial de aprobación.

**No se dispone todavía en Git de un hash SHA-256 certificado del APK final ni de una copia del APK firmado.** Ambas verificaciones deben realizarse sobre los bytes del archivo que se distribuirá, no sobre un APK genérico del CI.

## Limitaciones y pendientes

1. **No fusionado** a `development`: PR #9 continúa como borrador en revisión.
2. **No publicado**: el repositorio es público y el escudo de la Escuela requiere autorización para distribuirlo.
3. R8 continúa desactivado temporalmente hasta investigar la incompatibilidad `IllegalAccessError`.
4. Persisten advertencias de seguridad de Supabase sujetas a revisión específica antes de producción.
5. Subida de Storage + metadata no es transacción atómica; faltan limpieza de archivos temporales y control de archivos huérfanos.
6. Una prueba de aceptación manual no reemplaza pruebas de penetración ni pruebas instrumentadas exhaustivas en múltiples dispositivos.

## Procedimiento de entrega

1. Ejecutar el verificador de `tools/Verify-EsucarRelease.ps1` sobre el APK firmado **exacto** que se copiará al usuario final.
2. Guardar en acta solo huella SHA-256, tamaño, `applicationId`, `versionCode`, resultado de verificación y huella del certificado (no claves privadas).
3. Revisar PR #9 y cualquier actualización pendiente, sin fusionar por accidente.
4. Contar con autorización para el nombre, el escudo y la difusión.
5. Si se aprueba la publicación, crear GitHub Release con etiqueta revisada y adjuntar manualmente el APK firmado validado. No adjuntar `.jks`, contraseñas, tokens ni archivos personales.
