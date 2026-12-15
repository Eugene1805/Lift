# Guía de CI/CD para Android y Google Play (`Lift`)

Si vienes de proyectos web (Vercel, Netlify, Docker, S3/CloudFront), el flujo en Android con **GitHub Actions** sigue exactamente la misma lógica, con dos diferencias clave:
1. En lugar de compilar un bundle JS y desplegar a un servidor, compilas un **Android App Bundle (`.aab`)** firmado con tu **Upload Keystore (`.jks`)**.
2. En lugar de publicar directo a usuarios con un `git push`, envías el `.aab` mediante la **Google Play Developer API** a un **track** (`internal`, `alpha`, `beta`, `production`) en estado **`draft`** (borrador) o **`completed`**.

---

## 1. Equivalencia rápida: Web CI/CD vs Android CI/CD

| Etapa | Proyecto Web | Proyecto Android (`Lift`) |
| :--- | :--- | :--- |
| **CI (PR / push)** | `npm test && npm run lint && npm run build` | `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintVitalRelease :app:assembleDebug` |
| **Artefacto de release** | `dist/` o imagen Docker | `app/build/outputs/bundle/release/app-release.aab` |
| **Credencial de build** | Variables `.env` | **Upload Keystore** (`.jks`, alias y contraseñas) vía env vars / GitHub Secrets |
| **Credencial de deploy** | Token de Vercel / AWS / Cloudflare | **Google Cloud Service Account JSON** vinculada en Play Console |
| **Staging / Preview** | Preview URL | Track **Pruebas internas (`internal`)** en Play Console |
| **Producción** | Deploy a `main` | Track **`production`** (recomendado subir como `draft` o promover desde `internal`) |

---

## 2. Cómo funciona la firma en Android (`Play App Signing`)

Google Play usa dos llaves distintas:
- **App Signing Key**: la guarda Google Play de forma segura y es la que firma el APK final que descargan los usuarios.
- **Upload Key (tu `.jks`)**: es la llave privada con la que tú (o GitHub Actions) firmas el `.aab` para demostrar que el build viene de ti.

En [app/build.gradle.kts](../app/build.gradle.kts) ya quedó configurada la lectura de firma **sin secretos en el código**:
- En CI lee variables de entorno (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
- En local puede leer `keystore.properties` (ignorado en `.gitignore`), o compilar sin firmar cuando solo corres pruebas.

---

## 3. Workflows creados en este repositorio

1. **CI continuo** ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml))
   - Corre en cada `push` y `pull_request` hacia `master`.
   - Ejecuta unit tests, compilación de `androidTest`, `lintVitalRelease` y `assembleDebug`.
2. **Release a Google Play** ([`.github/workflows/release.yml`](../.github/workflows/release.yml))
   - Corre al hacer push de un tag semántico (`git tag v1.2.0 && git push origin v1.2.0`) o manualmente desde la pestaña **Actions → Run workflow** (eligiendo `track` y `status`, por defecto `internal` y `draft`).
   - Ejecuta tests y lint, decodifica el keystore temporalmente en `$RUNNER_TEMP`, genera el `.aab` firmado, verifica que las librerías `.so` de 64 bits cumplan alineación **16 KB**, sube el `.aab` como artefacto de GitHub y (si existe `PLAY_SERVICE_ACCOUNT_JSON`) lo sube a Play Console con las notas de [`distribution/whatsnew/`](../distribution/whatsnew/).

---

## 4. Configuración única de los 5 GitHub Secrets

Ve a tu repositorio en GitHub: **Settings → Secrets and variables → Actions → New repository secret**, y agrega:

### A. Firma de la app (4 secrets)
1. **`ANDROID_KEYSTORE_BASE64`**: convierte tu archivo `.jks` existente a Base64 en PowerShell y cópialo al portapapeles:
   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("RUTA\A\TU\upload-keystore.jks")) | Set-Clipboard
   ```
2. **`ANDROID_KEYSTORE_PASSWORD`**: contraseña del keystore.
3. **`ANDROID_KEY_ALIAS`**: alias de tu llave de subida (el que usas en Android Studio).
4. **`ANDROID_KEY_PASSWORD`**: contraseña de ese alias.

### B. Cuenta de servicio de Google Play (1 secret)
1. En **Google Cloud Console**, crea un proyecto (o usa el vinculado a tu Play Console), habilita **Google Play Android Developer API** y crea una **Service Account** (sin roles amplios en GCP; los permisos se dan en Play Console) y descarga su clave en **JSON**.
2. En **Google Play Console → Setup / Users and permissions → Invite new users**:
   - Invita el correo de esa Service Account (`...@...iam.gserviceaccount.com`).
   - En permisos de la app **`Lift`**, activa **Releases**: crear y editar borradores / publicar en tracks de pruebas (y producción cuando estés listo).
3. Copia todo el contenido del archivo `.json` en el secret **`PLAY_SERVICE_ACCOUNT_JSON`**.

---

## 5. Flujo recomendado para cada versión nueva

1. Actualiza `versionCode` (siempre mayor que el anterior en Play Console) y `versionName` en [`app/build.gradle.kts`](../app/build.gradle.kts).
2. Actualiza las notas (`<= 500` caracteres cada archivo) en:
   - `distribution/whatsnew/whatsnew-es-ES`
   - `distribution/whatsnew/whatsnew-es-419`
   - `distribution/whatsnew/whatsnew-en-US`
3. Haz commit, push a `master` y lanza:
   - Desde GitHub **Actions → Release to Google Play → Run workflow** con `track: internal` y `status: draft` (cero riesgo de publicar por accidente).
   - Prueba el build desde Play Console y, cuando quieras lanzarlo, promuévelo de **Internal** → **Production** dentro de Play Console.
