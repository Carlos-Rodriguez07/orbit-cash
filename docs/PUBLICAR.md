# Publicar una versión

## Una sola vez: crear la clave de firma
Android solo acepta actualizaciones firmadas con la misma clave. **Si se pierde, no se puede actualizar
la app**: guarda el archivo y sus contraseñas también fuera de esta computadora.

1. Desde la carpeta del proyecto, crea la clave (pide una contraseña y algunos datos):
   ```
   keytool -genkeypair -v -keystore orbitcash.jks -alias orbitcash -keyalg RSA -keysize 4096 -validity 10000
   ```
   Si no reconoce `keytool`, está en la carpeta `jbr\bin` de Android Studio.
2. Crea `keystore.properties` junto a `gradlew.bat`:
   ```
   storeFile=orbitcash.jks
   storePassword=...
   keyAlias=orbitcash
   keyPassword=...
   ```

Git ignora los dos archivos. No los quites de `.gitignore`.

## Cada versión
1. Sube `versionCode` (siempre mayor que el anterior) y `versionName` en `app/build.gradle.kts`.
2. Pasa lo que haya en "Sin publicar" de `docs/CHANGELOG.md` a la versión nueva.
3. `gradlew.bat test connectedPruebasAndroidTest`
4. Prueba la versión reducida en el celular: `gradlew.bat installEnsayo` la instala como una app aparte.
5. `gradlew.bat assembleRelease` deja el APK en `app/build/outputs/apk/release/`.
6. Etiqueta el commit: `git tag v1.0.0`.
