# ESUCAR · Preparación de APK Release firmado y distribución

Estado: **candidato a publicación, no Release distribuido**.

## 0. Verificaciones antes de firmar

1. Comprobar Git limpio y sincronizado sin descartar trabajo local:
   ```powershell
   git status
   git log --oneline --left-right origin/feature/hito3-supabase-integracion...HEAD
   git ls-files -- supabase/tests/Test-SupabaseSecurity.ps1
   ```
   Si aparece un commit local sin subir, revisar `git status` y `git log` y hacer push de forma deliberada. Nunca usar `git reset --hard`.
2. GitHub Actions debe finalizar correctamente las tareas `testDebugUnitTest`, `assembleDebug` y `assembleRelease`.
3. Validar manualmente login, entrega y consulta de PDF, sesión cerrada, vista estudiante/docente, modo claro/oscuro y tablet/teléfono. El CI no prueba dispositivos reales.
4. Confirmar que `local.properties` apunta al **proyecto principal** para la compilación destinada al público, no al proyecto descartable de seguridad. El APK contiene solo URL y clave pública (publishable). **Nunca** incluir `service_role`, JWT, contraseñas o archivos .jks.

## 1. Crear clave de firma en Android Studio (equipo del desarrollador)

- `Build > Generate Signed Bundle / APK...` (nombre del menú puede variar por versión).
- Seleccionar `APK`, luego `Create new...` en Key store path si todavía no existe una clave.
- Guardar el keystore fuera del repositorio y de los directorios sincronizados públicamente. Usar contraseñas fuertes y respaldar la clave/contraseñas fuera de Git. La misma clave debe firmar actualizaciones futuras.
- Elegir el módulo `app` y la variante `release`. Android Studio debe crear un APK firmado de Release; el directorio exacto se informa en la notificación de compilación.
- **No confundir** `assembleRelease` en CI sin keystore (solo construye) con firma privada verificada.

## 2. Validación del APK final

En el computador con Android SDK, sustituir `<archivo>` por la ruta real:
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs "<archivo>.apk"
```
Si `apksigner` no está allí, identificar la versión instalada en Android SDK Manager y ajustar la ruta. La verificación debe reportar `Verified` y un certificado con la huella esperada.

Comprobar instalación en un **dispositivo de pruebas** (si la app instalada es Debug firmada con otra clave puede exigir desinstalar primero). Antes de desinstalar, respaldar cualquier dato local que corresponda; Supabase conserva los datos remotos.

Validar:
- instalación sin errores; apertura sin fallos y login;
- persistencia tras cerrar sesión y reiniciar;
- archivo de prueba con Storage privado y permisos por usuario;
- estados, revisión docente e historial;
- selector claro/oscuro, orientación vertical/horizontal y tamaño de fuente ampliado;
- ausencia de secretos en archivos de compilación y logs;
- `versionCode` y `versionName` incrementados antes de futuras actualizaciones.

## 3. Publicación gratuita mediante GitHub Releases

1. Solo cuando el equipo apruebe el PR y el APK Release firmado haya sido verificado, abrir `GitHub > Releases > Draft a new release`.
2. Crear una etiqueta de versión sobre el **commit auditado**, preferiblemente ya integrado en `development` según la estrategia del equipo.
3. Adjuntar manualmente **solo el APK Release firmado**. No adjuntar keystore ni secretos. Publicar notas con cambios, Android mínimo compatible (minSdk 26), comprobaciones, riesgos conocidos y enlace de descargas.
4. Si la app no cuenta con autorización institucional para distribuirla públicamente, **no hacer pública la descarga**. El repositorio actual es público: un Release público sería accesible a cualquier persona. Coordinar con la Escuela antes de publicar.

## 4. Límites antes de llamar al sistema «producción»

- La suite de acceso cruzado ha pasado en **Supabase Testing**; eso no reemplaza un pentest ni validación completa de la configuración del proyecto principal.
- Supabase informó advertencias sobre funciones SECURITY DEFINER y sobre la protección de contraseñas filtradas; revisar antes de despliegue institucional.
- La validación de acceso anónimo y docente ajeno debe repetirse después de cualquier cambio en las políticas RLS.
- No existe limpieza automática de todas las descargas temporales ni antivirus de adjuntos.
- La app aún conserva algunas rutas de UI heredadas no vinculadas a la API; no presentarlas como flujo integrado si no se han probado.
