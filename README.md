# VL Viajero

App Android para los viajeros de Viajeros Ligeros. El viajero entra con su teléfono y el código que le da la agencia (sin cuenta) y ve su viaje: itinerario con «Ahora / Sigue», galería de fotos, qué incluye, avisos del coordinador y, sin conexión, lo último que sincronizó.

Paquete: `com.viajerosligeros.viajeros`. Datos desde Supabase (el mismo backend que el CRM y la app del coordinador).

## Stack

Kotlin, Jetpack Compose (Material 3), Navigation 3, supabase-kt (postgrest), Coil, WorkManager y Firebase Cloud Messaging. `minSdk` 24, `targetSdk` 36, Java 17.

## Sabores (flavors)

| Sabor | Backend | Nombre en el teléfono | Id de aplicación |
|---|---|---|---|
| `dev` | Supabase local | VL Viajero DEV | `….viajeros.dev` |
| `qa` | Supabase stage | VL Viajero QA | `….viajeros.qa` |
| `prod` | Supabase producción | VL Viajero | `….viajeros` |

Se pueden tener instalados los tres a la vez.

## Configuración

Crea `local.properties` en la raíz (no se sube a git) con las claves de los sabores que vayas a construir:

```properties
sdk.dir=/ruta/al/Android/Sdk
supabase.dev.url=...
supabase.dev.key=...
supabase.qa.url=...
supabase.qa.key=...
supabase.prod.url=...
supabase.prod.key=...
```

Si faltan las claves de un sabor, solo falla construir o instalar ese sabor; `dev` y las pruebas unitarias siguen funcionando. Las notificaciones push usan `app/google-services.json`, que ya viene en el repo.

## Comandos

```sh
./gradlew installDevDebug          # instalar en el teléfono o emulador
./gradlew testDevDebugUnitTest     # pruebas unitarias
./gradlew assembleQaDebug assembleProdDebug   # APK para distribuir
```

## Release

Por ahora son prereleases con builds *debug* (la firma de release y Google Play siguen pendientes):

1. Subir `versionCode` y `versionName` en `app/build.gradle.kts` en un PR y mergearlo.
2. Construir desde `main`: `./gradlew assembleQaDebug assembleProdDebug`.
3. Renombrar los APK a `vl-viajero-qa-<versión>.apk` y `vl-viajero-prod-<versión>.apk`.
4. `gh release create v<versión> --prerelease --target <sha de main>` con notas en español y los dos APK.

## Estructura

`app/src/main/java/com/viajerosligeros/viajeros/`: `data` (modelos, repositorio, sincronización sin conexión), `ui` (pantallas: acceso, viaje, itinerario, galería, incluye, avisos), `push` (FCM), `theme`, y la navegación en `MainNavigation.kt`.
