# Tutor Virtual ESUCAR · Guía de evaluación 1.2.1

## Qué instalar

| Archivo | Uso | Calendario |
|---|---|---|
| ESUCAR-USB-1.2.1.apk | Defensa con la tablet conectada al PC | Spring Boot por HTTPS local, puerto 18443 y ADB reverse |
| ESUCAR-EFT-1.2.1.apk | Prueba independiente del cable | Consulta directa a Supabase |

Ambas versiones requieren internet para iniciar sesión y consultar el servidor. Los identificadores de aplicación son distintos y cada instalación conserva sus propios datos. Para demostrar el microservicio usar ESUCAR USB. El certificado empaquetado solo confía en el servidor de prueba original para localhost. El equipo de presentación conserva los archivos de firma y el servicio local.

## Demostración

1. Conectar la tablet autorizada. En el equipo de preparación abrir el script Conectar-ESUCAR.ps1 desde su ubicación original. Verificar el túnel con adb reverse --list. Si solo está activo el servicio HTTP del puerto 8091, el APK USB aún necesita el proceso HTTPS en 18443.
2. En Coordinación ir a Inicio y Seguimiento. Mostrar el detalle de un estudiante. El porcentaje cuenta los hitos aprobados respecto de todos los hitos de los programas asignados.
3. En Calendario crear un evento de ensayo. Intentar guardar primero con fecha final anterior al inicio y comprobar la advertencia junto al campo. Guardar con fechas válidas y editarlo. Comprobar que Coordinación no puede eliminarlo. Eliminar solo el evento de prueba desde Administración.
4. En Administración mostrar Usuarios, el control de cambio de rol y las opciones de preguntas frecuentes. Usar una pregunta temporal para editar, archivar y restaurar. Mantener los roles reales sin cambios.
5. En Perfil cambiar el tema y volver a abrir la app. Como estudiante abrir un hito editable y probar Adjuntar PDF o imagen y Tomar foto. Usar material sintético. El profesor guía revisa los envíos asignados.
6. En la pantalla de acceso enviar campos vacíos y comparar dos contraseñas diferentes. La interfaz anima los mensajes de estado y el progreso. Para el registro y recuperación usar un buzón propio habilitado. Copiar el código o el enlace original de Supabase sin abrirlo, pegarlo en el campo protegido y confirmar. Si la app se cerró, usar «Ya tengo el correo» e ingresar la misma dirección. No compartir enlaces, códigos o contraseñas en la presentación.

## Pruebas y cobertura

La medición inicial registró 53 de 4.409 líneas del módulo. El informe final de la edición USB contiene **617 de 4.501 líneas (13,71 %)** en el módulo y **460 de 527 (87,29 %)** en los seis archivos que contienen ViewModel o Repository. El segundo cálculo toma todas las líneas ejecutables de esos archivos, incluidos modelos y funciones auxiliares. No sustituye la cobertura de todo el proyecto. La pauta exige 80 % de la lógica y el alcance de la medición debe explicarse al docente.

| Archivo de lógica | Líneas cubiertas | Líneas ejecutables |
|---|---:|---:|
| EsucarViewModel.kt | 172 | 191 |
| EsucarRepository.kt | 146 | 174 |
| ChileHolidays.kt | 40 | 46 |
| HitoEstadoViewModel.kt | 72 | 72 |
| ConsultasViewModel.kt | 10 | 21 |
| ContenidoRepository.kt | 20 | 23 |

Se ejecutaron 54 pruebas unitarias Android. Una de ellas es la prueba aritmética de la plantilla. Las pruebas de lógica usan almacenamiento en memoria y respuestas simuladas. AuthHttpTest valida la secuencia de solicitudes Retrofit con un servidor HTTP local, no la entrega de correos externos.

Con la compilación de pruebas 1.2 en la Lenovo TB336ZU con Android 16 pasaron seis pruebas instrumentadas, incluida una comprobación básica del paquete. Se comprobó persistencia del tema al recrear preferencias, cifrado y cierre de sesión, escritura y lectura privada de PDF, tipos del selector y cancelación simulada de cámara. Además pasaron dos pruebas interactivas, una captura real con consentimiento y una selección real mediante el gestor de archivos de Android. Tras un primer intento que agotó el tiempo, la segunda ejecución confirmó que el PDF recibido era idéntico byte por byte al documento generado. El archivo se eliminó al terminar. Se verificaron las dimensiones de la imagen y se eliminó la copia temporal. No se subió esa imagen a Storage. Queda por comprobar de extremo a extremo la subida de archivos a Storage y su lectura por el profesor.

## Reproducción en Windows

En Windows, extraer el ZIP en una ruta sin tildes ni caracteres especiales, por ejemplo C:\Proyectos\ESUCAR. El ejecutor de pruebas falló al cargar clases en la ruta de Escritorio que contiene «Móviles». Abrir la carpeta raíz en Android Studio con SDK 36 y configurar local.properties. Desde PowerShell ejecutar:

    .\gradlew.bat :app:createDebugUnitTestCoverageReport
    .\gradlew.bat :app:testDebugUnitTest --tests "*ConnectedLogicTest.brokenCalendarDoesNotHideFaq"
    .\gradlew.bat :app:connectedDebugAndroidTest --no-configuration-cache

Abrir app/build/reports/coverage/test/debug/index.html. La prueba sugerida para la defensa simula dos respuestas HTTP 503, verifica que las FAQ permanecen visibles y luego comprueba la recuperación del calendario. La prueba CameraLiveTest requiere autorización expresa y el argumento de instrumentación cameraConsent=yes.

## Compilación y firma

Configurar local.properties con sdk.dir, SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY. Para firmar, definir ESUCAR_STORE_FILE con la ruta absoluta de la JKS, ESUCAR_STORE_PASSWORD, ESUCAR_KEY_ALIAS y, si difiere, ESUCAR_KEY_PASSWORD mediante variables de entorno privadas. La clave de evaluación se conserva en work/firma/eft.jks del equipo de preparación. No publicar claves privadas. Ejecutar sin caché de configuración:

    .\gradlew.bat --no-configuration-cache -PeftEdition=portable :app:assembleRelease
    .\gradlew.bat --no-configuration-cache -PeftEdition=usb :app:assembleRelease

Copiar el resultado de app/build/outputs/apk/release antes de generar la otra edición. Sin configuración de firma se genera un APK sin firmar. Sin selector de edición se mantiene el identificador original cl.duoc.tutorvirtual. Las variantes de depuración usan un sufijo .qa para aislar los ensayos. El certificado público USB incluido no contiene la clave privada. Para desplegar en otro computador hay que preparar su servidor TLS y recompilar con su certificado público.

## Límites de verificación

Supabase aceptó el registro de prueba después de dos respuestas HTTP 429. La confirmación y el inicio de sesión funcionaron. El enlace de recuperación abrió localhost y quedó consumido. No se verificó el cambio de contraseña con ese enlace. Para futuras pruebas, mantener pulsado el botón del correo de recuperación, copiar el enlace original sin abrirlo y usar «Ya tengo el correo de recuperación» en la app. El formulario requiere el mismo correo, el enlace y la nueva contraseña dos veces. El cambio desde Perfil → Cambiar contraseña se comprobó al volver a iniciar sesión con la nueva clave. El ajuste de redirección de Supabase no se modificó. No mostrar enlaces, códigos ni contraseñas durante la defensa. Para demostrar el CRUD completo ante el docente, usar la versión USB y un evento temporal.
