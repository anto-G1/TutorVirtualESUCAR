-- Tutor Virtual ESUCAR | Hito 3
-- Migración inicial. Ejecutar UNA vez en una instancia propia de Supabase.
-- Cuenta pública del cliente: SOLO publishable/anon. NUNCA service_role en Android.
create extension if not exists pgcrypto;

create table public.academic_programs (
  id bigint generated always as identity primary key,
  code text unique not null, name text not null,
  cohort text not null, source_document text not null,
  active boolean not null default true
);
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'Usuario',
  role text not null default 'STUDENT' check (role in ('STUDENT','TEACHER')),
  program_id bigint references public.academic_programs(id),
  created_at timestamptz not null default now()
);
create table public.tutor_assignments (
  teacher_id uuid not null references public.profiles(id),
  student_id uuid not null references public.profiles(id),
  primary key (teacher_id,student_id),
  check (teacher_id <> student_id)
);
create table public.milestones (
  id bigint generated always as identity primary key,
  program_id bigint not null references public.academic_programs(id),
  position integer not null check (position > 0),
  title text not null, description text not null default '',
  due_on date, source_document text not null,
  unique (program_id,position)
);
create table public.submissions (
  id uuid primary key default gen_random_uuid(),
  student_id uuid not null references public.profiles(id),
  milestone_id bigint not null references public.milestones(id),
  status text not null default 'NOT_STARTED'
    check (status in ('NOT_STARTED','IN_PROGRESS','SUBMITTED','OBSERVED','APPROVED')),
  updated_at timestamptz not null default now(),
  unique (student_id,milestone_id)
);
create index submissions_by_student on public.submissions(student_id);
create table public.reviews (
  id uuid primary key default gen_random_uuid(),
  submission_id uuid not null references public.submissions(id),
  teacher_id uuid not null references public.profiles(id),
  decision text not null check (decision in ('APPROVED','OBSERVED')),
  comment text not null default '',
  reviewed_at timestamptz not null default now()
);
create table public.submission_files (
  id uuid primary key default gen_random_uuid(),
  submission_id uuid not null references public.submissions(id),
  student_id uuid not null references public.profiles(id),
  storage_path text not null unique,
  file_name text not null,
  mime_type text not null check (mime_type in ('application/pdf','image/jpeg','image/png')),
  byte_size integer not null check (byte_size between 1 and 10485760),
  uploaded_at timestamptz not null default now()
);
create table public.faq_entries (
  id bigint generated always as identity primary key,
  chapter text not null, question text not null, answer text not null,
  source_document text not null, source_page int,
  active boolean not null default true,
  unique (chapter,question)
);
create table public.academic_calendar (
  id bigint generated always as identity primary key,
  program_id bigint not null references public.academic_programs(id),
  title text not null, starts_on date not null, ends_on date,
  source_document text not null, note text,
  check (ends_on is null or ends_on >= starts_on)
);

-- Una cuenta nueva no puede autoproclamarse profesor.
create function public.new_auth_profile()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles(id,display_name,role)
  values(new.id,coalesce(nullif(left(new.raw_user_meta_data->>'full_name',100),''),'Usuario'),'STUDENT');
  return new;
end; $$;
create trigger esucar_new_auth_profile
after insert on auth.users for each row execute function public.new_auth_profile();

create function public.is_assigned_teacher(p_student uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists(
    select 1 from public.tutor_assignments a
    join public.profiles t on t.id=a.teacher_id and t.role='TEACHER'
    where a.teacher_id=(select auth.uid()) and a.student_id=p_student
  )
$$;

-- Permisos explícitos y RLS en todas las tablas, incluidas las auxiliares.
revoke all on public.academic_programs,public.profiles,public.tutor_assignments,
  public.milestones,public.submissions,public.reviews,public.submission_files,
  public.faq_entries,public.academic_calendar from anon,authenticated;
grant usage on schema public to authenticated;
grant select on public.academic_programs,public.profiles,public.tutor_assignments,
  public.milestones,public.submissions,public.reviews,public.submission_files,
  public.faq_entries,public.academic_calendar to authenticated;
grant insert on public.submission_files to authenticated;

alter table public.academic_programs enable row level security;
alter table public.profiles enable row level security;
alter table public.tutor_assignments enable row level security;
alter table public.milestones enable row level security;
alter table public.submissions enable row level security;
alter table public.reviews enable row level security;
alter table public.submission_files enable row level security;
alter table public.faq_entries enable row level security;
alter table public.academic_calendar enable row level security;

create policy programs_read on public.academic_programs
 for select to authenticated using(true);
create policy profiles_read on public.profiles for select to authenticated
 using(id=(select auth.uid()) or public.is_assigned_teacher(id));
create policy assignments_read on public.tutor_assignments for select to authenticated
 using(teacher_id=(select auth.uid()) or student_id=(select auth.uid()));
create policy milestones_read on public.milestones for select to authenticated using(
 exists(select 1 from public.profiles p
   where p.id=(select auth.uid()) and p.program_id=milestones.program_id)
 or exists(select 1 from public.tutor_assignments a
   join public.profiles s on s.id=a.student_id
   where a.teacher_id=(select auth.uid()) and s.program_id=milestones.program_id)
);
create policy submissions_read on public.submissions for select to authenticated
 using(student_id=(select auth.uid()) or public.is_assigned_teacher(student_id));
create policy reviews_read on public.reviews for select to authenticated using(
 exists(select 1 from public.submissions s where s.id=reviews.submission_id
   and(s.student_id=(select auth.uid()) or public.is_assigned_teacher(s.student_id)))
);
create policy files_read on public.submission_files for select to authenticated
 using(student_id=(select auth.uid()) or public.is_assigned_teacher(student_id));
create policy files_insert on public.submission_files for insert to authenticated with check(
 student_id=(select auth.uid())
 and exists(select 1 from public.submissions s
   where s.id=submission_id and s.student_id=(select auth.uid()))
 and storage_path like ((select auth.uid())::text||'/'||submission_id::text||'/%')
);
create policy faq_read on public.faq_entries for select to authenticated using(active);
create policy calendar_read on public.academic_calendar for select to authenticated using(
 exists(select 1 from public.profiles p
   where p.id=(select auth.uid()) and p.program_id=academic_calendar.program_id)
);

-- ÚNICO punto de escritura de un estado estudiantil; bloquea aprobarse a sí mismo.
create function public.set_my_submission(p_milestone_id bigint,p_status text)
returns public.submissions language plpgsql security definer set search_path = '' as $$
declare v_uid uuid:=auth.uid(); v_row public.submissions;
begin
 if v_uid is null then raise exception 'Authentication required' using errcode='42501'; end if;
 if p_status is null or p_status not in ('NOT_STARTED','IN_PROGRESS','SUBMITTED') then
   raise exception 'Teacher-only status' using errcode='42501';
 end if;
 if not exists(
   select 1 from public.profiles p
   join public.milestones m on m.program_id=p.program_id
   where p.id=v_uid and p.role='STUDENT' and m.id=p_milestone_id
 ) then raise exception 'Milestone forbidden' using errcode='42501'; end if;
 insert into public.submissions(student_id,milestone_id,status)
 values(v_uid,p_milestone_id,p_status)
 on conflict(student_id,milestone_id) do update
   set status=excluded.status,updated_at=now()
   where public.submissions.status <> 'APPROVED'
 returning * into v_row;
 if v_row.id is null then
   raise exception 'Approved submission cannot be edited' using errcode='42501';
 end if;
 return v_row;
end; $$;

-- Profesor debe tener asignación real y entregable presentado.
create function public.submit_review(p_submission_id uuid,p_decision text,p_comment text)
returns public.submissions language plpgsql security definer set search_path = '' as $$
declare v_uid uuid:=auth.uid(); v_row public.submissions;
begin
 if v_uid is null then raise exception 'Authentication required' using errcode='42501'; end if;
 if p_decision is null or p_decision not in ('APPROVED','OBSERVED') then
   raise exception 'Invalid decision' using errcode='22023'; end if;
 if length(coalesce(p_comment,'')) > 2000 then
   raise exception 'Comment too long' using errcode='22023'; end if;
 select * into v_row from public.submissions where id=p_submission_id for update;
 if v_row.id is null or not public.is_assigned_teacher(v_row.student_id) then
   raise exception 'Submission forbidden' using errcode='42501'; end if;
 if v_row.status not in ('SUBMITTED','OBSERVED') then
   raise exception 'Not submitted for review' using errcode='22023'; end if;
 insert into public.reviews(submission_id,teacher_id,decision,comment)
 values(p_submission_id,v_uid,p_decision,coalesce(p_comment,''));
 update public.submissions set status=p_decision,updated_at=now()
 where id=p_submission_id returning * into v_row;
 return v_row;
end; $$;

revoke all on function public.new_auth_profile() from public,anon,authenticated;
revoke all on function public.is_assigned_teacher(uuid) from public,anon,authenticated;
revoke all on function public.set_my_submission(bigint,text) from public,anon,authenticated;
revoke all on function public.submit_review(uuid,text,text) from public,anon,authenticated;
grant execute on function public.is_assigned_teacher(uuid) to authenticated;
grant execute on function public.set_my_submission(bigint,text) to authenticated;
grant execute on function public.submit_review(uuid,text,text) to authenticated;

-- Almacenamiento exclusivamente privado, con rutas bajo el UID propietario.
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('evidence','evidence',false,10485760,array['application/pdf','image/jpeg','image/png'])
on conflict(id) do update set public=false,file_size_limit=excluded.file_size_limit,
allowed_mime_types=excluded.allowed_mime_types;
create policy esucar_upload_own on storage.objects for insert to authenticated with check(
 bucket_id='evidence' and split_part(name,'/',1)=(select auth.uid())::text
 and exists(select 1 from public.submissions s
   where s.id::text=split_part(name,'/',2) and s.student_id=(select auth.uid()))
);
create policy esucar_read_assigned on storage.objects for select to authenticated using(
 bucket_id='evidence' and exists(select 1 from public.submissions s
   where s.id::text=split_part(name,'/',2)
   and(s.student_id=(select auth.uid()) or public.is_assigned_teacher(s.student_id)))
);

-- Datos institucionales: tres programas diferentes, SIN inventar fechas por hito.
insert into public.academic_programs(code,name,cohort,source_document) values
('ESU-19-02-IP-C-2026','Trabajo de Título I - segundo semestre','2026-2027','19.2 TRABAJO DE TITULO I.pdf'),
('ESU-20-03-IP-C-2025','Trabajo de Título I - tercer semestre','2025-2026','20.3 TRABAJO DE TÍTULO I.pdf'),
('ESU-20-04-IP-C-2025','Trabajo de Título II - cuarto semestre','2025-2026','20.4 TRABAJO DE TÍTULO II.pdf')
on conflict(code) do nothing;
insert into public.milestones(program_id,position,title,description,source_document)
select p.id, v.position,v.title,v.description,p.source_document
from public.academic_programs p join (values
('ESU-19-02-IP-C-2026',1,'Introducción a la investigación aplicada','Contextos policiales y problemas de investigación'),
('ESU-19-02-IP-C-2026',2,'Formulación del problema y objetivos','Delimitación, preguntas, objetivos y justificación'),
('ESU-19-02-IP-C-2026',3,'Marco conceptual inicial','Fuentes de información y citas APA 7'),
('ESU-20-03-IP-C-2025',1,'Introducción al estudio de casos','Modelos, tipos y fases del estudio de caso'),
('ESU-20-03-IP-C-2025',2,'Las fases del estudio de caso I','Problema, hipótesis y unidades de análisis'),
('ESU-20-03-IP-C-2025',3,'Las fases del estudio de caso II','Fuentes, instrumentos, análisis y reporte'),
('ESU-20-04-IP-C-2025',1,'Planteamiento del problema, justificación y marco teórico','Problema y búsqueda de información'),
('ESU-20-04-IP-C-2025',2,'Marco metodológico, resultados, análisis y conclusiones','Diseño, recolección, ética y análisis'),
('ESU-20-04-IP-C-2025',3,'Preparación de la defensa solemne','Material de apoyo e informe final')
) v(code,position,title,description) on v.code=p.code
on conflict(program_id,position) do nothing;
