create function public.eft_dashboard() returns jsonb
language plpgsql stable security definer set search_path='' as $$
declare actor text;
begin
 select role into actor from public.profiles where id=auth.uid();
 if actor is null or actor not in ('ADMIN','COORDINATOR') then
   raise insufficient_privilege;
 end if;
 return jsonb_build_object('people',coalesce((
 select jsonb_agg(jsonb_build_object(
 'id',p.id,'name',p.display_name,'role',p.role,'program',coalesce(g.name,''),
 'guides',coalesce((select string_agg(t.display_name,', ' order by t.display_name)
 from public.tutor_assignments a join public.profiles t on t.id=a.teacher_id
 where a.student_id=p.id and t.role='TEACHER'),''),
 'assigned',(select count(*) from public.tutor_assignments a join public.profiles s on s.id=a.student_id where a.teacher_id=p.id and s.role='STUDENT'),
 'steps',case when p.role='STUDENT' then coalesce((
 select jsonb_agg(jsonb_build_object('title',m.title,'status',coalesce(s.status,'NOT_STARTED')) order by m.position)
 from public.milestones m left join public.submissions s on s.milestone_id=m.id and s.student_id=p.id
 where m.program_id=p.program_id),'[]'::jsonb) else '[]'::jsonb end
 ) order by p.display_name,p.id)
 from public.profiles p left join public.academic_programs g on g.id=p.program_id
 where actor='ADMIN' or p.role in ('STUDENT','TEACHER')
 ),'[]'::jsonb),
 'questions',case when actor='ADMIN' then coalesce((select jsonb_agg(to_jsonb(q) order by q.id desc) from public.faq_entries q),'[]'::jsonb) else '[]'::jsonb end);
end $$;

create function public.eft_change_role(target uuid, previous_role text, new_role text) returns boolean
language plpgsql security definer set search_path='' as $$
begin
 if target=auth.uid() or not exists(select 1 from public.profiles where id=auth.uid() and role='ADMIN' for update)
 then raise insufficient_privilege; end if;
 if new_role is null or new_role not in ('STUDENT','TEACHER','COORDINATOR','ADMIN') then raise invalid_parameter_value; end if;
 update public.profiles set role=new_role where id=target and role=previous_role;
 if not found then raise exception 'Perfil desactualizado'; end if;
 return true;
end $$;

create function public.eft_manage_faq(entry_id bigint, section_name text, prompt_text text, response_text text, published boolean)
returns boolean language plpgsql security definer set search_path='' as $$
begin
 if not exists(select 1 from public.profiles where id=auth.uid() and role='ADMIN' for share)
 then raise insufficient_privilege; end if;
 if not coalesce(length(btrim(section_name)) between 1 and 200 and length(btrim(prompt_text)) between 1 and 600
 and length(btrim(response_text)) between 1 and 10000 and published is not null,false) then raise invalid_parameter_value; end if;
 if entry_id=0 then
 insert into public.faq_entries(chapter,question,answer,source_document,active)
 values(btrim(section_name),btrim(prompt_text),btrim(response_text),'Administración ESUCAR',published);
 else
 update public.faq_entries set chapter=btrim(section_name),question=btrim(prompt_text),answer=btrim(response_text),active=published
 where id=entry_id;
 if not found then raise exception 'Pregunta no encontrada'; end if;
 end if;
 return true;
end $$;
revoke all on function public.eft_dashboard(),public.eft_change_role(uuid,text,text),public.eft_manage_faq(bigint,text,text,text,boolean) from public,anon;
grant execute on function public.eft_dashboard(),public.eft_change_role(uuid,text,text),public.eft_manage_faq(bigint,text,text,text,boolean) to authenticated;
