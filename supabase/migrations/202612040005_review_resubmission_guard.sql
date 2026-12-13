-- ESUCAR | Endurecimiento del ciclo de revisión académica.
-- Ejecutar después de 202612040004_esucar_evidence_permissions.sql.
-- No modifica entregas, comentarios ni documentos existentes.
begin;

-- Un docente solo puede evaluar una entrega ENVIADA. Si está OBSERVED,
-- debe esperar a que el estudiante entregue una versión corregida.
create or replace function public.submit_review(
  p_submission_id uuid, p_decision text, p_comment text
)
returns public.submissions
language plpgsql security definer set search_path = ''
as $esucar_review$
declare
  v_uid uuid := auth.uid();
  v_row public.submissions;
begin
  if v_uid is null then
    raise exception 'Authentication required' using errcode = '42501';
  end if;
  if p_decision is null or p_decision not in ('APPROVED','OBSERVED') then
    raise exception 'Invalid decision' using errcode = '22023';
  end if;
  if length(coalesce(p_comment,'')) > 2000 then
    raise exception 'Comment too long' using errcode = '22023';
  end if;

  select * into v_row
    from public.submissions
    where id = p_submission_id
    for update;

  if v_row.id is null or not public.is_assigned_teacher(v_row.student_id) then
    raise exception 'Submission forbidden' using errcode = '42501';
  end if;
  if v_row.status <> 'SUBMITTED' then
    raise exception 'Submission must be sent for review first'
      using errcode = '22023';
  end if;

  insert into public.reviews(submission_id,teacher_id,decision,comment)
    values(p_submission_id,v_uid,p_decision,coalesce(p_comment,''));

  update public.submissions
    set status = p_decision, updated_at = now()
    where id = p_submission_id returning * into v_row;

  return v_row;
end;
$esucar_review$;

revoke all on function public.submit_review(uuid,text,text)
  from public,anon,authenticated;
grant execute on function public.submit_review(uuid,text,text)
  to authenticated;

commit;
