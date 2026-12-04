-- ESUCAR | Endurecimiento de evidencia privada (Hito 3).
-- Ejecutar en Supabase SQL Editor tras 202612030001_esucar_core.sql.
-- No crea usuarios ni elimina datos existentes.
begin;

-- Los estudiantes solo pueden adjuntar evidencias mientras la entrega
-- se puede editar. Está prohibido adjuntar en SUBMITTED o APPROVED.
drop policy if exists files_insert on public.submission_files;
create policy files_insert on public.submission_files
  for insert to authenticated with check (
    student_id = (select auth.uid())
    and file_name <> ''
    and length(file_name) <= 160
    and storage_path ~ '^[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\.(pdf|jpg|png)$'
    and exists (
      select 1 from public.submissions s
      where s.id = submission_id
        and s.student_id = (select auth.uid())
        and s.status in ('NOT_STARTED','IN_PROGRESS','OBSERVED')
    )
    and storage_path like ((select auth.uid())::text || '/' || submission_id::text || '/%')
  );

-- El borrado queda limitado al propio estudiante mientras la entrega
-- sea editable. Se usa también para recuperarse de fallos parciales.
grant delete on public.submission_files to authenticated;
drop policy if exists files_delete_own on public.submission_files;
create policy files_delete_own on public.submission_files
  for delete to authenticated using (
    student_id = (select auth.uid())
    and exists (
      select 1 from public.submissions s
      where s.id = submission_id
        and s.student_id = (select auth.uid())
        and s.status in ('NOT_STARTED','IN_PROGRESS','OBSERVED')
    )
  );

drop policy if exists esucar_upload_own on storage.objects;
create policy esucar_upload_own on storage.objects
  for insert to authenticated with check (
    bucket_id = 'evidence'
    and split_part(name, '/', 1) = (select auth.uid())::text
    and name ~ '^[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\.(pdf|jpg|png)$'
    and exists (
      select 1 from public.submissions s
      where s.id::text = split_part(name, '/', 2)
        and s.student_id = (select auth.uid())
        and s.status in ('NOT_STARTED','IN_PROGRESS','OBSERVED')
    )
  );

drop policy if exists esucar_delete_own on storage.objects;
create policy esucar_delete_own on storage.objects
  for delete to authenticated using (
    bucket_id = 'evidence'
    and split_part(name, '/', 1) = (select auth.uid())::text
    and exists (
      select 1 from public.submissions s
      where s.id::text = split_part(name, '/', 2)
        and s.student_id = (select auth.uid())
        and s.status in ('NOT_STARTED','IN_PROGRESS','OBSERVED')
    )
  );

-- La política esucar_read_assigned existente sigue controlando la
-- lectura para estudiantes propietarios y docentes asignados.
commit;

-- Validar manualmente con estudiante y docente:
-- 1. Propietario carga un archivo, lo ve en metadata y Storage.
-- 2. Estudiante ajeno no obtiene metadata ni bytes.
-- 3. Docente asignado sí lo obtiene.
-- 4. Un estudiante NO puede usar RPC submit_review.
