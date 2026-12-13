# Defensa individual de ESUCAR · ensayo de 15 minutos

Antes de entrar, deja abierta una copia local para el ejercicio, el proyecto Android, CalendarService.java, una consulta SQL y el informe de pruebas. Conecta la tablet, ejecuta Conectar-ESUCAR.ps1 en el equipo preparado y abre ESUCAR USB. Evita mostrar correos, claves, tokens y datos de alumnos. Después del cierre, mantén los cambios del ensayo fuera de GitHub.

## 0 a 2 minutos · problema y recorrido

«ESUCAR permite que el estudiante consulte hitos y adjunte evidencias, y que el profesor revise el avance. Coordinación gestiona el calendario y Administración puede además eliminar eventos». Muestra la pantalla de gestión y distingue lo que realmente ves en cada perfil. Si falta un programa, explica por qué no hay hitos. No uses datos de estudiantes reales en la exposición.

## 2 a 5 minutos · arquitectura y demostración

Sigue un evento desde ManagedCalendar.kt al ViewModel y EsucarRepository.kt. Abre EsucarApi.kt y CalendarService.java. Explica que el servicio Spring Boot valida el evento y reenvía la petición con el token del usuario a Supabase. La edición USB utiliza HTTPS por el puerto 18443. La edición portátil consulta Supabase directamente. /estado solo prueba que el servicio responde.

Con Administración crea un evento ficticio con título único, actualiza la nota y recarga. Muestra el resultado con esta consulta de lectura, sustituyendo el título por el que usaste.

    select title, starts_on, ends_on, note
    from public.institutional_calendar_events
    where title = 'Ensayo ESUCAR 121';

Elimina solo tu evento y repite la consulta. Explica cómo los permisos de la base limitan las operaciones aunque se modifique la interfaz.

## 5 a 8 minutos · componente validado

Practica en la copia local. Agrega una Card al formulario del calendario con un contador del título. Adapta el nombre de la variable al estado del formulario.

    Card {
        Text("Largo del título " + title.trim().length + " de 120")
    }

Comprueba que un título vacío y uno de 121 caracteres bloqueen el guardado. Comprueba el límite válido con 120. Explica dónde se valida también en Spring Boot.

## 8 a 12 minutos · cambio entre capas

Ensaya bajar el límite del título a 100 en la interfaz, el validador Kotlin y Event.fields del servidor. Cambia también el mensaje de error. Compila y reinicia el servidor de ensayo con la versión modificada. Si usas un JAR antiguo, la demostración seguirá aplicando el límite anterior. Prueba con 100 y 101 caracteres. Verifica lo persistido con la consulta anterior. Si piden modificar el esquema, usa una base de ensayo y practica una restricción CHECK (char_length(btrim(title)) between 1 and 100). Verifica antes la compatibilidad de las filas existentes. No cambies la base compartida durante el ensayo.

## 12 a 14 minutos · prueba en vivo

Desde la raíz del proyecto configurado ejecuta en PowerShell

    .\gradlew.bat :app:testDebugUnitTest --tests "*ConnectedLogicTest.brokenCalendarDoesNotHideFaq" --rerun-tasks

Ensaya antes para medir el tiempo de Gradle. Si tarda, inicia la prueba durante el bloque anterior. Abre ConnectedLogicTest.kt y explica qué falla en el doble de prueba, qué resultado se espera para las FAQ y qué aserción lo comprueba. Muestra el resultado en app/build/reports/tests/testDebugUnitTest/index.html.

## 14 a 15 minutos · resultados y límites

54 pruebas unitarias Android aprobadas. JaCoCo cubre 460 de 527 líneas en seis archivos seleccionados y 617 de 4501 en todo el módulo. Explica los dos recorridos comprobados. Con sesión abierta se cambia la clave desde Perfil. Si se olvidó, se solicita un código por correo, se verifica en la app y se define la contraseña nueva.

Antes de cerrar la entrega verifica el envío grupal y completa el formulario individual en AVA. La pauta exige ambos. No hagas cambios en GitHub después del límite.
