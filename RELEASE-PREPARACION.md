# PULZI: preparación release (pasos 1–8)

Estado: preparación parcial. NO hay AAB/APK release firmado ni validación funcional release.

## Estado inicial y cambios

Git limpio al comenzar, rama dev/israel-perfil-integracion, ahead 33. No se cambió a desarrollo ni se hicieron commits, push o merge.
Arquitectura MVVM, Room, DataStore, Retrofit y Firebase conservadas.
compileSdk/targetSdk 37, minSdk 24, AGP 9.5.1, Gradle 9.6.0, plugins Compose/Serialization 2.2.10, KSP 2.2.10-2.0.2.
SDK instalado: android-36, android-37.0 y android-37.1 (además de versiones anteriores). Gradle usa JDK 25; reporta advertencias de fallback Kotlin JVM 24. Java de la app permanece en 11. La combinación compila debug; release todavía no está validado.
Nombre visible actual: Pulzy. Se conservan strings, manifiesto e iconos existentes (adaptables y por densidad).
El manual fue leído; sus reglas Gson no corresponden a este proyecto.

Modificados:
- app/build.gradle.kts: applicationId definitivo com.pulzi.app, namespace com.example.pulzy; debug conserva explícitamente com.example.pulzy mediante Variant API para usar el Firebase existente. Lee Properties de firma solo si están completas y existe la llave. Bloquea preReleaseBuild sin firma. Elimina packageScope limitado a bibliotecas; optimization.enable activa código, ofuscación y recursos.
- .gitignore: excluye keystore.properties, JKS, keystore, AAB y APK.

Creados:
- keystore.properties local, ignorado por Git y permisos 600; ruta absoluta correcta, alias upload, contraseñas vacías para completar personalmente.
- app/proguard-rules.pro: explica dónde están las reglas activas con AGP actual.
- app/src/release/keepRules/pulzi.keep: metadatos Retrofit. Android y las bibliotecas aportan reglas consumer; no se conservan todos los DTO ni se añaden reglas Gson.
- Este informe.

## Verificación ejecutada

- Sincronización Android Studio: correcta.
- assembleDebug y testDebugUnitTest: correctos, también tras los cambios.
- bundleRelease y assembleRelease: intentados, bloqueados por validateReleaseSigning y processReleaseGoogleServices (sin cliente com.pulzi.app).
- No existen app/build/outputs/bundle/release/app-release.aab, app/build/outputs/apk/release/app-release.apk ni mapping/release/mapping.txt.
- Firma, SHA-1/SHA-256 y ejecución de R8: pendientes. No se afirma compatibilidad funcional release.
- adb devices -l: ningún dispositivo conectado.
- git diff --check: correcto. git check-ignore confirma exclusiones; git ls-files no muestra llaves, keystore.properties ni local.properties.
- Logs HTTP de cuerpos están condicionados a BuildConfig.DEBUG; SQLite Cloud no registra credenciales.

## Acciones personales necesarias

### Firebase

1. Abre Firebase Console, proyecto pulzi-upb, Configuración del proyecto > General > Tus apps > Agregar app > Android.
2. Registra exactamente com.pulzi.app (no cambiar namespace ni paquetes Kotlin).
3. Descarga google-services.json auténtico.
4. Colócalo en app/src/release/google-services.json; crea esas carpetas si hace falta. Conserva app/google-services.json para debug. No edites package_name a mano.
5. Authentication > Sign-in method: comprueba Email/Password habilitado en este mismo proyecto.
6. Añade las huellas SHA-1/SHA-256 de upload en la nueva app Android. Si luego usas Play App Signing o proveedores que lo requieran, registra además el certificado de firma correspondiente.

### Llave y contraseñas (solo en tu terminal)

No existe ~/Claves/PULZI/upload-keystore.jks. No se generó una identidad ni contraseña ficticia.
Ejecuta personalmente:

```bash
mkdir -p ~/Claves/PULZI
chmod 700 ~/Claves/PULZI
keytool -genkeypair -v -storetype JKS \
  -keystore ~/Claves/PULZI/upload-keystore.jks \
  -alias upload -keyalg RSA -keysize 2048 -validity 10000
chmod 600 ~/Claves/PULZI/upload-keystore.jks
keytool -list -v -keystore ~/Claves/PULZI/upload-keystore.jks -alias upload
```

Introduce contraseñas y datos personales en los prompts, nunca en el chat ni argumentos del comando. Si la llave ya existe cuando ejecutes esto, primero verifícala y NO generes otra.
Completa storePassword y keyPassword en keystore.properties con un editor local; Properties interpreta escapes, por lo que una barra inversa literal debe duplicarse. Guarda dos respaldos privados y contraseñas en un gestor.

## Comandos reproducibles

gradlew no tiene permiso ejecutable actualmente; usar bash evita cambiarlo.

```bash
bash ./gradlew :app:assembleDebug
bash ./gradlew :app:testDebugUnitTest
bash ./gradlew :app:bundleRelease
bash ./gradlew :app:assembleRelease
jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
keytool -list -v -keystore ~/Claves/PULZI/upload-keystore.jks -alias upload
test -s app/build/outputs/mapping/release/mapping.txt
git check-ignore keystore.properties local.properties
git ls-files '*.jks' '*.keystore' keystore.properties local.properties
```

Exige salida jar verified y compara SHA-1 y SHA-256 completas con upload. Un certificado autofirmado puede generar advertencias de confianza; eso no reemplaza comparar las huellas. Guarda mapping.txt junto al paquete de esa compilación.

## Prueba funcional pendiente

Arranca un AVD Android 16/API 36 o superior desde Device Manager, o conecta teléfono con depuración USB autorizada. Instala:

```bash
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/release/app-release.apk
~/Library/Android/sdk/platform-tools/adb shell am start -n com.pulzi.app/com.example.pulzy.MainActivity
~/Library/Android/sdk/platform-tools/adb logcat -b crash -d
```

Con cuentas y datos de prueba autorizados, verifica: inicio, registro, login, logout, recuperación de contraseña, perfil, Retrofit, Room, SQLite Cloud, eventos, favoritos, reservas, navegación, restauración de sesión tras cerrar/reabrir, modo avión y reconexión, rotación y Android 16+. No uses operaciones destructivas en datos reales.
Comprueba respuestas serializadas y ausencia de cierres bajo R8. Las pruebas unitarias no sustituyen este recorrido ni validan backend real.
Pruebas Room existentes opcionales en dispositivo: bash ./gradlew :app:connectedDebugAndroidTest.

## Riesgos antes de distribución

SQLITE_CLOUD_TOKEN y LATLNG_SERVER_KEY se incrustan en BuildConfig y son extraíbles aunque estén en local.properties y ofuscados. No se ha probado que sean aptos para distribución. No colocar credenciales administrativas. Confirmar permisos mínimos y restricciones del proveedor; si son secretos de servidor deben permanecer en backend.
El README ya identifica que SQLite Cloud usa apikey y no verifica por sí mismo la identidad Firebase: se requiere autorización de servidor por UID y roles. Una clave compartida no protege datos de otros usuarios. No se modificó ni desactivó la seguridad para compilar.

## Checklist de ocho pasos

1. Parcial: applicationId release configurado; registro Firebase pendiente.
2. Verificado: versión 1 / 1.0, identidad existente y logs release conservados.
3. Parcial: sync/debug/tests correctos con herramientas existentes; release completo pendiente.
4. Parcial: R8 configurado con DSL actual y reglas acotadas; mapping y ejecución pendientes.
5. Pendiente: creación personal de llave y respaldos.
6. Parcial: Gradle, Properties y exclusiones implementados; faltan contraseñas y llave.
7. Pendiente: AAB firmado y verificación criptográfica.
8. Pendiente: APK firmado y recorrido funcional en dispositivo.

No se han completado los criterios de aceptación. Continuar después de proporcionar localmente la configuración Firebase y la llave; no compartir contraseñas con el agente.
