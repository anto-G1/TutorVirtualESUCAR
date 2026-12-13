-- Ejecutar solamente en una instancia de ensayo con las migraciones aplicadas.
begin;
insert into auth.users(id, email) values
    ('00000000-0000-4000-8000-000000000101', 'student-eft@example.invalid'),
    ('00000000-0000-4000-8000-000000000102', 'teacher-eft@example.invalid'),
    ('00000000-0000-4000-8000-000000000103', 'coordinator-eft@example.invalid'),
    ('00000000-0000-4000-8000-000000000104', 'admin-eft@example.invalid');
update public.profiles set role = 'TEACHER' where id = '00000000-0000-4000-8000-000000000102';
update public.profiles set role = 'COORDINATOR' where id = '00000000-0000-4000-8000-000000000103';
update public.profiles set role = 'ADMIN' where id = '00000000-0000-4000-8000-000000000104';

set local role authenticated;
do $$
declare actor uuid; q bigint;
begin
 foreach actor in array array['00000000-0000-4000-8000-000000000101'::uuid,'00000000-0000-4000-8000-000000000102'::uuid] loop
 perform set_config('request.jwt.claim.sub',actor::text,true);
 begin perform public.eft_dashboard(); raise exception 'Acceso indebido'; exception when insufficient_privilege then null; end;
 end loop;
 perform set_config('request.jwt.claim.sub','00000000-0000-4000-8000-000000000103',true);
 if jsonb_array_length(public.eft_dashboard()->'people')<>2 then raise exception 'Directorio'; end if;
 begin perform public.eft_manage_faq(0,'Ejemplo','Pregunta','Respuesta',true); raise exception 'Permiso FAQ'; exception when insufficient_privilege then null; end;
 begin perform public.eft_change_role(actor,'TEACHER','ADMIN'); raise exception 'Permiso rol'; exception when insufficient_privilege then null; end;
 perform set_config('request.jwt.claim.sub','00000000-0000-4000-8000-000000000104',true);
 begin perform public.eft_change_role(auth.uid(),'ADMIN','STUDENT'); raise exception 'Cambio propio'; exception when insufficient_privilege then null; end;
 perform public.eft_change_role(actor,'TEACHER','COORDINATOR');
 if not exists(select from jsonb_array_elements(public.eft_dashboard()->'people') p where p->>'id'=actor::text and p->>'role'='COORDINATOR') then raise exception 'Rol'; end if;
 perform public.eft_manage_faq(0,'Ejemplo','Pregunta','Respuesta',true);
 q:=(public.eft_dashboard()->'questions'->0->>'id')::bigint;
 perform public.eft_manage_faq(q,'Ejemplo','Pregunta','Editada',false);
 if public.eft_dashboard()->'questions'->0->>'active'<>'false' then raise exception 'Archivo'; end if;
 perform public.eft_manage_faq(q,'Ejemplo','Pregunta','Editada',true);
end $$;
rollback;
