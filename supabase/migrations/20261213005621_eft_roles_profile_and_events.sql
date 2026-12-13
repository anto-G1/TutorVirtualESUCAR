-- Validar con usuarios sintéticos en una instancia aislada antes de desplegar.
begin;

alter table public.profiles
    add constraint profiles_eft_role_check
    check (role in ('STUDENT', 'TEACHER', 'COORDINATOR', 'ADMIN'));
alter table public.profiles drop constraint profiles_role_check;

-- El cliente solo puede modificar su propio nombre visible.
revoke update on public.profiles from public, anon, authenticated;
grant update (display_name) on public.profiles to authenticated;
create policy eft_profile_update_name on public.profiles
    for update to authenticated
    using (id = (select auth.uid()))
    with check (id = (select auth.uid())
        and char_length(btrim(display_name)) between 1 and 100);

-- Los eventos existentes conservan su origen documental y su acceso de lectura.
grant insert (title, starts_on, ends_on, source_document, note, academic_year),
    update (title, starts_on, ends_on, note, academic_year),
    delete on public.institutional_calendar_events to authenticated;

create policy eft_event_insert on public.institutional_calendar_events
    for insert to authenticated with check (
        exists (select 1 from public.profiles p
                where p.id = (select auth.uid()) and p.role in ('COORDINATOR', 'ADMIN'))
        and source_document = 'Gestión ESUCAR'
        and char_length(btrim(title)) between 1 and 120
        and char_length(note) <= 500
        and academic_year = extract(year from starts_on)
    );

create policy eft_event_update on public.institutional_calendar_events
    for update to authenticated using (
        source_document = 'Gestión ESUCAR'
        and exists (select 1 from public.profiles p
                    where p.id = (select auth.uid()) and p.role in ('COORDINATOR', 'ADMIN'))
    ) with check (
        source_document = 'Gestión ESUCAR'
        and exists (select 1 from public.profiles p
                    where p.id = (select auth.uid()) and p.role in ('COORDINATOR', 'ADMIN'))
        and char_length(btrim(title)) between 1 and 120
        and char_length(note) <= 500
        and academic_year = extract(year from starts_on)
    );

create policy eft_event_delete on public.institutional_calendar_events
    for delete to authenticated using (
        source_document = 'Gestión ESUCAR'
        and exists (select 1 from public.profiles p
                    where p.id = (select auth.uid()) and p.role = 'ADMIN')
    );

commit;
