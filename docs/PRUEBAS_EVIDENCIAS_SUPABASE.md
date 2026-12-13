# Hito 3 · Evidencias reales y revisión docente

## Situación

Este cambio introduce el circuito **estudiante → documento → Supabase Storage → docente asignado → revisión → estudiante**. Las APIs utilizan el JWT de la cuenta que inició sesión. No se envían service_role ni contraseñas de base de datos en el APK.

### Obligatorio antes de probar

Ejecutar **una vez** en el SQL Editor de Supabase la migración:

`supabase/migrations/202612040004_esucar_evidence_permissions.sql`

Esta migración limita nuevas subidas a `NOT_STARTED`, `IN_PROGRESS`, `OBSERVED`, conserva el bucket privado `evidence`, incorpora borrado del objeto/metadata solo mientras la entrega es editable, y bloquea que estudiantes modifiquen una entrega en `SUBMITTED` o `APPROVED`. Es importante aplicarla antes de probar las cargas.

### Prueba manual real con cuenta de estudiante

1. Abrir un hito y marcar «En desarrollo» si aún no existe su registro `submission`.
2. Elegir «Adjuntar PDF o imagen», seleccionar un archivo de prueba PDF, JPEG o PNG de menos de 10 MB. No cargar información sensible de personas reales.
3. Ver el mensaje de confirmación **solo si la API acepta objeto y metadatos**.
4. Comprobar en Supabase que `storage.objects` contiene una ruta `<uid>/<submission_id>/<uuid>.pdf` (o .jpg/.png) bajo `evidence` y `public.submission_files` contiene el registro.
5. Pulsar «Abrir» para verificar la descarga privada y la apertura en el visor Android.
6. Enviar a revisión con «Enviar a revisión» (esto cambia `submissions.status`; no garantiza formalmente que se adjuntara un archivo porque el MVP permitía envíos sin archivo).

### Prueba de docente

1. Iniciar sesión con la cuenta de profesor guía **asignado** al estudiante.
2. Ir a «Revisiones», abrir el archivo del estudiante y comprobar contenido.
3. Registrar «Observar» con un comentario.
4. Volver a iniciar sesión con el estudiante. Debe ver ese comentario en «Historial de evaluaciones» y poder adjuntar una versión nueva.
5. Enviar nuevamente a revisión y aprobar desde la cuenta docente.
6. Comprobar que ya no es posible editar una entrega aprobada.

### Prueba de autorización pendiente (obligatoria antes de publicar)

- Usar el JWT de un **estudiante** para llamar a `rpc/submit_review`, con un `submission_id` propio. Resultado esperado: 403 / código SQL 42501; sin nuevos registros en `reviews`.
- Usar un **profesor no asignado** para intentar leer el archivo del estudiante: debe recibir denegación/404, sin bytes.
- Con el **estudiante B**, verificar que no puede consultar `public.submission_files` ni descargar el objeto de A.
- Al estar `SUBMITTED` o `APPROVED`, intentar la subida: debería ser rechazada por RLS; el estado no debe cambiar por una petición del estudiante.
- Revisar que un usuario anónimo no puede leer objetos del bucket `evidence`.
- Registrar evidencias sin almacenar JWT, contraseñas ni documentos reales en capturas o logs.

### Comprobación SQL para el administrador

```sql
select id, submission_id, student_id, file_name, mime_type, byte_size, uploaded_at
from public.submission_files order by uploaded_at desc limit 20;

select submission_id, teacher_id, decision, comment, reviewed_at
from public.reviews order by reviewed_at desc limit 20;
```

**No ejecutar estos comandos desde la app**: el SQL Editor usa una sesión administrativa. Las restricciones RLS se deben verificar a través de sesiones de usuario autenticadas, no con el editor SQL elevado.

### Limitaciones reales

- La subida y el registro de metadatos ocurren en solicitudes separadas. Hay intento de eliminación compensatoria si el registro falla; ante desconexiones pueden quedar objetos huérfanos. Se necesita tarea de reconciliación en backend antes de usar en producción.
- La descarga crea un archivo temporal dentro del almacenamiento privado de la app, accesible mediante FileProvider a un visor externo. Hace falta política de limpieza de archivos temporales y revisión de aplicaciones externas para documentos sensibles.
- No incluye todavía control de versiones completo, anotaciones sobre PDF, firma electrónica ni notificaciones al profesor.
- **Compilar no prueba conectividad ni políticas RLS.** Son pruebas manuales explícitas.
