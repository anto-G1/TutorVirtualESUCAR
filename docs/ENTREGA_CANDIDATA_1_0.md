# Expediente de entrega — Tutor Virtual ESUCAR 1.0

**Preparación:** 4 de diciembre de 2026  
**Estado:** candidato académico validado por el equipo en dispositivo Lenovo; **no publicado**  
**Repositorio:** [anto-G1/TutorVirtualESUCAR](https://github.com/anto-G1/TutorVirtualESUCAR)  
**Rama de trabajo:** `feature/hito3-supabase-integracion`  
**Pull Request:** [#9](https://github.com/anto-G1/TutorVirtualESUCAR/pull/9) (borrador, requiere revisión)  
**Identificador:** `cl.duoc.tutorvirtual`  
**Versionado existente:** `versionCode=1`, `versionName=1.0`  
**SDK mínimo:** 26  
**Distribución:** no autorizada públicamente hasta aprobación de uso del escudo y nombre institucional.

## 1. Evidencias de aceptación comunicadas por el equipo

| Caso | Evidencia comunicada | Estado |
| --- | --- | --- |
| Compilar Debug y Release | GitHub Actions en el commit del ícono | CI: correcto |
| Firma criptográfica | `apksigner verify` con v2=true y salida 0 | Verificado mediante terminal del equipo |
| APK Release instalado | `adb install` finalizado en Lenovo | Confirmado por equipo |
| Apertura sin cierres | Tras retirar optimización R8 | Confirmado por equipo |
| Login con Supabase | Cuenta estudiante inició sesión en Release | Confirmado por equipo |
| Etapa 1 aprobada | Estado conservado tras reinicios e inicios de sesión | Confirmado por equipo |
| Descarga PDF | Dos documentos abiertos correctamente | Confirmado por equipo |
| Retroalimentación | Observación + aprobación visibles | Confirmado por equipo |
| Sesiones | Cierre/inicio sin perder avances | Confirmado por equipo |
| Perfil docente | Revisión de entregas desde la cuenta de profesor | Confirmado por equipo |
| Temas | Claro y oscuro funcionan | Confirmado por equipo |
| RLS / Storage HTTP | Suite de cuatro cuentas ficticias en Supabase Testing: `OK Matriz completa` | Confirmado por ejecución compartida |

Estos resultados provienen de capturas y pruebas realizadas por el equipo, no de una ejecución remota con ADB desde GitHub.

## 2. Registro del APK exacto a entregar

Antes de publicar o entregar, **sobre el APK firmado que YA funcionó en la Lenovo**, ejecutar:

```powershell
pwsh -NoProfile -File .\tools\Verify-EsucarRelease.ps1 -ApkPath "C:\Users\anton\AndroidStudioProjects\TutorVirtualESUCAR\app\build\outputs\apk\release\app-release.apk"
```

Guardar en el acta:
- SHA-256 completo del archivo APK (no del keystore).
- Tamaño de APK y resultado de `apksigner`.
- `applicationId`, `versionCode`, `versionName` y huella SHA-256 del certificado firmante.
- Commit asociado al código de la compilación y fecha de verificación.
- Dispositivo y versión Android utilizados.
- Resultado de prueba de actualización y apertura independiente.

**Nunca incorporar** `.jks`, contraseñas, tokens o secretos en evidencias, commits o Releases.

### Acta de verificación del APK firmado (4 de diciembre de 2026)

Verificación reportada mediante salida real de `tools/Verify-EsucarRelease.ps1` en el equipo Windows del proyecto. Corresponde al APK Release que el equipo instaló y sometió a siete comprobaciones funcionales en la Lenovo. **No se ha subido el APK a GitHub ni se ha comprobado una copia independiente**.

| Propiedad | Valor verificado por el equipo |
| --- | --- |
| Archivo | `app-release.apk` |
| Tamaño | `13.892.444` bytes |
| SHA-256 APK | `A3756759DE38CE6EB4894A00BA32CE681EB0A8741E25FEEEFD9F4F32959AE72B` |
| Application ID | `cl.duoc.tutorvirtual` |
| Versión | `1.0`, `versionCode 1` |
| Esquema firma | APK Signature Scheme v2: `true` |
| Firmantes | `1` |
| Resultado `apksigner` | `Verifies`; verificador reportó apto para pruebas de instalación |
| Código funcional de referencia | `43dcd1d` (ícono y corrección de Release, antes de los commits de documentación) |

**Control de integridad:** al copiar el APK a la carpeta de entrega, comparar su SHA-256 con el valor anterior. Si difiere, no identificarlo como este mismo candidato sin repetir la instalación y las pruebas. Conservar keystore y contraseñas fuera del repositorio.

**CI:** ejecución del commit `ee2c5ab` terminada correctamente en [GitHub Actions](https://github.com/anto-G1/TutorVirtualESUCAR/actions/runs/47281110675); comprobó pruebas unitarias y compilaciones Debug/Release, pero no firmó el APK.

## 3. Pasos de aprobación que siguen pendientes

1. Revisar el PR #9 mediante GitHub, verificar que no contiene credenciales o identificadores de usuarios reales y obtener aprobación del equipo.
2. Revisar advertencias pendientes de Supabase, especialmente permisos de funciones privilegiadas, y documentar medidas antes de uso con datos personales institucionales.
3. Obtener autorización expresa para publicar el escudo y el nombre institucional de la Escuela; sin permiso, distribuir solo a evaluadores autorizados por un canal privado.
4. Identificar el APK firmado mediante hash SHA-256 y confirmar que corresponde al que pasó todas las pruebas.
5. Una vez autorizada la difusión pública, fusionar según flujo Git aprobado y publicar GitHub Release con el APK firmado exacto. La compilación `assembleRelease` en GitHub Actions es SIN firma privada: no sirve como archivo final.
6. Evitar publicar ahora: este repositorio es público, por tanto un GitHub Release público también sería accesible públicamente.

## 4. Riesgos conocidos

- Optimización R8 desactivada temporalmente tras `IllegalAccessError` durante el arranque de Release; queda por investigar causa raíz.
- Archivo de Storage y fila de metadatos se crean mediante solicitudes distintas, sin transacción global.
- Archivos descargados temporalmente requieren política de limpieza segura.
- La aplicación requiere usuarios y roles configurados en Supabase. El APK no permite acceso a personas sin credenciales.
- Seguridad: una suite de cuatro cuentas valida controles específicos; no constituye certificación integral de protección de datos.
- El escudo institucional pertenece a la identidad de la Escuela; su uso público requiere autorización.

## 5. Archivos de respaldo

- [Notas versión 1.0](NOTAS_RELEASE_1_0.md)
- [Guía de publicación](PUBLICACION_APK_RELEASE.md)
- [Validación RLS y docentes](VALIDACION_APROBACION_Y_SEGURIDAD.md)
- [Suite automatizada](../supabase/tests/Test-SupabaseSecurity.ps1)
- [Verificador de APK](../tools/Verify-EsucarRelease.ps1)
