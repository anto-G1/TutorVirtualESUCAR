# Prueba en tablet — Tutor Virtual ESUCAR (Hito 3)

## Qué se implementó
- Pantallas de ancho >=720dp: navegación lateral (NavigationRail), contenido con ancho máximo 1060dp y, para estudiantes, hitos en lista + detalle en dos paneles.
- Ancho <720dp: navegación inferior y vista de hitos de una columna.
- FAQ y calendario consumen la API de Supabase con JWT y RLS.
- Cuando la tabla FAQ/calendario está vacía, la app informa honestamente que aún no se publicaron contenidos: NO muestra contenidos genéricos como oficiales.
- El modo claro/oscuro sigue disponible desde Perfil; no modificar los datos de sesión ni las operaciones verificadas.

## Pruebas manuales obligatorias en tablet
1. Inicio de sesión con estudiante de prueba en vertical y horizontal.
2. Verificar que aparece el rail lateral en anchos >=720dp; en tamaños menores debe haber barra inferior.
3. Abrir Hitos en tablet: seleccionar uno a la izquierda y cambiar su estado en el panel derecho. Confirmar en Supabase y después volver a iniciar sesión.
4. Cambiar el tamaño de fuente del sistema a 130-200%; comprobar que no se recortan botones, encabezados ni etiquetas.
5. Probar modo claro y modo oscuro, además de la selección Automático desde Perfil.
6. Probar FAQ: filtro por pregunta y estado vacío cuando no hay entradas aprobadas en public.faq_entries.
7. Probar Calendario: sin inventar fechas para la promoción; la tabla public.academic_calendar debe poblarse con documentos validados.
8. Iniciar sesión como docente: comprobar que las revisiones se limitan a sus alumnos asignados.
9. Usar TalkBack para revisar orden de foco y nombres de controles.

## Seguridad: prueba real de autorización pendiente
Autenticarse como estudiante mediante Supabase Auth y llamar a POST /rest/v1/rpc/submit_review con SU token de estudiante, apuntando a una entrega propia ya presentada. La función Postgres debe devolver SQLSTATE 42501 / HTTP 403 y el estado debe permanecer intacto. No enviar el JWT a ChatGPT, no registrarlo en logs y no guardarlo en GitHub. Repetir con docente NO asignado; también debe ser denegado.

## Estado del backend
La migración inicial crea tablas y políticas, pero no publica respuestas FAQ ni fechas de calendario. Registrar contenido SOLO a partir de fuentes institucionales revisadas.

## Cuidados con Git
Los cambios están en feature/hito3-supabase-integracion y el PR #9 sigue en borrador. Compilar y revisar con la tablet ANTES de fusionar a development.
