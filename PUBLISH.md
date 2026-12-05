# Publicar Launcher Estéreo en GitHub

Checklist para publicar el proyecto. Nada de esto se ha publicado
todavía: en esta máquina no hay ninguna sesión de GitHub
(`gh auth status` dice "You are not logged into any GitHub hosts").

## Nombre sugerido

- **Cuenta de GitHub:** `TrinitMuse` (nombre visible: **Trinit Muse**).
  Los nombres de usuario de GitHub no admiten espacios, así que la
  cuenta es `TrinitMuse` y el nombre que se ve es "Trinit Muse".
- **Repositorio:** `launcher-estereo`
- **URL:** `https://github.com/TrinitMuse/launcher-estereo` (publicado, rama `main`)

## Qué hace falta de una persona (bloqueo actual)

1. Crear la cuenta de GitHub `TrinitMuse` (gratis) o entrar con una
   cuenta ya existente, y en esta máquina ejecutar `gh auth login`
   (o hacer el push desde el navegador / otra máquina con sesión).
2. Crear el repositorio público `TrinitMuse/launcher-estereo`.
3. Confirmar la licencia (ver abajo) antes de publicar.
4. Hacer el primer push, crear la Release v1.0 con el APK, y copiar
   la URL pública de `update.json` al estéreo (ver "Actualizar").

No hace falta nada más del autor original: no hay que subir nada a
Google Drive, no hace falta ninguna contraseña de Google, y el
estéreo no necesita cuenta de GitHub para actualizar (el enlace de
`update.json` es público).

## Licencia (sugerencia, NO elegida todavía)

**Sugerencia: MIT.** Es la más simple para un proyecto hecho por
diversión: permite a cualquiera usar, copiar, modificar y
redistribuir el launcher, incluso en proyectos comerciales, con la
única condición de conservar el aviso de licencia. No obliga a que
los derivados sean también abiertos (eso es lo que pediría la GPL).
Como la licencia es una decisión legal, **hay que confirmarla antes
de publicar**; hasta entonces no se ha añadido ningún archivo
`LICENSE` al repositorio. Si se prefiere que todo derivado siga
siendo abierto, la alternativa es GPL-3.0.

## Qué se publica y qué no

**Se publica (incluido en el repo):**

- `app/` — código fuente completo (Java) y recursos (layouts,
  drawables, ola `wave.png`, icono `ic_launcher.png`).
- `build.sh` — compilación sin Gradle (aapt2 + javac + d8 +
  apksigner). Quien clone el repo necesita su propio Android SDK
  (API 34, build-tools 34.0.0) y JDK 17, y adaptar las rutas de
  `build.sh` si no usa `sdk/` y `tools/` locales.
- `README.md` — documentación pública y neutra.
- `PUBLISH.md` — esta checklist.
- `update.json.example` — ejemplo del archivo de actualización, con
  `versionCode` 22 (la versión actual). Al publicar, se copia a
  `update.json` con las URLs reales (ver "Actualizar").
- `.gitignore` — excluye build, APK, clave, SDK/JDK y notas privadas.
- `LICENSE` — solo cuando se confirme la licencia (ver arriba).

**NO se publica (excluido por `.gitignore`):**

- `README-PRIVADO.md` — notas del equipo concreto para el que se
  hizo el launcher (modelo, coche, métodos de instalación propios).
- `debug.keystore` — clave de firma debug local. Publicarla
  permitiría a cualquiera firmar APKs como si fueran de este
  proyecto. La publicación debe usar su propia clave, guardada fuera
  del repositorio.
- `launcher-estereo.apk` y `launcher-estereo.apk.idsig` — el APK no
  se sube como archivo del repo; se sube como **asset de la Release**
  de GitHub.
- `build/` — artefactos intermedios de compilación.
- `sdk/` (~424 MB) y `tools/` (~319 MB) — SDK y JDK locales.

## Cómo publicar (pasos)

1. `gh auth login` (o entrar en github.com con la cuenta
   `TrinitMuse`).
2. `gh repo create TrinitMuse/launcher-estereo --public --source=. --remote=origin --push`
   (o crear el repo en la web y hacer `git push` a mano).
3. Añadir el archivo `LICENSE` con la licencia confirmada.
4. Compilar la versión a publicar: `./build.sh` (debe dar
   `versionCode 22`, `versionName 1.0`).
5. Crear la Release v1.0 en GitHub y subir `launcher-estereo.apk`
   como asset. La URL del asset será algo así:
   `https://github.com/TrinitMuse/launcher-estereo/releases/download/v1.0/launcher-estereo.apk`
   (confirmar el tag exacto al crear la Release).
6. Copiar `update.json.example` a `update.json`, poner la URL real
   del asset en `apkUrl`, el `versionCode` real y el `sha256` del APK
   (lo genera `build.sh` en `update.json.new`; sin `sha256` la v22
   se niega a actualizar), y subir `update.json` a la raíz del
   repositorio. Su URL pública será:
   `https://raw.githubusercontent.com/TrinitMuse/launcher-estereo/main/update.json`
   (confirmar la rama por defecto: `main` o `master`).

## Actualizar (después de publicar)

En el estéreo, una sola vez: **Menú → Ajustes → Actualización**,
pegar la URL pública de `update.json` (la de `raw.githubusercontent.com`
del paso 6) y tocar **Guardar enlace**. Después, cada versión nueva
solo requiere: subir el APK nuevo como asset de una Release nueva,
actualizar `update.json` en el repo con el `versionCode` nuevo, la
nueva `apkUrl` y el nuevo `sha256`, y el usuario toca **Actualizar** en el estéreo.
Android siempre pide confirmar "Instalar" una vez.

## Nota de privacidad (para añadir a la descripción del repo)

El launcher usa estos permisos, y solo para lo que se indica en el
README: ver todas las apps (`QUERY_ALL_PACKAGES`, para abrir Zlink
y las demás apps), instalar actualizaciones (`REQUEST_INSTALL_PACKAGES`),
acceso a notificaciones (solo para saber qué música está sonando,
sin leer ni guardar notificaciones), ubicación (solo para el clima,
opcional) y acceso a archivos (solo para elegir la imagen de fondo).
Sin cuentas, sin anuncios y sin enviar datos a ningún servidor.
