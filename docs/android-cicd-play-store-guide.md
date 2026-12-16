# Guía de CI/CD para Android y Google Play (`Lift`)

Si vienes de proyectos web (Vercel, Netlify, Docker, AWS/Cloudflare), el flujo en Android con **GitHub Actions** sigue exactamente la misma lógica, con dos diferencias clave:
1. En lugar de compilar un bundle JS y desplegar a un servidor, compilas un **Android App Bundle (`.aab`)** firmado con tu **Upload Keystore (`.jks`)**.
2. Para autenticarte con Google Cloud sin descargar llaves JSON estáticas, se usa **Workload Identity Federation (OIDC)** —igual que el OIDC de GitHub Actions con AWS IAM o Cloudflare—: GitHub emite un token efímero por cada corrida y Google lo intercambia por credenciales temporales válidas solo unos minutos.

---

## 1. Equivalencia rápida: Web CI/CD vs Android CI/CD

| Etapa | Proyecto Web | Proyecto Android (`Lift`) |
| :--- | :--- | :--- |
| **CI (PR / push)** | `npm test && npm run lint && npm run build` | `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:lintVitalRelease :app:assembleDebug` |
| **Artefacto de release** | `dist/` o imagen Docker | `app/build/outputs/bundle/release/app-release.aab` |
| **Firma de release** | N/A | **Upload Keystore** (`.jks`, alias y contraseñas) vía env vars / GitHub Secrets |
| **Auth sin llaves (OIDC)** | `aws-actions/configure-aws-credentials` (OIDC) | `google-github-actions/auth@v2` + **Workload Identity Federation** |
| **Staging / Preview** | Preview URL | Track **Pruebas internas (`internal`)** en Play Console |
| **Producción** | Deploy a `main` | Track **`production`** (recomendado subir como `draft` o promover desde `internal`) |

---

## 2. Cómo funciona la firma en Android (`Play App Signing`)

Google Play usa dos llaves distintas:
- **App Signing Key**: la guarda Google Play de forma segura y firma el APK final que descargan los usuarios.
- **Upload Key (tu `.jks`)**: es la llave privada con la que tú (o GitHub Actions) firmas el `.aab` para demostrar que el build viene de ti.

En [app/build.gradle.kts](../app/build.gradle.kts) ya quedó configurada la firma **sin secretos en el código**:
- En CI lee variables de entorno (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
- En local puede leer `keystore.properties` (ignorado en `.gitignore`), o compilar sin firmar cuando solo corres pruebas.

---

## 3. Workflows creados en este repositorio

1. **CI continuo** ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml))
   - Corre en cada `push` y `pull_request` hacia `master`.
   - Ejecuta unit tests, compilación de `androidTest`, `lintVitalRelease` y `assembleDebug`.
2. **Release a Google Play** ([`.github/workflows/release.yml`](../.github/workflows/release.yml))
   - Corre al hacer push de un tag semántico (`git tag v1.2.0 && git push origin v1.2.0`) o manualmente desde la pestaña **Actions → Run workflow** (eligiendo `track` y `status`, por defecto `internal` y `draft`).
   - Ejecuta tests y lint, decodifica el keystore temporalmente en `$RUNNER_TEMP`, compila el `.aab` firmado, verifica que las librerías `.so` de 64 bits cumplan alineación **16 KB + PT_GNU_RELRO**, guarda el `.aab` como artefacto, solicita credenciales efímeras con `google-github-actions/auth@v2` (`id-token: write`) y lo sube a Play Console con las notas de [`distribution/whatsnew/`](../distribution/whatsnew/).

---

## 4. Configuración única: Workload Identity Federation + GitHub Secrets (`Eugene1805/Lift`)

No descargues ninguna llave `.json` de la Service Account. Configura esto una sola vez:

### Paso A: Habilitar APIs y crear la Service Account en Google Cloud
1. En **Google Cloud Console**, selecciona el proyecto vinculado a tu Play Console y anota tu **Project ID** y **Project Number** (ambos aparecen en la tarjeta de bienvenida de Cloud Console).
2. Habilita estas 3 APIs (**APIs & Services → Enable APIs**):
   - **IAM Service Account Credentials API** (`iamcredentials.googleapis.com`)
   - **Security Token Service API** (`sts.googleapis.com`)
   - **Google Play Android Developer API** (`androidpublisher.googleapis.com`)
3. Ve a **IAM & Admin → Service Accounts → Create Service Account** (por ejemplo `github-play-release`), sin asignarle roles amplios en GCP y **sin crear ninguna JSON key**. Copia su correo (`github-play-release@<PROJECT_ID>.iam.gserviceaccount.com`).

### Paso B: Vincularla en Google Play Console
1. Ve a **Google Play Console → Users and permissions → Invite new users**.
2. Pega el correo de la Service Account (`github-play-release@<PROJECT_ID>.iam.gserviceaccount.com`).
3. En **App permissions**, agrega **`Lift`** y activa permisos de **Releases** (crear y editar borradores / publicar en tracks de prueba).

### Paso C: Crear Workload Identity Pool + GitHub OIDC Provider
Puedes hacerlo desde **IAM & Admin → Workload Identity Federation** en la consola web, o directo con **Cloud Shell**:

```bash
# Sustituye <PROJECT_ID> y <PROJECT_NUMBER> por los de tu proyecto
PROJECT_ID="<PROJECT_ID>"
PROJECT_NUMBER="<PROJECT_NUMBER>"
SA_EMAIL="github-play-release@${PROJECT_ID}.iam.gserviceaccount.com"

# 1. Crear el Pool
gcloud iam workload-identity-pools create "github-pool" \
  --project="${PROJECT_ID}" \
  --location="global" \
  --display-name="GitHub Actions Pool"

# 2. Crear el Provider OIDC apuntando solo a tu repo Eugene1805/Lift
gcloud iam workload-identity-pools providers create-oidc "github-provider" \
  --project="${PROJECT_ID}" \
  --location="global" \
  --workload-identity-pool="github-pool" \
  --display-name="GitHub Actions Provider" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  --attribute-mapping="google.subject=assertion.sub,attribute.actor=assertion.actor,attribute.repository=assertion.repository" \
  --attribute-condition="assertion.repository == 'Eugene1805/Lift'"

# 3. Permitir que solo Eugene1805/Lift pueda usar esa Service Account
gcloud iam service-accounts add-iam-policy-binding "${SA_EMAIL}" \
  --project="${PROJECT_ID}" \
  --role="roles/iam.workloadIdentityUser" \
  --member="principalSet://iam.googleapis.com/projects/${PROJECT_NUMBER}/locations/global/workloadIdentityPools/github-pool/attribute.repository/Eugene1805/Lift"
```

> Si lo prefieres desde la UI web en **IAM & Admin → Workload Identity Federation → Create Pool**:
> - Tipo de proveedor: **OpenID Connect (OIDC)**, Issuer URL: `https://token.actions.githubusercontent.com`
> - **Attribute mapping**: `google.subject` ← `assertion.sub`, `attribute.repository` ← `assertion.repository`
> - **Attribute condition**: `assertion.repository == 'Eugene1805/Lift'`
> - Luego pulsa **Grant access → Grant access using service account impersonation**, selecciona `github-play-release` y en atributo elige `repository` = `Eugene1805/Lift`.

### Paso D: Agregar los 6 GitHub Secrets (`Eugene1805/Lift`)
Ve en GitHub a **Settings → Secrets and variables → Actions → New repository secret**:

1. **Para Workload Identity (2 secrets — NO son contraseñas ni llaves privadas):**
   - `GCP_WORKLOAD_IDENTITY_PROVIDER`:
     `projects/<PROJECT_NUMBER>/locations/global/workloadIdentityPools/github-pool/providers/github-provider`
   - `GCP_SERVICE_ACCOUNT`:
     `github-play-release@<PROJECT_ID>.iam.gserviceaccount.com`
2. **Para firmar el `.aab` (4 secrets):**
   - `ANDROID_KEYSTORE_BASE64`: convierte tu `.jks` local a Base64 en PowerShell:
     ```powershell
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("RUTA\A\TU\upload-keystore.jks")) | Set-Clipboard
     ```
   - `ANDROID_KEYSTORE_PASSWORD`: contraseña del keystore.
   - `ANDROID_KEY_ALIAS`: alias de tu llave de subida.
   - `ANDROID_KEY_PASSWORD`: contraseña del alias.

---

## 5. Flujo recomendado para cada versión nueva

1. Actualiza `versionCode` (siempre mayor que el anterior en Play Console) y `versionName` en [`app/build.gradle.kts`](../app/build.gradle.kts).
2. Actualiza las notas (`<= 500` caracteres cada archivo) en:
   - `distribution/whatsnew/whatsnew-es-ES`
   - `distribution/whatsnew/whatsnew-es-419`
   - `distribution/whatsnew/whatsnew-en-US`
3. Haz commit, push a `master` y lanza desde **GitHub → Actions → Release to Google Play → Run workflow** con `track: internal` y `status: draft` (cero riesgo de publicar por accidente).
4. Prueba el build en pruebas internas y promuévelo a producción en Play Console cuando esté listo.
