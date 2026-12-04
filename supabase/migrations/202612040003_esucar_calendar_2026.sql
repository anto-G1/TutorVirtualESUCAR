-- ESUCAR | Calendario académico institucional 2026 (PDF oficial aportado).
-- Este calendario es GENERAL, no implica plazos individuales por asignatura o promoción.
-- Las fechas pueden ser modificadas por ESUCAR: indicación expresa del documento.
-- Por eso NO insertamos directamente en academic_calendar(program_id,...).
begin;
create table if not exists public.institutional_calendar_events (
    id bigint generated always as identity primary key,
    title text not null,
    starts_on date not null,
    ends_on date not null,
    source_document text not null,
    note text not null,
    academic_year integer not null default 2026,
    unique(title,starts_on,ends_on),
    check(ends_on>=starts_on)
);
alter table public.institutional_calendar_events enable row level security;
revoke all on public.institutional_calendar_events from anon, authenticated;
grant select on public.institutional_calendar_events to authenticated;
drop policy if exists esucar_calendar_read on public.institutional_calendar_events;
create policy esucar_calendar_read on public.institutional_calendar_events
    for select to authenticated using (true);
insert into public.institutional_calendar_events(title,starts_on,ends_on,source_document,note,academic_year)
values
  ('Estados de avance de Trabajos de Título I y II','2026-04-24','2026-04-24','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Actividad institucional 2026; consultar aplicabilidad con la jefatura de estudios.',2026),
  ('Estados de avance de Trabajos de Título I y II','2026-05-29','2026-05-29','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Actividad institucional 2026; consultar aplicabilidad con la jefatura de estudios.',2026),
  ('Informe final Trabajo de Título I y II','2026-06-19','2026-06-19','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha del calendario académico general 2026; no es una fecha individual confirmada.',2026),
  ('Exámenes semestrales','2026-07-06','2026-07-17','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo de exámenes según calendario académico general 2026.',2026),
  ('Entrega de temas Trabajo de Título II a Jefatura de Estudio','2026-07-06','2026-07-08','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo general, sujeto a la promoción y directrices de la escuela.',2026),
  ('Resultado de validación del tema a investigar','2026-07-11','2026-07-11','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha del calendario académico general 2026.',2026),
  ('Exámenes de repetición','2026-07-20','2026-07-23','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo de repetición según calendario académico general 2026.',2026),
  ('Cierre académico','2026-07-24','2026-07-24','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha general del calendario ESUCAR 2026.',2026),
  ('Estados de avance de Trabajos de Título I y II','2026-08-28','2026-08-28','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Actividad institucional 2026; consultar aplicabilidad con la jefatura de estudios.',2026),
  ('Estados de avance de Trabajos de Título I y II','2026-10-02','2026-10-02','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Actividad institucional 2026; consultar aplicabilidad con la jefatura de estudios.',2026),
  ('Informe final Trabajo de Título I y II','2026-11-06','2026-11-06','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha del calendario académico general 2026; no es una fecha individual confirmada.',2026),
  ('Defensas solemnes Trabajo de Título II','2026-11-16','2026-11-20','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo general 2026; confirmar convocatoria y horario particular.',2026),
  ('Repetición de defensas solemnes','2026-11-22','2026-11-26','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo general 2026; confirmar convocatoria particular.',2026),
  ('Exámenes semestrales','2026-12-07','2026-12-11','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo de exámenes según calendario académico general 2026.',2026),
  ('Entrega de temas Trabajo de Título II a Jefatura de Estudio','2026-12-07','2026-12-11','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo general, sujeto a la promoción y directrices de la escuela.',2026),
  ('Exámenes de repetición','2026-12-14','2026-12-17','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Periodo de repetición según calendario académico general 2026.',2026),
  ('Cierre académico','2026-12-17','2026-12-17','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha general del calendario ESUCAR 2026.',2026),
  ('Resultado de validación del tema a investigar','2026-12-18','2026-12-18','CALENDARIO ACADÉMICO 2026 ESUCAR OK_para proyecto DUOC(1).pdf','Fecha del calendario académico general 2026.',2026)
on conflict(title,starts_on,ends_on) do update set
    source_document=excluded.source_document,
    note=excluded.note,
    academic_year=excluded.academic_year;
commit;
-- Verificación: SELECT COUNT(*) FROM public.institutional_calendar_events WHERE academic_year=2026;
