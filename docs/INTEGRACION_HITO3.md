# Integración real de Tutor Virtual ESUCAR

Esta rama evoluciona **el proyecto existente** en Kotlin/Jetpack Compose. No sustituye el repositorio ni reescribe la historia Git.

## Lo que se incorporó
- Contratos Retrofit hacia Supabase Auth/PostgREST para iniciar sesión, consultar perfil y hitos, guardar entregables y revisar estados.
- Roles STUDENT/TEACHER verificados en PostgreSQL; estudiantes no pueden asignarse roles ni aprobar sus entregas.
- Tokens cifrados con Android Keystore y desactivación de backup automático.
- Pantallas Compose para acceso, inicio, hitos, detalle de hitos y revisiones docentes.
- Migración SQL inicial con datos de los tres programas académicos proporcionados (promociones distintas).
- Workflow GitHub Actions para ejecutar pruebas y compilar la app Android.

## Preparación del backend (administrador)
1. Crear un proyecto en [Supabase](https://supabase.com/dashboard) para pruebas académicas con datos **sintéticos**.
2. Abrir **SQL Editor** y aplicar `supabase/migrations/202612030001_esucar_core.sql` **una vez**, solo en un proyecto nuevo. La migración no está preparada para reaplicarse sin verificar el estado SQL.
3. Crear cuentas desde Authentication > Users. Cada alta genera automáticamente un perfil STUDENT.
4. Identificar el programa académico requerido, luego un administrador asigna `program_id` al perfil.
5. Para la cuenta docente, solo el administrador puede actualizar `role='TEACHER'`; agregar fila a `tutor_assignments` con teacher_id/student_id. Nunca permitir que el propio usuario edite su rol.
6. Para probar la seguridad: estudiante A cambia un hito y ve el cambio al volver a entrar; estudiante B no debe acceder a ese avance; el docente asignado sí puede revisar una entrega SUBMITTED; el no asignado no.

## Configurar Android Studio
En **local.properties** (no subir a GitHub):
```properties
SUPABASE_URL=https://ID_DEL_PROYECTO.supabase.co
SUPABASE_PUBLISHABLE_KEY=CLAVE_PUBLICA_DEL_PROYECTO
```
Estas son credenciales **públicas** del cliente. Jamás colocar en Android una clave service_role ni una contraseña de administración. Se requiere HTTPS.

Sin estas variables, la app presenta explícitamente un mensaje de configuración; **no usa un login simulado**.

Ejecutar:
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```
En Windows:
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

## Pendientes que no deben confundirse con trabajo concluido
- La migración no se ha ejecutado en una instancia Supabase del equipo.
- Sin cuentas de prueba creadas y permisos reales, no se ha demostrado un login de extremo a extremo.
- Falta comprobar CI, compilación, experiencia de usuario en emulador, firma APK y distribución.
- El flujo remoto implementado cubre login, hitos y revisiones; **la carga y consulta remotas de documentos, FAQ y calendario no está integrada en la navegación nueva**.
- Esta integración es Supabase como API REST, no microservicios Spring Boot.
- Las guías y rúbricas académicas no equivalen a rúbricas de evaluación oficiales con puntajes.
- Antes de usar datos personales, es necesaria una revisión de seguridad, cumplimiento y autorización institucional.

## Procedimiento Git
Trabajar en `feature/hito3-supabase-integracion` y proponer PR contra `development`; no integrar hasta que el proyecto compile y tenga pruebas básicas. Revisar la rama en Android Studio con **Git > Fetch** y cambiar de rama cuidando los cambios locales.

## Evidencia exigida para cerrar la historia
- CI en verde; prueba de login y guardado en Supabase, más prueba de permisos con dos estudiantes y un profesor.
- Compilación, instalación y uso en dos dispositivos.
- APK Release firmado verificado y descarga pública solo tras aprobación.
