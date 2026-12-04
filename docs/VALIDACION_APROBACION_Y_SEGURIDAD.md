# Validación de aprobación y aislamiento de datos · ESUCAR

## 1. Alcance

Estas pruebas requieren **cuentas de ensayo** previamente creadas en Supabase, no personas reales. La autorización debe comprobarse con requests HTTP usando JWT de esas cuentas (no con SQL Editor, que tiene privilegios administrativos).

Estado a verificar: `OBSERVED → SUBMITTED → APPROVED`. Una revisión docente debe permitirse únicamente cuando el estado es `SUBMITTED`, y únicamente al profesor con asignación vigente. Ni `OBSERVED` ni `APPROVED` son estados editables por docentes sin un nuevo envío.

## 2. Preparación de la base

Ejecutar la migración `supabase/migrations/202612040005_review_resubmission_guard.sql` desde SQL Editor **después** de `202612040004_esucar_evidence_permissions.sql`. No volver a ejecutar el esquema inicial. No borrar los registros previos.

## 3. Recorrido positivo en tablet (3 cuentas de ensayo)

1. Estudiante A: abrir el hito 1 en `OBSERVED`; agregar un documento de prueba nuevo. Confirmar que la app muestra ambos archivos.
2. Estudiante A: «Enviar a revisión». Verificar estado `SUBMITTED`.
3. Profesor asignado: ver la entrega, descargar ambos archivos y aprobarla.
4. Estudiante A: volver a iniciar sesión. Debe mostrar `APPROVED`, el comentario en historial y la imposibilidad de adjuntar o modificar.
5. Estudiante B: no debe ver los documentos de A ni sus evaluaciones.

## 4. Auditoría de registros desde SQL Editor (solo lectura)

```sql
select s.id as submission_id,
       s.status,
       m.title as hito,
       count(distinct f.id) as documentos,
       count(distinct r.id) as evaluaciones
from public.submissions s
join public.milestones m on m.id = s.milestone_id
left join public.submission_files f on f.submission_id = s.id
left join public.reviews r on r.submission_id = s.id
group by s.id, s.status, m.title
order by s.id;

select r.submission_id, r.decision, r.reviewed_at,
       s.status as estado_actual
from public.reviews r
join public.submissions s on s.id = r.submission_id
order by r.reviewed_at desc
limit 15;
```

No revelar identificadores, nombres de estudiantes, documentos ni comentarios reales en capturas públicas.

## 5. Pruebas negativas por API (recomendadas)

**No reutilizar el token del profesor al probar un estudiante.** Iniciar sesión individualmente por Supabase Auth y usar exclusivamente el JWT obtenido de esa cuenta.

| Prueba | Sesión y operación | Resultado correcto |
| --- | --- | --- |
| Lectura cruzada | Estudiante B → GET `rest/v1/submission_files?student_id=eq.<UUID_A>&select=id` | Lista vacía `[]` por RLS |
| Descarga cruzada | Estudiante B → GET `storage/v1/object/authenticated/evidence/<ruta_A>` | Acceso denegado; nunca devolver PDF |
| RPC docente | Estudiante A → POST `rest/v1/rpc/submit_review` sobre entrega de ensayo propia | Error de autorización; sin evaluación nueva |
| Docente ajeno | Profesor sin asignación → misma descarga | Acceso denegado |
| Entrega cerrada | Estudiante A → intento de carga en `APPROVED` | Denegado, sin objeto ni metadatos nuevos |
| Lectura anónima | Sin JWT → GET `storage/v1/object/public/evidence/<ruta_A>` | Denegado, nunca devolver PDF |

El editor SQL administrativo **no sirve como sustituto** de estos ensayos: normalmente elude RLS. Para las llamadas HTTP usar URL y publishable key, no `service_role` ni credenciales secretas. No pegar JWT, correos personales ni contraseñas en GitHub, chats, videos o issues.

**Atención:** el test de aprobación indebida puede modificar datos si hubiera un defecto de seguridad. Ejecutarlo únicamente contra entregas sintéticas previamente respaldadas, no documentos institucionales o personales.

## 6. Estado y pendientes

La migración y la UI del profesor están implementadas en la rama. Los resultados de permisos y aprobación no se considerarán verificados hasta completar estas pruebas contra tu instancia de Supabase. La integridad Storage/PostgREST aún depende de dos operaciones separadas y no se ha implementado limpieza automática de descargas temporales.
