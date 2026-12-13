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
declare actor uuid;
begin
    foreach actor in array array['00000000-0000-4000-8000-000000000101'::uuid,
                                 '00000000-0000-4000-8000-000000000102'::uuid]
    loop
        perform set_config('request.jwt.claim.sub', actor::text, true);
        update public.profiles set display_name = 'Cuenta sintética' where id = actor;
        if not found then raise exception 'No se pudo actualizar el perfil propio'; end if;
        update public.profiles set display_name = 'Fuera de alcance'
            where id = '00000000-0000-4000-8000-000000000104';
        if found then raise exception 'Se modificó un perfil ajeno'; end if;
        begin
            update public.profiles set role = 'ADMIN' where id = actor;
            raise exception 'El cliente pudo elevar su rol';
        exception when insufficient_privilege then null;
        end;
        begin
            insert into public.institutional_calendar_events
                (title, starts_on, ends_on, source_document, note, academic_year)
            values ('Denegado EFT', '2027-02-01', '2027-02-01', 'Gestión ESUCAR', '', 2027);
            raise exception 'Un rol sin gestión creó un evento';
        exception when insufficient_privilege then null;
        end;
    end loop;
end
$$;

do $$
declare event_id bigint;
begin
    perform set_config('request.jwt.claim.sub', '00000000-0000-4000-8000-000000000103', true);
    insert into public.institutional_calendar_events
        (title, starts_on, ends_on, source_document, note, academic_year)
    values ('Evento sintético EFT', '2027-02-01', '2027-02-01', 'Gestión ESUCAR', '', 2027)
    returning id into event_id;
    update public.institutional_calendar_events set note = 'Cambio de coordinación' where id = event_id;
    if not found then raise exception 'Coordinación no pudo editar'; end if;
    delete from public.institutional_calendar_events where id = event_id;
    if found then raise exception 'Coordinación pudo eliminar'; end if;

    perform set_config('request.jwt.claim.sub', '00000000-0000-4000-8000-000000000101', true);
    if not exists (select 1 from public.institutional_calendar_events where id = event_id) then
        raise exception 'Estudiante no pudo leer el evento publicado';
    end if;
    update public.institutional_calendar_events set note = 'Cambio denegado' where id = event_id;
    if found then raise exception 'Estudiante pudo editar un evento'; end if;

    perform set_config('request.jwt.claim.sub', '00000000-0000-4000-8000-000000000104', true);
    update public.institutional_calendar_events set note = 'Cambio de administración' where id = event_id;
    if not found then raise exception 'Administración no pudo editar'; end if;
    delete from public.institutional_calendar_events where id = event_id;
    if not found then raise exception 'Administración no pudo eliminar'; end if;
    delete from public.institutional_calendar_events where source_document <> 'Gestión ESUCAR';
    if found then raise exception 'Administración pudo eliminar registros documentales'; end if;
end
$$;
rollback;
