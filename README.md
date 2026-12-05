# Launcher Estéreo

Un launcher ligero y oscuro para pantallas Android de coche, en
horizontal. Sin anuncios, sin cuentas, sin root y sin tocar el
firmware.

**Paquete:** `com.muse.launcherestereo` · **Versión:** 1.0 (código 24)
**Archivo:** `launcher-estereo.apk` (~86 KB, firmado con clave debug)
**Compatibilidad:** Android 9 o superior (minSdk 28, targetSdk 34),
pantallas horizontales. Pensado para pantallas de unas 2000×1200, pero
se adapta a otras resoluciones horizontales.

> Estado: versión en desarrollo, probada en un solo equipo. Si algo no
> abre o no se ve bien en tu estéreo, anota el nombre exacto de la app
> o haz una foto de la pantalla para corregirlo.

## Qué hace

- **Launcher real:** aparece en los ajustes del estéreo como opción de
  launcher (normalmente en Ajustes → Pantalla → Selección de launcher).
  Como launcher principal es inmersivo automáticamente: esconde la
  barra de estado y el dock del sistema, sin botón de pantalla
  completa que encender o apagar.
- **Diseño oscuro y limpio:** fondo con una ola negra, o con la imagen
  que elijas. Mes grande, fecha y reloj en vivo en español. **El reloj
  es transparente** (sin caja detrás): el texto flota sobre el fondo
  con un halo negro que se hace más fuerte si el fondo es claro.
- **Reloj con formatos:** mantén presionada la fecha/hora para cambiar
  el formato: 24 h con segundos → 24 h sin segundos → 12 h (am/pm) →
  solo fecha → oculto (fondo limpio). Otra pulsación larga sobre el
  fondo lo trae de vuelta. El formato se guarda y sobrevive a
  reinicios.
- **Menú principal con iconos:** rejilla de iconos reales con etiqueta
  pequeña debajo. Por defecto: Zlink, Maps, Chrome, Radio FM y
  YouTube Music.
- **Menú editable y movible:** mantén presionado un icono para
  quitarlo o desinstalarlo: sale un menú con **Quitar del inicio**
  (solo lo saca del menú, la app sigue instalada) y **Desinstalar**
  (abre el instalador del sistema, que pide confirmar; si es una app
  del sistema, ofrece abrir sus ajustes para quitarle las
  actualizaciones o deshabilitarla). El botón
  **+ Agregar** abre el cajón en modo agregar: toca una app para
  ponerla en el inicio. En Ajustes → **Mover iconos, reloj y
  reproductor** entras al modo Mover: arrastra un icono con pulsación
  larga hasta otro, o toca dos iconos seguidos para intercambiarlos;
  tocar el reloj lo pasa de izquierda a derecha a centro, y tocar el
  reproductor cambia su posición. Para salir, toca Ajustes (que en
  ese modo dice "Listo") o mantén presionado el fondo. Todo se
  guarda y sobrevive a reinicios.
- **Volver al inicio con Atrás:** al abrir una app desde el menú o
  desde el cajón, Atrás vuelve al inicio del launcher (el cajón se
  cierra al abrir la app). Atrás estando ya en el inicio no saca del
  launcher: primero pliega el menú o sale del modo Mover, y si no
  hay nada que cerrar, se queda en el inicio. Dentro de cada app,
  Atrás sigue haciendo lo que esa app haga (por ejemplo, ir atrás
  en su propio historial).
- **Barra inferior plegable:** abajo solo hay un botón **Menú**. Al
  tocarlo se despliegan **Apps, Fondo, Agregar y Ajustes**; se vuelve
  a plegar al tocar Menú otra vez, al elegir una acción o al tocar el
  fondo.
- **Apps:** cajón con todas las apps instaladas, con buscador. Es una
  **rejilla de iconos** (8 columnas en horizontal) y **transparente**:
  detrás se ve el mismo fondo del inicio, **sin invertir los colores**,
  y un velo oscuro adaptativo encima, para que las apps se lean bien
  sin tapar el fondo. Las etiquetas llevan el mismo halo negro del
  reloj y los iconos una sombra suave, sin cajas grises detrás. Tocar
  una app la abre. En Ajustes → **Fondo del cajón de apps** se puede
  elegir entre **Normal** (mismo fondo, sin invertir, por defecto) e
  **Invertido** (colores invertidos); en ambos modos hay velo oscuro
  adaptativo y halo, y la elección se guarda. **Mantén presionada
  una app del cajón para desinstalarla:** sale la confirmación y se
  abre el instalador del sistema; si es una app del sistema, el
  launcher ofrece abrir sus ajustes (Desinstalar actualizaciones o
  Deshabilitar). Después de desinstalar, la app ya no aparece en el
  cajón ni en el inicio.
- **Fondo:** elige una imagen de Descargas o de la galería. Se pone de
  fondo a resolución de pantalla (sin achicarla) y los colores del
  launcher cambian solos con los colores de la imagen. Si la imagen
  es más chica que la pantalla, el launcher avisa que se verá suave
  al ampliarla: usa una imagen de al menos el tamaño de la pantalla
  para que se vea nítida. Si la imagen es muy luminosa, los iconos se
  adaptan solos como el reloj: las etiquetas llevan el mismo halo
  negro y cada icono una sombra suave proyectada, sin ninguna caja
  detrás. En Ajustes → **Sombra de iconos** se puede elegir **Suave**
  (por defecto), **Fuerte** (halo más grueso) o **Texto oscuro**
  (pastilla oscura solo detrás del texto). Mantén presionado el icono de Fondo para volver a la ola
  original.
- **Reproductor "Sonando ahora":** cuando suena música en Spotify,
  YouTube Music, Chrome o cualquier app que publique su sesión,
  aparece en el inicio: app, canción, artista y controles anterior /
  play-pausa / siguiente. Si se pausa, se queda 30 segundos por si
  vuelves a darle play, y luego se esconde solo. Si no suena nada, no
  hay reproductor. Es transparente como el reloj, sin caja detrás.
  Tocar el reproductor abre la app que está sonando; la pulsación
  larga lo oculta hasta que suene otra cosa. Necesita el permiso de
  **acceso a notificaciones** (ver "Instalar", paso 6). El launcher
  no lee ni guarda notificaciones: solo pregunta al sistema qué
  sesión de música está activa. La radio FM del estéreo casi nunca
  publica su sesión, así que con la FM el reproductor normalmente no
  muestra emisora ni canción.
- **Ajustes:** color de acento (6 colores o Auto, el que sale del
  fondo) y tamaño de iconos y texto (Chico / Mediano / Grande). Todo
  se guarda y sobrevive a reinicios.
- **Actualización en la app:** en Ajustes → **Actualización** hay un
  botón **Actualizar**. El launcher consulta un archivo `update.json`
  en el enlace configurado, compara la versión con la instalada y,
  si hay una más nueva, baja el APK y abre el instalador del sistema.
  Android **siempre pide confirmar "Instalar" una vez** (es seguridad
  del sistema, no se puede instalar en silencio). Necesita internet
  en el estéreo, por ejemplo con el hotspot del celular.
- **Cámara de reversa:** no hay botón de Cámara en el menú por
  defecto, porque en la mayoría de los estéreos la cámara de reversa
  no es una app: la dispara el equipo automáticamente al meter
  reversa, con cualquier launcher, y el launcher no puede forzar
  ese cambio. Si el estéreo tiene una app real de cámara o DVR, esa
  app aparece en el cajón "Todas las apps" y se puede agregar al
  inicio con **+ Agregar**. Si quedara un botón de Cámara de una
  versión anterior y no hay app de cámara en el equipo, al tocarlo
  el launcher avisa "La cámara de reversa se abre sola al poner
  reversa" en vez de fallar en silencio.
- **Clima** pequeño arriba (temperatura + condición, Open-Meteo).
  Necesita permiso de ubicación e internet; si no hay permiso o no
  hay red, muestra "—" y el launcher sigue funcionando normal.
- **Radio FM** abre la app de FM del estéreo (el launcher no mueve el
  sintonizador directamente).
- Sin vídeo incrustado, sin OBD, sin datos del vehículo, sin root y
  sin tocar el firmware. Un fallo del launcher no puede dañar el
  estéreo ni el coche.

## Cómo instalarlo

1. Descarga `launcher-estereo.apk` y pásalo al almacenamiento del
   estéreo (por ejemplo, con una memoria USB y el administrador de
   archivos del estéreo).
2. En el estéreo, busca el APK con el administrador de archivos y
   tócalo para instalarlo.
3. Si pide permiso, activa **"Permitir instalar apps desconocidas"**
   para esa app.
4. Instala. Luego ve a los ajustes del estéreo → **Pantalla →
   Selección de launcher** (el nombre exacto de la opción varía según
   el estéreo) y elige **Launcher Estéreo**. También puedes abrirlo
   como una app normal.
5. La primera vez te pedirá permiso de ubicación para el clima: puedes
   aceptar o denegar, el launcher funciona igual.
6. **Para el reproductor:** la primera vez sale un aviso. Ve a
   **Ajustes → Activar reproductor** → en la lista de **Acceso a
   notificaciones** activa **Launcher Estéreo** y confirma. Sin ese
   permiso Android no deja que el launcher sepa qué suena en otras
   apps y el reproductor simplemente no aparece.
   - En Android 13 o superior, si el interruptor sale en gris en una
     app instalada fuera de Play Store, primero hay que activar en la
     información de la app (tres puntos) la opción **Permitir ajustes
     restringidos**.
   - Si la cuenta de Google del estéreo está inscrita en el Programa
     de Protección Avanzada, Google bloquea instalar apps que no
     vienen de Play Store: hay que suspender temporalmente la
     inscripción para instalar y luego se puede volver a inscribir
     (la app instalada no se borra).

## Actualizar

**Como usuario:** en el estéreo, abre el launcher → **Menú →
Ajustes → Actualización → Actualizar**. Si hay versión nueva, verás
"Descargando versión nueva…" y luego el instalador del sistema:
confirma **Instalar**. Si ya tienes la última, dice "Ya tienes la
última versión". Si no hay internet, dice "Sin internet". La
actualización no es automática: hay que tocar **Actualizar** (no hay
chequeo en segundo plano, para no gastar datos).

La primera vez hay que configurar el enlace de actualización una sola
vez, en **Ajustes → Actualización**: pega el enlace del archivo
`update.json` del proyecto y toca **Guardar enlace**. El campo acepta
el enlace para compartir, el enlace directo de descarga, solo el ID
del archivo, o cualquier otra URL http(s) de `update.json`. Si pegas
el enlace del APK directo en vez del de `update.json`, el launcher lo
instala sin comparar versión.

**Como responsable de la publicación:** sube cada versión nueva así:
1. Sube `launcher-estereo.apk` al host público del proyecto y hazlo
   accesible por enlace directo.
2. Crea o actualiza un archivo `update.json` con este formato:
   ```json
   {
     "versionCode": 21,
     "versionName": "1.0",
     "apkUrl": "https://ENLACE-DIRECTO-DEL-APK",
     "notes": "Descripción corta de la versión"
   }
   ```
   En vez de `apkUrl` también se puede poner `"apkId"` con el ID del
   archivo, si el host es Google Drive.
3. Sube `update.json` al mismo host público. Los usuarios solo tienen
   que tocar **Actualizar** en el estéreo.

**Por qué enlace directo y no una API:** el actualizador no necesita
cuenta ni claves, solo internet: baja `update.json` y el APK por su
enlace directo. Si el host cambiara su formato de enlace de descarga,
el chequeo fallaría con un mensaje claro y habría que actualizar el
launcher.

## Si algo sale mal

- Si una app no abre, el launcher avisa con un mensaje y sigue
  funcionando. Anota el nombre exacto de la app en el estéreo: el
  nombre del paquete varía según el fabricante.
- Para volver al launcher de fábrica: **Pantalla → Selección de
  launcher** y elige el de fábrica, o desinstala la app. El botón RST
  del estéreo también lo reinicia sin borrar nada.

## Paquetes que prueba el botón Zlink (en orden)

`com.zjinnova.zlink`, `com.zjinnova.zlink5`, `com.syu.carlink`,
`com.tlink.carplay`, `com.carlinkit.autokit`, `com.suding.speedplay`,
`com.zlink`, `com.zjinnova.tlink`, `com.tlink`, `cn.com.zjinnova.zlink`,
`com.zlink.zlink`, `com.carlink`, `com.zlink.carplay`.
El nombre exacto varía según el fabricante del estéreo; si ninguno
coincide, el botón avisa "No está instalada: Zlink".

## Cambios

- **v24:** Ajustes de **Sombra de iconos** con tres opciones:
  **Suave** (v7, por defecto: halo y sombra suave, sin caja),
  **Fuerte** (halo radio 12 negro sólido y sombra del icono más
  marcada) y **Texto oscuro** (pastilla oscura redondeada solo
  detrás del texto de la etiqueta, sin velo de baldosa). Se aplica
  en el momento a los iconos del inicio y a los botones de acción;
  el reloj y el reproductor no cambian.
- **v23:** **desinstalar y reproductor, revisión de Claude fusionada**.
  `UninstallStatusReceiver` ahora abre el diálogo oficial de
  confirmación (`STATUS_PENDING_USER_ACTION`) al desinstalar, igual
  que el actualizador desde la v22; `ACTION_DELETE` queda solo como
  respaldo para fallos reales, y los fallos se registran en logcat
  (`LauncherUninstall`). `MediaListener` ahora vigila TODAS las
  sesiones de medios activas (comparadas por token, no por
  referencia): si una app en pausa deja de sonar y otra ya abierta
  empieza a sonar, el reproductor del inicio cambia solo a la que
  suena. Los callbacks se registran solo al conectarse el servicio
  y se quitan al desconectarse o destruirse, y los errores se
  registran en logcat (`LauncherMedia`). `MediaHub` ya estaba
  sincronizado, así que no necesitó cambios.
- **v22:** **actualizador más seguro, revisión de Claude fusionada**.
  El actualizador ahora exige solo `https`, con tope de descarga de
  5 MB, y `update.json` debe traer el `sha256` del APK: si el hash
  descargado no coincide, no se instala nada. La sesión de
  PackageInstaller queda fijada a este paquete (`setAppPackageName`)
  y usa `PendingIntent` mutable, y el receiver ya maneja
  `STATUS_PENDING_USER_ACTION`: abre el diálogo de confirmar
  "Instalar" en vez de darlo por fallido. Se mantiene el respaldo
  de la v21 (si PackageInstaller falla, se abre solo el instalador
  del sistema). El enlace directo al APK ya no vale: el enlace de
  actualización debe ser el de `update.json`. Además: manifiesto
  limpio (comentario roto y permisos que sobraban), `ApkProvider`
  devuelve nombre y tamaño del archivo, el cajón reutiliza
  etiquetas e iconos al volver, ordena con acentos en español y
  ya no se cierra por falta de memoria al cargar el fondo, y el
  clima manda las coordenadas redondeadas a 2 decimales. El
  Atrás desde el cajón sigue volviendo al cajón (v20), no al inicio.
- **v21:** **el actualizador ya no se queda mudo si falla**.
  En la v20 la actualización se descargaba bien, pero la
  instalación por PackageInstaller fallaba en el firmware ZS65
  y solo decía "No se pudo instalar la actualización", sin el
  motivo (el detalle venía vacío). Ahora, si esa ruta falla,
  el mensaje muestra el código de estado y el detalle si lo
  hay, y **se abre solo el instalador del sistema** con el APK
  ya descargado (el mismo camino con el que siempre se
  instalaron las versiones a mano). Además, antes de instalar
  se valida el APK descargado (paquete y versionCode): si está
  incompleto o corrupto, avisa y no instala nada. El cambio
  de la v20 (Atrás desde el cajón vuelve al cajón) sigue igual.
- **v20:** **Atrás desde una app abierta en el cajón vuelve al
  cajón (el menú), no al inicio**. En v15/v16 el cajón se cerraba
  (`finish`) y la app se abría en tarea nueva con
  `NEW_TASK | RESET_TASK_IF_NEEDED`, así que Atrás volvía al
  inicio. Ahora el cajón ya no se cierra ni se ponen esos flags
  al abrir desde Todas las apps: la app se abre en la misma
  tarea, encima del cajón, y Atrás vuelve al cajón de forma
  natural. El inicio no cambia: las apps abiertas desde sus
  iconos siguen con `NEW_TASK | RESET_TASK_IF_NEEDED`, así que
  Atrás desde esas sigue volviendo al inicio. El modo Agregar
  tampoco cambia: tocar una app en modo Agregar la añade al
  inicio y cierra el cajón. Tocar una app en el cajón (v19) y
  desinstalar con pulsación larga (v18) siguen igual.
- **v19:** **tocar una app en el cajón vuelve a abrirla**. La
  pulsación larga de v17 (puesta en cada baldosa para que la
  desinstalación llegara seguro) rompió el toque: la baldosa se
  volvió long-clickable y consumía el toque, así que el
  `onItemClick` del GridView jamás se disparaba y tocar una app no
  abría nada, aunque el código de lanzar estaba bien. Ahora el
  toque va en la propia baldosa (igual que en el inicio): tocar
  abre la app (o la agrega al inicio en modo Agregar) y mantener
  presionado abre Quitar/Desinstalar. El inicio no se vio afectado
  porque sus baldosas ya llevaban su propio toque desde antes.
- **v18:** **desinstalar por fin funciona para apps de usuario como
  Pixels**. En v15-v17 el launcher pedía desinstalar solo con
  `startActivity(ACTION_DELETE)` y en este equipo ese intent se perdía
  en silencio: el instalador nunca aparecía y tampoco saltaba ningún
  error, así que el respaldo nunca se disparaba. Ahora se desinstala
  por la API oficial `PackageInstaller.uninstall()` (Android 10+), que
  es la que usan los launchers: el sistema mismo muestra la
  confirmación y devuelve un estado real. Si el sistema rechaza el
  borrado, se intenta `ACTION_DELETE` y, si tampoco se puede, se abren
  los ajustes de la app. En Android 9 se usa `ACTION_DELETE`
  directamente. Lo de v17 sigue: permiso `REQUEST_DELETE_PACKAGES`,
  apps del sistema con botón para abrir sus ajustes, y pulsación larga
  fuera del modo Mover.
- **v17:** **desinstalar apps de usuario, como la galería**. Se añadió
  el permiso `REQUEST_DELETE_PACKAGES` (como StradaOS) y la pulsación
  larga del cajón ahora va en cada baldosa, no solo en el GridView, para
  que llegue seguro. Si la app es del sistema o una app del sistema
  actualizada (caso típico de la galería: Android solo deja quitar las
  actualizaciones o deshabilitarla), el launcher ya no se queda en un
  aviso sin salida: ofrece abrir los ajustes de esa app, donde Android
  sí pone Desinstalar / Desinstalar actualizaciones / Deshabilitar. Y si
  el instalador del sistema no se abre en el equipo, se abren los
  ajustes de la app como respaldo, donde el botón Desinstalar está
  siempre. En el modo Mover la pulsación larga sigue siendo arrastrar;
  para desinstalar hay que salir del modo Mover o hacerlo en el cajón.
- **v16:** **Atrás vuelve al inicio aunque la app ya estuviera
  abierta**. Todos los lanzamientos (inicio, cajón, reproductor y
  enlaces web) añaden ahora `FLAG_ACTIVITY_RESET_TASK_IF_NEEDED`
  además de `NEW_TASK`, como hace StradaOS: la app se trae a su
  pantalla inicial en vez de recorrer sus pantallas viejas con
  Atrás. Además, **"Desinstalar" ya sale también para la Radio FM**
  y cualquier icono que se resuelve por nombre: antes solo salía
  cuando el icono guardaba un paquete fijo.
- **v15:** **desinstalar apps desde el launcher** y **Atrás vuelve
  al inicio**. Mantén presionada una app en el inicio o en el cajón
  "Todas las apps": en el inicio sale un menú con "Quitar del
  inicio" y "Desinstalar"; en el cajón sale "Desinstalar". Al elegir
  desinstalar se abre el instalador del sistema, que pide confirmar;
  las apps del sistema no se pueden desinstalar (el launcher avisa)
  y el propio launcher no se puede desinstalar desde aquí. Al abrir
  una app, el cajón se cierra y las apps se abren en tarea nueva,
  así que Atrás desde la app vuelve al inicio del launcher; Atrás
  en el inicio ya no saca del launcher (primero pliega el menú o
  sale del modo Mover).
- **v13:** el botón **Cámara** sale del menú por defecto. La cámara
  de reversa se abre sola al meter reversa (la dispara el equipo, no
  una app), así que el botón no abría nada en los estéreos sin app
  de cámara. Si el equipo tiene una app real de cámara/DVR, se
  sigue pudiendo abrir desde el cajón y agregar con + Agregar; si
  no la hay, el botón no se muestra y las instalaciones anteriores
  lo pierden al actualizar. Si se toca un botón de Cámara sin app
  detrás, avisa que la reversa se abre sola.
- **v12:** preparación para publicación pública. Textos de la app y
  documentación neutralizados: sin referencias a un equipo, coche o
  persona concretos, y sin mencionar un método de descarga concreto.
  Sin cambios de funciones respecto a v11.
- **v11:** actualización en la app. En Ajustes → Actualización, botón
  **Actualizar**: baja `update.json` del enlace configurado, compara
  el versionCode y, si hay versión nueva, baja el APK y abre el
  instalador del sistema (PackageInstaller, con respaldo por
  `ACTION_VIEW` si falla). Mensajes claros para cada caso: sin enlace
  configurado, sin internet, ya actualizado, descargando, instalador
  abierto, enlace no válido, APK no válido y falta el permiso de
  instalar apps desconocidas.
- **v14:** el cajón "Todas las apps" muestra el **mismo fondo del
  inicio, sin invertir los colores** (modo Normal, por defecto), con
  velo oscuro adaptativo. En Ajustes → **Fondo del cajón de apps** se
  puede elegir entre **Normal** e **Invertido** (colores invertidos);
  la elección se guarda y se aplica al abrir el cajón.
- **v10:** el cajón "Todas las apps" pasa de lista negra a **rejilla
  de iconos transparente**, con el fondo del inicio detrás y los
  **colores invertidos** al abrirlo, más un velo oscuro adaptativo.
- **v9:** modo **Mover** (reordenar iconos, reloj y reproductor) y
  barra inferior **plegable** detrás de un solo botón **Menú**.
- **v8:** reproductor **"Sonando ahora"** (aparece y se esconde solo,
  necesita acceso a notificaciones) y Ajustes de **color de acento**
  (6 colores o Auto) y **tamaño** (Chico / Mediano / Grande).
- **v7:** sombra de las apps **como la del reloj** (solo halo y sombra
  suave, sin caja grande detrás de cada icono).
- **v6:** iconos adaptativos en fondos luminosos y **reloj
  transparente** (sin panel sólido detrás).
- **v5:** fondo a **resolución completa** (antes se cargaba a 400 px y
  se veía pixeleado al estirarlo) y aviso si la imagen elegida es más
  chica que la pantalla.
- **v4:** menú principal editable con **iconos** en rejilla, reloj con
  formatos por pulsación larga, sin botón de pantalla completa (el
  inmersivo es automático como launcher principal).
- **v3:** visibilidad de paquetes (`<queries>` + `QUERY_ALL_PACKAGES`)
  para que los botones funcionen también sin ser el launcher por
  defecto, y botón **Cámara**.

## Reconstruir

`./build.sh` (usa el JDK 17 y el SDK en `tools/` y `sdk/`, ya
incluidos). No usa Gradle: compila con aapt2 + javac + d8 + apksigner.

## Verificación hecha

- `apksigner verify`: firma válida (esquema v3).
- `aapt2 dump badging`: paquete, versión 1.0, minSdk 28, targetSdk 34.
- Manifiesto: intent-filter MAIN + HOME + DEFAULT + LAUNCHER en
  MainActivity (verificado con `aapt2 dump xmltree`).
- DEX contiene MainActivity, AllAppsActivity y los métodos de
  inmersivo, lanzamiento de apps, extracción de color y clima.

## Limitación conocida

No hay emulador Android en la máquina de desarrollo (sin KVM y con
poca RAM libre), así que la instalación y el arranque real no se
pudieron probar aquí: la primera prueba real es en un estéreo.

## Antes de publicar

Ver la checklist completa en [PUBLISH.md](PUBLISH.md): nombre del
repositorio, licencia (sugerencia, aún sin elegir), cuenta de GitHub
necesaria y cómo apuntar la actualización en la app a la URL pública
de `update.json` una vez publicado. El archivo
`README-PRIVADO.md` con las notas del equipo original **no** se
publica.

## Nota del autor

Lo hice solo porque quería mi estéreo así, a mi gusto, y por
diversión. No es un producto comercial ni está hecho para vender:
es un launcher casero, hecho poco a poco, probando cosas hasta que
quedó como yo lo quería. Si a alguien más le sirve, bienvenido sea.
