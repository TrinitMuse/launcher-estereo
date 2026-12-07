package com.muse.launcherestereo;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Launcher Estéreo — launcher para pantallas Android de coche (horizontal).
 * Sin root, sin opciones de desarrollador, sin tocar el firmware.
 *
 * v24: Ajustes > "Sombra de iconos": 0 = Suave (v7, por defecto),
 * 1 = Fuerte (halo radio 12 negro sólido, elevación 10dp/6dp),
 * 2 = Texto oscuro (pastilla oscura redondeada solo detrás del texto
 * de la etiqueta, sin velo de baldosa).
 * v22: actualización más segura (fusión con Claude) — solo https, tope de tamaño, el
 * update.json debe traer sha256 y el APK debe ser de este paquete y de
 * la versión anunciada; PendingIntent mutable para PackageInstaller
 * (con UpdateInstallReceiver ya abriendo el diálogo de confirmar);
 * clima con coordenadas redondeadas y errores registrados en logcat.
 * v16: Atrás vuelve al inicio aunque la app ya estuviera abierta:
 * todos los lanzamientos añaden FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
 * (como StradaOS) además de NEW_TASK, para que la app se traiga a su
 * pantalla inicial en vez de recorrer sus pantallas viejas. Además,
 * "Desinstalar" ya sale también para la Radio FM y cualquier icono
 * que se resuelve por nombre: antes solo salía cuando el icono
 * guardaba un paquete fijo.
 * v15: desinstalar app desde el launcher (pulsación larga en el
 * inicio o en el cajón: "Desinstalar", abre el instalador del sistema
 * para confirmar) y Atrás vuelve al inicio: el cajón se cierra al
 * abrir una app y Atrás en el inicio no saca del launcher.
 * v11: actualización en la app — botón "Actualizar"
 * en Ajustes: revisa un update.json en el enlace configurado,
 * compara el versionCode y, si hay versión nueva, baja el APK y abre
 * el instalador del sistema (PackageInstaller, con respaldo por
 * ApkProvider). Android siempre pide confirmar "Instalar" una vez.
 * v9: modo Mover — reordenar los iconos del inicio (arrastrar con
 * pulsación larga o tocar dos iconos para intercambiarlos) y mover el
 * reloj y el reproductor entre posiciones predefinidas (izquierda /
 * centro / derecha, reproductor también abajo). Las posiciones se
 * guardan y sobreviven a reinicios. La fila de acciones de abajo
 * (Apps / Fondo / Agregar / Ajustes) ahora está plegada detrás de un
 * solo botón "Menú" que se despliega al tocarlo.
 * v8: reproductor "Sonando ahora" en el inicio (aparece solo cuando
 * suena música y se esconde solo al pausar) + Ajustes: color de acento
 * manual y tamaño de iconos/texto (chico/mediano/grande).
 * v7: sombra de los iconos como la del reloj — el velo de v6 se quitó
 * porque tapaba mucho fondo; ahora las etiquetas llevan el mismo halo
 * del reloj y los iconos una sombra suave por elevación, sin caja.
 * v6: iconos adaptativos — en fondos muy luminosos las etiquetas blancas
 * y los iconos claros del sistema se perdían; ahora cada baldosa y cada
 * botón de acción lleva un velo oscuro redondeado cuya opacidad depende
 * de la luminosidad de la zona inferior del fondo, más sombra en el texto.
 * v5: fondo a resolución completa (decodeBackground), sin estirar.
 * v4: menú principal editable con iconos (estilo StradaOS), sin botón de
 * pantalla completa (el inmersivo es automático como launcher principal),
 * y reloj/fecha con formatos que se cambian con pulsación larga.
 */
public class MainActivity extends Activity {

    private static final int REQ_PICK_BG = 100;
    private static final int REQ_LOCATION = 101;
    private static final String PREFS = "launcher_prefs";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_BG = "bg_exists";
    private static final String KEY_BRIGHT = "bg_bright";
    private static final String KEY_BRIGHT_BOTTOM = "bg_bright_bottom";
    private static final String KEY_HOME = "home_apps";
    private static final String KEY_CLOCK_MODE = "clock_mode";
    private static final String KEY_CLOCK_HINT = "clock_hint_shown";
    // v8: color de acento elegido a mano (-1 = automático, sacado del fondo)
    private static final String KEY_ACCENT_MANUAL = "accent_manual";
    // v8: tamaño de iconos/texto: 0 = chico, 1 = mediano (por defecto), 2 = grande
    private static final String KEY_UI_SIZE = "ui_size";
    // v14: fondo del cajón "Todas las apps": 0 = Normal, mismo wallpaper
    // del inicio sin invertir (por defecto); 1 = Invertido, colores
    // invertidos (v10). Lo lee AllAppsActivity al abrir el cajón.
    private static final String KEY_DRAWER_MODE = "drawer_mode";
    // v24: sombra de iconos: 0 = Suave (v7, por defecto), 1 = Fuerte, 2 = Texto oscuro.
    private static final String KEY_ICON_SHADOW = "icon_shadow";
    private static final String KEY_PLAYER_HINT = "player_hint_shown";
    // v9: posiciones del reloj y del reproductor (modo Mover).
    private static final String KEY_CLOCK_POS = "clock_pos";
    private static final String KEY_PLAYER_POS = "player_pos";
    private static final String KEY_MOVE_HINT = "move_hint_shown";
    // v11: actualización por Google Drive. Se guarda el enlace de
    // update.json que pega el usuario en Ajustes > Actualización
    // (enlace para compartir de Drive, o solo el ID del archivo, o
    // una URL directa). Vacío = sin configurar (a propósito: NO se
    // pone un ID de Drive inventado, que solo daría un 404).
    private static final String KEY_UPDATE_URL = "update_json_url";

    private static final int DEFAULT_ACCENT = 0xFF4FC3F7;

    // Modos de reloj/fecha (pulsación larga sobre la zona de fecha/hora):
    // 0 = mes grande + fecha + hora 24h con segundos (por defecto)
    // 1 = mes grande + fecha + hora 24h sin segundos
    // 2 = mes grande + fecha + hora 12h (am/pm)
    // 3 = solo fecha (sin hora)
    // 4 = oculto por completo (fondo limpio); otra pulsación larga lo trae de vuelta
    private static final int CLOCK_MODES = 5;

    private final Locale es = new Locale("es", "MX");
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private TextView monthText, dateText, clockText, weatherText;
    private View accentLine;
    private LinearLayout leftPanel;
    private GridLayout homeGrid;
    private ImageView bgImage;
    private int accent = DEFAULT_ACCENT;
    // v8: acento manual (-1 = automático, el que sale del fondo).
    private int manualAccent = -1;
    // v8: tamaño de la interfaz: 0 chico, 1 mediano, 2 grande.
    private int uiSize = 1;
    // v14: modo del fondo del cajón: 0 Normal (por defecto), 1 Invertido.
    private int drawerMode = 0;
    // v24: modo de sombra de iconos: 0 Suave (por defecto), 1 Fuerte, 2 Texto oscuro.
    private int iconShadowMode = 0;
    private float tileIconDp = 56f;
    private float tileWidthDp = 104f;
    private float tileLabelSp = 13f;
    private float tileLetterSp = 24f;
    // v8: reproductor "Sonando ahora".
    private View playerCard;
    private TextView playerApp, playerTitle, playerArtist;
    private ImageView playerPrev, playerPlayPause, playerNext, playerShuffle;
    private final Handler playerHandler = new Handler(Looper.getMainLooper());
    // Cuándo se pausó lo que sonaba (0 = sonando o nada): a los 30 s en
    // pausa el reproductor se esconde solo.
    private long playerPausedSince = 0;
    private String lastPlayerKey = "";
    // Canción que el usuario ocultó con pulsación larga: no vuelve a
    // aparecer hasta que suene otra cosa.
    private String playerDismissedKey = "";
    private static final long PLAYER_HIDE_AFTER_PAUSE_MS = 30 * 1000L;
    private final Runnable playerTick = new Runnable() {
        @Override public void run() {
            refreshPlayer();
            playerHandler.postDelayed(this, 1000);
        }
    };
    // bgBrightBottom: la zona inferior del fondo (donde está la rejilla de
    // iconos) es clara. Es independiente de KEY_BRIGHT (luminosidad global,
    // que oscurece el panel del reloj, arriba): una foto puede ser oscura
    // arriba y muy clara abajo, y los iconos se perderían igual.
    private boolean bgBrightBottom = false;
    // bgBright: luminosidad global del fondo (zona superior, donde está el
    // reloj). En v6 el reloj ya no lleva panel sólido (transparente), así
    // que este flag solo regula la fuerza del halo/sombra del texto.
    private boolean bgBright = false;
    private int clockMode = 0;
    // v9: modo Mover. Reloj: 0 izquierda, 1 derecha, 2 centro (arriba).
    // Reproductor: 0 derecha-centro, 1 izquierda-centro, 2 derecha-abajo.
    private int clockPos = 0;
    private int playerPos = 0;
    private boolean editMode = false;
    private String pendingSwapKey = null;
    // v9: fila de acciones plegable (Apps / Fondo / Agregar / Ajustes
    // detrás de un solo botón "Menú"). Empieza plegada: el inicio se
    // ve más limpio, con un solo botón abajo.
    private boolean actionMenuExpanded = false;
    private boolean weatherTried = false;
    // v11: enlace de update.json, pegado en Ajustes.
    private String updateUrl = "";

    // ---- Paquetes que se prueban, en orden, para cada botón ----
    // Zlink: el receptor de Android Auto/CarPlay más común en estas
    // pantallas (ZJ Innova / Zhijian Technology). Se prueba
    // primero; los demás candidatos quedan como respaldo por si el vendedor cambia
    // el paquete en otra unidad.
    private static final String[] ZLINK_PKGS = {
            "com.zjinnova.zlink",
            "com.zjinnova.zlink5",
            // Candidatos extra de la lista CARPLAY_PKGS de StradaOS 2.44.0
            // (com.stradaos.launcher): su launcher abre Zlink con el mismo
            // getLaunchIntentForPackage, sin actividad especial — la diferencia
            // era la visibilidad de paquetes, no el nombre.
            "com.syu.carlink",
            "com.tlink.carplay",
            "com.carlinkit.autokit",
            "com.suding.speedplay",
            "com.zlink",
            "com.zjinnova.tlink",
            "com.tlink",
            "cn.com.zjinnova.zlink",
            "com.zlink.zlink",
            "com.carlink",
            "com.zlink.carplay"
    };
    private static final String[] MAPS_PKGS = {"com.google.android.apps.maps"};
    private static final String[] CHROME_PKGS = {"com.android.chrome"};
    private static final String[] YTMUSIC_PKGS = {"com.google.android.apps.youtube.music"};
    private static final String[] FM_PKGS = {
            "com.android.fmradio",
            "com.caf.fmradio",
            "com.mediatek.fmradio",
            "com.sprd.fmradio",
            "com.unisoc.fmradio",
            "com.ts.fmradio",
            "com.android.fm",
            "com.example.fmradio"
    };

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock();
            clockHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try { getWindow().setDecorFitsSystemWindows(false); } catch (Exception ignored) {}
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        monthText = findViewById(R.id.monthText);
        dateText = findViewById(R.id.dateText);
        clockText = findViewById(R.id.clockText);
        weatherText = findViewById(R.id.weatherText);
        accentLine = findViewById(R.id.accentLine);
        leftPanel = findViewById(R.id.leftPanel);
        homeGrid = findViewById(R.id.homeGrid);
        bgImage = findViewById(R.id.bgImage);
        playerCard = findViewById(R.id.playerCard);
        playerApp = findViewById(R.id.playerApp);
        playerTitle = findViewById(R.id.playerTitle);
        playerArtist = findViewById(R.id.playerArtist);
        playerPrev = findViewById(R.id.playerPrev);
        playerPlayPause = findViewById(R.id.playerPlayPause);
        playerNext = findViewById(R.id.playerNext);
        playerShuffle = findViewById(R.id.playerShuffle);

        SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        clockMode = p.getInt(KEY_CLOCK_MODE, 0);
        manualAccent = p.getInt(KEY_ACCENT_MANUAL, -1);
        uiSize = p.getInt(KEY_UI_SIZE, 1);
        drawerMode = p.getInt(KEY_DRAWER_MODE, 0);
        iconShadowMode = p.getInt(KEY_ICON_SHADOW, 0);
        clockPos = p.getInt(KEY_CLOCK_POS, 0);
        playerPos = p.getInt(KEY_PLAYER_POS, 0);
        updateUrl = p.getString(KEY_UPDATE_URL, "");

        loadSavedTheme();
        applyUiSize();
        buildHomeGrid();
        applyClockPosition();
        applyPlayerPosition();
        updateClock();
        wirePlayerControls();
        showPlayerHintOnce();

        // Reloj/fecha: pulsación larga cambia el formato y lo puede ocultar.
        // El toque normal no hace nada extra, para no chocar con otros gestos.
        // v9: en modo Mover la pulsación larga (o el toque) sobre el
        // reloj lo MUEVE de posición, no cambia su formato: así no se
        // cambia el formato por accidente mientras se mueve.
        leftPanel.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (editMode) { cycleClockPosition(); return true; }
                cycleClockMode();
                return true;
            }
        });
        leftPanel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (editMode) cycleClockPosition();
            }
        });
        // Si el reloj está oculto, la pulsación larga sobre el fondo lo
        // trae de vuelta. Si está visible, la pulsación larga sobre una
        // zona vacía abre Ajustes (color y tamaño, v8).
        findViewById(R.id.root).setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (clockMode == 4) cycleClockMode(); else if (editMode) exitEditMode(); else showSettingsDialog();
                return true;
            }
        });
        bgImage.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (clockMode == 4) cycleClockMode(); else if (editMode) exitEditMode(); else showSettingsDialog();
                return true;
            }
        });
        findViewById(R.id.contentLayout).setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (clockMode == 4) cycleClockMode(); else if (editMode) exitEditMode(); else showSettingsDialog();
                return true;
            }
        });
        showClockHintOnce();

        findViewById(R.id.btnFondo).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { collapseActionMenu(); pickBackground(); }
        });
        findViewById(R.id.btnFondo).setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { resetBackground(); return true; }
        });
        findViewById(R.id.btnAllApps).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                collapseActionMenu();
                startActivity(new Intent(MainActivity.this, AllAppsActivity.class));
            }
        });
        findViewById(R.id.btnAddApp).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                collapseActionMenu();
                Intent i = new Intent(MainActivity.this, AllAppsActivity.class);
                i.putExtra("pick_mode", true);
                startActivity(i);
            }
        });
        // v8: Ajustes (color de acento y tamaño). v9: en modo Mover
        // este botón dice "Listo" y sale del modo Mover.
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                collapseActionMenu();
                if (editMode) exitEditMode(); else showSettingsDialog();
            }
        });
        // v9: un solo botón "Menú" abajo: lo despliega / lo pliega.
        findViewById(R.id.btnMenuToggle).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleActionMenu(); }
        });
        // Tocar el fondo (o cualquier zona vacía) con el menú abierto
        // lo pliega (no abre nada). El fondo es bgImage, pero contentLayout
        // lo cubre casi todo, así que el toque también se escucha en root.
        bgImage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (actionMenuExpanded) collapseActionMenu();
            }
        });
        findViewById(R.id.root).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (actionMenuExpanded) collapseActionMenu();
            }
        });

        maybeFetchWeather();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
        buildHomeGrid();
        clockHandler.removeCallbacks(clockTick);
        clockHandler.post(clockTick);
        // v8: el reproductor se refresca cada segundo mientras el
        // launcher está visible; es solo leer un estado en memoria.
        playerHandler.removeCallbacks(playerTick);
        playerHandler.post(playerTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        clockHandler.removeCallbacks(clockTick);
        playerHandler.removeCallbacks(playerTick);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersive();
    }

    // ---- Pantalla completa inmersiva (automática, sin botón) ----
    // Nota: la barra inferior que se ve en el estéreo pertenece al launcher
    // de fábrica; solo desaparece cuando ESTE launcher es el principal
    // (Pantalla > Selección de launcher). Al abrirlo solo como app, el
    // launcher de fábrica sigue dibujando su barra. StradaOS hace lo mismo:
    // usa el inmersivo estándar y su propio dock, sin ninguna API especial.
    // Por eso en v4 ya no hay botón "Pantalla completa": el inmersivo está
    // siempre activo y no hay nada que encender/apagar.
    private void applyImmersive() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                View decor = getWindow().getDecorView();
                decor.setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
        } catch (Exception ignored) { /* nunca debe tumbar el launcher */ }
    }

    // ---- Reloj y fecha en español, con formatos que se cambian ----
    private void updateClock() {
        try {
            if (clockMode == 4) {
                leftPanel.setVisibility(View.INVISIBLE);
                return;
            }
            leftPanel.setVisibility(View.VISIBLE);
            Calendar c = Calendar.getInstance();
            String month = new SimpleDateFormat("MMMM", es).format(c.getTime());
            monthText.setText(month);
            String date = new SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", es).format(c.getTime());
            dateText.setText(date);
            String time;
            if (clockMode == 1) {
                time = new SimpleDateFormat("HH:mm", es).format(c.getTime());
            } else if (clockMode == 2) {
                time = new SimpleDateFormat("hh:mm a", es).format(c.getTime());
            } else if (clockMode == 3) {
                time = "";
            } else {
                time = new SimpleDateFormat("HH:mm:ss", es).format(c.getTime());
            }
            clockText.setText(time);
            clockText.setVisibility(clockMode == 3 ? View.GONE : View.VISIBLE);
        } catch (Exception ignored) {}
    }

    private void cycleClockMode() {
        clockMode = (clockMode + 1) % CLOCK_MODES;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_CLOCK_MODE, clockMode).apply();
        updateClock();
        String msg;
        if (clockMode == 0) msg = "Reloj: 24 h con segundos";
        else if (clockMode == 1) msg = "Reloj: 24 h sin segundos";
        else if (clockMode == 2) msg = "Reloj: 12 h (am/pm)";
        else if (clockMode == 3) msg = "Reloj: solo fecha";
        else msg = "Reloj oculto: mantén presionado el fondo para volver";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void showClockHintOnce() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!p.getBoolean(KEY_CLOCK_HINT, false)) {
                p.edit().putBoolean(KEY_CLOCK_HINT, true).apply();
                Toast.makeText(this, "Mantén presionada la fecha/hora para cambiar el reloj o esconderlo",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {}
    }

    // ---- Menú principal editable ----
    // Cada elemento es una clave: "zlink", "maps", "chrome", "fm", "ytmusic"
    // (botones especiales) o "pkg:<paquete>" (app elegida del cajón).
    // Se guarda en SharedPreferences como lista separada por comas, así
    // sobrevive a reinicios. Por defecto: Zlink, Maps, Chrome, Radio FM
    // y YouTube Music. La cámara de reversa NO va por defecto: en la
    // mayoría de los estéreos no es una app, la dispara el equipo al
    // meter reversa, así que un botón "Cámara" no abriría nada.
    private static final String DEFAULT_HOME = "zlink,maps,chrome,fm,ytmusic";

    // Agujas para buscar una app real de cámara/DVR, si el equipo tiene una.
    private static final String[] CAMERA_NEEDLES =
            {"camera", "camara", "reversa", "avin", "dvr", "backcar", "reverse"};
    private String cameraPkgCache = null;
    private boolean cameraChecked = false;

    // Devuelve el paquete de una app real de cámara/DVR si el equipo
    // tiene una, o null si no hay ninguna (caso habitual: la cámara de
    // reversa solo la dispara el equipo al meter reversa). Con caché,
    // porque loadHomeKeys() se llama varias veces por interacción.
    private String findCameraPackage() {
        if (cameraChecked) return cameraPkgCache;
        cameraChecked = true;
        try {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
            for (ResolveInfo ri : list) {
                String label = String.valueOf(ri.loadLabel(pm)).toLowerCase(es);
                String pkg = ri.activityInfo.packageName.toLowerCase(es);
                for (String n : CAMERA_NEEDLES) {
                    if (label.contains(n) || pkg.contains(n)) {
                        cameraPkgCache = ri.activityInfo.packageName;
                        return cameraPkgCache;
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private List<String> loadHomeKeys() {
        try {
            String saved = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_HOME, DEFAULT_HOME);
            List<String> keys = new ArrayList<String>();
            for (String k : saved.split(",")) {
                k = k.trim();
                if (!k.isEmpty() && !keys.contains(k)) keys.add(k);
            }
            if (keys.isEmpty()) keys.addAll(Arrays.asList(DEFAULT_HOME.split(",")));
            // v13: migración. Las instalaciones anteriores guardaron
            // "camera" en el menú; si en este equipo no hay ninguna app
            // real de cámara, ese botón no abre nada: se quita de la
            // lista guardada para que no quede un botón muerto.
            if (keys.contains("camera") && findCameraPackage() == null) {
                keys.remove("camera");
                saveHomeKeys(keys);
            }
            return keys;
        } catch (Exception e) {
            return new ArrayList<String>(Arrays.asList(DEFAULT_HOME.split(",")));
        }
    }

    private void saveHomeKeys(List<String> keys) {
        try {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(keys.get(i));
            }
            getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_HOME, sb.toString()).apply();
        } catch (Exception ignored) {}
    }

    private static class HomeItem {
        final String key; final String label; final String pkg;
        final Drawable icon; final String[] pkgs; final String[] needles; final String web;
        HomeItem(String k, String l, String p, Drawable ic, String[] pk, String[] n, String w) {
            key = k; label = l; pkg = p; icon = ic; pkgs = pk; needles = n; web = w;
        }
    }

    private HomeItem resolveHomeItem(String key) {
        PackageManager pm = getPackageManager();
        try {
            if (key.startsWith("pkg:")) {
                String pkg = key.substring(4);
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i == null) return null;
                String label = pkg;
                Drawable icon = null;
                try {
                    label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
                    icon = pm.getApplicationIcon(pkg);
                } catch (Exception ignored) {}
                return new HomeItem(key, label, pkg, icon, new String[]{pkg}, null, null);
            }
            if ("zlink".equals(key)) return resolvePkgs("Zlink", ZLINK_PKGS, "Z");
            if ("maps".equals(key)) return resolvePkgs("Maps", MAPS_PKGS, "M");
            if ("chrome".equals(key)) return resolvePkgs("Chrome", CHROME_PKGS, "C");
            if ("ytmusic".equals(key)) return resolvePkgs("YouTube Music", YTMUSIC_PKGS, "Y");
            if ("fm".equals(key)) {
                HomeItem it = resolvePkgs("Radio FM", FM_PKGS, "R");
                if (it != null) return it;
                return new HomeItem(key, "Radio FM", null, null, null,
                        new String[]{"fm", "radio"}, null);
            }
            if ("camera".equals(key)) {
                // Solo se muestra si el equipo tiene una app real de
                // cámara/DVR. Si no la hay, no se crea la baldosa: la
                // cámara de reversa se abre sola al meter reversa y un
                // botón que no abre nada solo estorba. Una app real de
                // cámara también aparece en el cajón y se puede agregar
                // con + Agregar como "pkg:<paquete>".
                String pkg = findCameraPackage();
                if (pkg == null) return null;
                try {
                    PackageManager pm2 = getPackageManager();
                    String label = String.valueOf(pm2.getApplicationLabel(pm2.getApplicationInfo(pkg, 0)));
                    Drawable icon = pm2.getApplicationIcon(pkg);
                    return new HomeItem(key, label, pkg, icon, new String[]{pkg}, null, null);
                } catch (Exception ignored) {
                    return new HomeItem(key, "Cámara", pkg, null, new String[]{pkg}, null, null);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private HomeItem resolvePkgs(String label, String[] pkgs, String letter) {
        PackageManager pm = getPackageManager();
        for (String pkg : pkgs) {
            try {
                if (pm.getLaunchIntentForPackage(pkg) != null) {
                    Drawable icon = null;
                    try { icon = pm.getApplicationIcon(pkg); } catch (Exception ignored) {}
                    return new HomeItem(label.toLowerCase(), label, pkg, icon, pkgs, null, null);
                }
            } catch (Exception ignored) {}
        }
        // No instalada (todavía): se muestra igual con letra, para que el
        // usuario la pueda quitar del menú; al tocarla avisa "No está instalada".
        return new HomeItem(label.toLowerCase(), label, null, null, pkgs, null, null);
    }

    private void buildHomeGrid() {
        if (homeGrid == null) return;
        homeGrid.removeAllViews();
        List<String> keys = loadHomeKeys();
        for (final String key : keys) {
            final HomeItem item = resolveHomeItem(key);
            if (item == null) continue; // app desinstalada: no se muestra
            View tile = getLayoutInflater().inflate(R.layout.home_app_tile, homeGrid, false);
            tile.setTag(key);
            ImageView iconView = tile.findViewById(R.id.tileIcon);
            TextView letterView = tile.findViewById(R.id.tileLetter);
            TextView labelView = tile.findViewById(R.id.tileLabel);
            labelView.setText(item.label);
            // v8: tamaño de iconos/texto según Ajustes (chico/mediano/grande).
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, tileLabelSp);
            letterView.setTextSize(TypedValue.COMPLEX_UNIT_SP, tileLetterSp);
            ViewGroup.LayoutParams iconLp = iconView.getLayoutParams();
            iconLp.width = dpToPx(tileIconDp);
            iconLp.height = dpToPx(tileIconDp);
            iconView.setLayoutParams(iconLp);
            ViewGroup.LayoutParams letterLp = letterView.getLayoutParams();
            letterLp.width = dpToPx(tileIconDp);
            letterLp.height = dpToPx(tileIconDp);
            letterView.setLayoutParams(letterLp);
            try {
                View iconFrame = (View) iconView.getParent();
                ViewGroup.LayoutParams frameLp = iconFrame.getLayoutParams();
                frameLp.width = dpToPx(tileIconDp);
                frameLp.height = dpToPx(tileIconDp);
                iconFrame.setLayoutParams(frameLp);
            } catch (Exception ignored) {}
            if (item.icon != null) {
                iconView.setImageDrawable(item.icon);
                iconView.setVisibility(View.VISIBLE);
                letterView.setVisibility(View.GONE);
            } else {
                iconView.setVisibility(View.GONE);
                letterView.setVisibility(View.VISIBLE);
                letterView.setText(item.label.isEmpty() ? "?" : item.label.substring(0, 1).toUpperCase(es));
                applyCircleColor(letterView);
            }
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    // v9: en modo Mover el toque no abre la app: selecciona
                    // el icono para intercambiarlo con otro (tocar dos).
                    if (editMode) { handleTileTapForSwap(key, item.label); return; }
                    launchHomeItem(item);
                }
            });
            // Pulsación larga: fuera del modo Mover quita del menú
            // (con confirmación, como siempre). DENTRO del modo Mover
            // la pulsación larga empieza el arrastre para moverlo:
            // así un mismo gesto no hace dos cosas distintas.
            tile.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    if (editMode) { startTileDrag(tile, key); return true; }
                    showHomeItemOptions(key, item.label, item);
                    return true;
                }
            });
            tile.setOnDragListener(new View.OnDragListener() {
                @Override public boolean onDrag(View v, DragEvent e) {
                    return handleTileDrag(v, e, key);
                }
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dpToPx(tileWidthDp);
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            tile.setLayoutParams(lp);
            homeGrid.addView(tile);
        }
        // Las baldosas se recrean en cada build: reaplicar la sombra adaptativa.
        applyIconContrast();
        applyEditVisuals();
    }

    // v15: pulsación larga sobre un icono del inicio: diálogo con dos
    // opciones, "Quitar del inicio" (solo lo saca del menú, la app
    // sigue instalada) y "Desinstalar" (abre el instalador del sistema
    // para borrar la app; Android siempre pide confirmar). "Desinstalar"
    // solo sale si la baldosa apunta a un paquete real instalado; los
    // botones especiales sin app detrás (p. ej. Maps sin instalar) solo
    // se pueden quitar del inicio. El propio launcher no se puede
    // desinstalar desde aquí.
    private void confirmRemoveHomeItem(final String key, final String label) {
        showHomeItemOptions(key, label, null);
    }

    private void showHomeItemOptions(final String key, final String label, final HomeItem item) {
        try {
            // v16: algunos iconos no guardan paquete fijo (Radio FM se
            // resuelve por nombre: needles "fm"/"radio"). En ese caso
            // buscar el paquete real instalado para poder ofrecer
            // "Desinstalar"; antes pkg quedaba null y la opción ni
            // aparecía, aunque la app sí estuviera instalada.
            String resolvedPkg = item != null ? item.pkg : null;
            if (resolvedPkg == null && item != null && item.needles != null) {
                resolvedPkg = findPackageByLabel(item.needles);
            }
            final String pkg = resolvedPkg;
            final boolean canUninstall = pkg != null && !pkg.equals(getPackageName());
            final String[] options = canUninstall
                    ? new String[]{getString(R.string.remove), getString(R.string.uninstall)}
                    : new String[]{getString(R.string.remove)};
            new AlertDialog.Builder(this)
                    .setTitle(label)
                    .setItems(options, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            if (canUninstall && w == 1) {
                                confirmUninstall(pkg, label);
                                return;
                            }
                            List<String> keys = loadHomeKeys();
                            keys.remove(key);
                            saveHomeKeys(keys);
                            buildHomeGrid();
                            Toast.makeText(MainActivity.this, R.string.removed_from_home, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } catch (Exception ignored) {}
    }

    // v17: desinstalar una app desde el launcher. No se borra nada en
    // silencio: se abre el instalador del sistema (ACTION_DELETE) y
    // Android pide confirmar "Desinstalar".
    // Por qué una app de galería instalada por el usuario podía no
    // dejar desinstalarse (v16): en estos estéreos la galería suele
    // ser una app DEL SISTEMA (preinstalada) o una app del sistema
    // ACTUALIZADA desde Play Store. En el primer caso Android no la
    // deja borrar y solo se puede deshabilitar; en el segundo solo se
    // pueden quitar las actualizaciones (la app vuelve a su versión
    // de fábrica y sigue ahí). Antes el launcher solo mostraba el
    // mensaje "No se puede desinstalar" y se quedaba ahí, sin camino.
    // Ahora, en vez de un callejón sin salida, ofrece abrir los
    // ajustes de esa app (donde Android sí pone Desinstalar /
    // Desinstalar actualizaciones / Deshabilitar, según el caso).
    // Al volver al launcher, onResume() reconstruye la rejilla y la
    // app desinstalada ya no aparece.
    private void confirmUninstall(final String pkg, final String label) {
        try {
            if (pkg == null) return;
            if (pkg.equals(getPackageName())) {
                Toast.makeText(this, R.string.uninstall_self, Toast.LENGTH_LONG).show();
                return;
            }
            PackageManager pm = getPackageManager();
            boolean isSystem = false;
            boolean isUpdatedSystem = false;
            try {
                android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                isSystem = (ai.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
                isUpdatedSystem = isSystem
                        && (ai.flags & android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            } catch (Exception ignored) {}
            // App del sistema pura (nunca actualizada): no se puede
            // borrar. Ofrecer sus ajustes para deshabilitarla, en vez
            // de solo avisar y no dejar hacer nada.
            if (isSystem && !isUpdatedSystem) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.uninstall_system_title)
                        .setMessage(label + "\n" + getString(R.string.uninstall_system_message))
                        .setPositiveButton(R.string.open_app_settings, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                openAppDetails(pkg);
                            }
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                return;
            }
            // App del sistema actualizada: solo se quitan las
            // actualizaciones. Avisarlo ANTES de abrir el instalador,
            // para que no parezca que "no dejó" desinstalarla.
            final String msg = isUpdatedSystem
                    ? label + "\n" + getString(R.string.uninstall_updates_message)
                    : label + "\n" + getString(R.string.uninstall_message);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.uninstall_title)
                    .setMessage(msg)
                    .setPositiveButton(R.string.uninstall, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            uninstallPackage(pkg);
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } catch (Exception ignored) {}
    }

    // Ajustes del sistema de una app (su pantalla de "Información de
    // la aplicación"): ahí Android siempre pone Desinstalar (apps de
    // usuario), Desinstalar actualizaciones o Deshabilitar (apps del
    // sistema). Es el camino que nunca se bloquea, aunque el
    // instalador directo (ACTION_DELETE) no se abra en este equipo.
    private void openAppDetails(String pkg) {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.uninstall_failed, Toast.LENGTH_LONG).show();
        }
    }

    // v18: desinstalar por la API oficial PackageInstaller.uninstall()
    // (Android 10+). En v15-v17 se usaba solo startActivity(ACTION_DELETE)
    // y en este equipo ese intent se perdía en silencio: resolveActivity()
    // devolvía algo (así que el respaldo de v17 nunca se disparaba),
    // startActivity() no lanzaba ninguna excepción, y aun así el
    // instalador del sistema nunca aparecía. Con uninstall() el sistema
    // mismo muestra la confirmación y devuelve un estado real a
    // UninstallStatusReceiver; si falla, ahí sí se intenta ACTION_DELETE
    // y luego los ajustes de la app. En Android 9 (API 28) no existe
    // uninstall(), así que se usa ACTION_DELETE directamente.
    private void uninstallPackage(String pkg) {
        try {
            Toast.makeText(this, R.string.uninstall_opening, Toast.LENGTH_SHORT).show();
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try {
                    android.content.Intent status = new Intent(this, UninstallStatusReceiver.class);
                    status.putExtra("pkg", pkg);
                    int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        flags |= android.app.PendingIntent.FLAG_MUTABLE;
                    }
                    android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(
                            this, pkg.hashCode(), status, flags);
                    getPackageManager().getPackageInstaller().uninstall(pkg, pi.getIntentSender());
                    return;
                } catch (Exception e) {
                    // Cae al ACTION_DELETE de abajo.
                }
            }
            UninstallStatusReceiver.uninstallViaDelete(this, pkg);
        } catch (Exception e) {
            openAppDetails(pkg);
        }
    }

    // v15: Atrás en el inicio. Un launcher no se "cierra" con Atrás:
    // si no hiciera nada, Atrás en el inicio sacaría al usuario del
    // launcher y lo dejaría en el launcher de fábrica. Así que Atrás
    // primero pliega el menú o sale del modo Mover, y si no hay nada
    // que cerrar, se queda en el inicio (no sale). Los diálogos se
    // cierran solos con Atrás, como siempre.
    @Override
    public void onBackPressed() {
        try {
            if (actionMenuExpanded) { collapseActionMenu(); return; }
            if (editMode) { exitEditMode(); return; }
        } catch (Exception ignored) {}
        // En el inicio, Atrás no hace nada: quedarse en el menú.
    }

    // ---- Barra de acciones plegable (v9) ----
    // Un solo botón "Menú" abajo; al tocarlo se despliega la fila con
    // Apps / Fondo / Agregar / Ajustes, y al tocarlo otra vez, al
    // elegir una acción o al tocar el fondo, se vuelve a plegar. Las
    // cuatro acciones funcionan exactamente igual que antes, solo están
    // escondidas detrás del botón. El estado es solo de la sesión (no
    // se guarda): al arrancar el launcher el menú empieza plegado.
    private void toggleActionMenu() {
        if (actionMenuExpanded) collapseActionMenu(); else expandActionMenu();
    }

    private void expandActionMenu() {
        actionMenuExpanded = true;
        try {
            View menu = findViewById(R.id.actionMenu);
            if (menu != null) menu.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {}
    }

    private void collapseActionMenu() {
        actionMenuExpanded = false;
        try {
            View menu = findViewById(R.id.actionMenu);
            if (menu != null) menu.setVisibility(View.GONE);
        } catch (Exception ignored) {}
    }

    // ---- Modo Mover (v9) ----
    // Entra desde Ajustes > "Mover iconos, reloj y reproductor".
    // En este modo:
    //  - Iconos: arrastrar con pulsación larga hasta otro icono, O tocar
    //    dos iconos seguidos para intercambiarlos (el arrastre en un
    //    estéreo puede fallar si el firmware lo corta; el toque doble
    //    siempre funciona). El orden se guarda en home_apps.
    //  - Reloj: tocarlo (o pulsación larga) lo pasa de izquierda a
    //    derecha a centro. No cambia su formato en este modo.
    //  - Reproductor: tocarlo lo pasa de derecha a izquierda a abajo.
    //    Si no suena nada está oculto: se mueve desde el diálogo Mover.
    //  - Quitar un icono NO se hace en este modo: fuera de él, pulsación
    //    larga sobre el icono > Quitar (como siempre). Así la pulsación
    //    larga no significa dos cosas a la vez.
    // Salir: botón Ajustes (que en este modo dice "Listo") o pulsación
    // larga sobre el fondo.
    private void enterEditMode() {
        editMode = true;
        pendingSwapKey = null;
        // El botón Ajustes (ahora "Listo") vive dentro del menú plegable:
        // desplegarlo para que se pueda salir del modo Mover.
        expandActionMenu();
        updateSettingsButtonLabel();
        buildHomeGrid();
        applyClockPosition();
        applyPlayerPosition();
        showMoveHintOnce();
        Toast.makeText(this,
                "Modo Mover: arrastra un icono con pulsación larga, o toca dos para intercambiarlos. "
                + "Toca el reloj o el reproductor para cambiarlos de sitio. "
                + "Ajustes (Listo) para salir.",
                Toast.LENGTH_LONG).show();
    }

    private void exitEditMode() {
        editMode = false;
        pendingSwapKey = null;
        collapseActionMenu();
        updateSettingsButtonLabel();
        buildHomeGrid();
        Toast.makeText(this, "Posiciones guardadas", Toast.LENGTH_SHORT).show();
    }

    private void updateSettingsButtonLabel() {
        try {
            TextView label = findViewById(R.id.btnSettingsLabel);
            if (label != null) label.setText(editMode ? "Listo" : getString(R.string.settings));
        } catch (Exception ignored) {}
    }

    private void showMoveHintOnce() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!p.getBoolean(KEY_MOVE_HINT, false)) {
                p.edit().putBoolean(KEY_MOVE_HINT, true).apply();
            }
        } catch (Exception ignored) {}
    }

    // Visual del modo Mover: solo en este modo las baldosas llevan un
    // fondo tenue (para que se note que se pueden mover) y la seleccionada
    // para intercambiar lleva borde de acento. Fuera del modo Mover no
    // hay ninguna caja: queda el diseño limpio de v7.
    private void applyEditVisuals() {
        try {
            if (homeGrid == null) return;
            for (int i = 0; i < homeGrid.getChildCount(); i++) {
                View tile = homeGrid.getChildAt(i);
                if (tile == null) continue;
                if (!editMode) { tile.setBackground(null); continue; }
                GradientDrawable d = new GradientDrawable();
                d.setShape(GradientDrawable.RECTANGLE);
                d.setCornerRadius(dpToPx(16));
                String k = tile.getTag() instanceof String ? (String) tile.getTag() : "";
                boolean selected = k.equals(pendingSwapKey);
                d.setColor(selected ? 0x66000000 : 0x33000000);
                d.setStroke(dpToPx(selected ? 2 : 1),
                        selected ? effectiveAccent() : 0x88FFFFFF);
                tile.setBackground(d);
            }
        } catch (Exception ignored) {}
    }

    // Toque doble para intercambiar (alternativa fiable al arrastre).
    private void handleTileTapForSwap(String key, String label) {
        try {
            if (pendingSwapKey == null) {
                pendingSwapKey = key;
                applyEditVisuals();
                Toast.makeText(this, "Toca otro icono para intercambiarlo con " + label,
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (pendingSwapKey.equals(key)) {
                pendingSwapKey = null;
                applyEditVisuals();
                return;
            }
            List<String> keys = loadHomeKeys();
            int a = keys.indexOf(pendingSwapKey);
            int b = keys.indexOf(key);
            if (a < 0 || b < 0) { pendingSwapKey = null; return; }
            keys.set(a, key);
            keys.set(b, pendingSwapKey);
            saveHomeKeys(keys);
            pendingSwapKey = null;
            buildHomeGrid();
            Toast.makeText(this, "Iconos intercambiados", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {}
    }

    private void startTileDrag(View tile, String key) {
        try {
            ClipData data = ClipData.newPlainText("home_key", key);
            tile.startDragAndDrop(data, new View.DragShadowBuilder(tile), key, 0);
        } catch (Exception e) {
            // Si el firmware no permite arrastrar, el toque doble sigue
            // funcionando: seleccionar este icono para intercambiarlo.
            handleTileTapForSwap(key, "");
        }
    }

    private boolean handleTileDrag(View target, DragEvent e, String targetKey) {
        try {
            switch (e.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return e.getClipDescription() != null
                            && e.getClipDescription().hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                case DragEvent.ACTION_DRAG_ENTERED:
                    target.setAlpha(0.6f);
                    return true;
                case DragEvent.ACTION_DRAG_EXITED:
                case DragEvent.ACTION_DRAG_ENDED:
                    target.setAlpha(1f);
                    return true;
                case DragEvent.ACTION_DROP: {
                    target.setAlpha(1f);
                    if (e.getClipData() == null || e.getClipData().getItemCount() == 0) return true;
                    String dragged = String.valueOf(e.getClipData().getItemAt(0).getText());
                    if (dragged == null || dragged.equals(targetKey)) return true;
                    List<String> keys = loadHomeKeys();
                    int from = keys.indexOf(dragged);
                    int to = keys.indexOf(targetKey);
                    if (from < 0 || to < 0) return true;
                    keys.remove(from);
                    keys.add(to, dragged);
                    saveHomeKeys(keys);
                    pendingSwapKey = null;
                    buildHomeGrid();
                    Toast.makeText(this, "Icono movido", Toast.LENGTH_SHORT).show();
                    return true;
                }
                default:
                    return true;
            }
        } catch (Exception ignored) {
            return true;
        }
    }

    private void cycleClockPosition() {
        clockPos = (clockPos + 1) % 3;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_CLOCK_POS, clockPos).apply();
        applyClockPosition();
        Toast.makeText(this, "Reloj: " + clockPosName(), Toast.LENGTH_SHORT).show();
    }

    private String clockPosName() {
        if (clockPos == 1) return "a la derecha";
        if (clockPos == 2) return "al centro";
        return "a la izquierda";
    }

    private void applyClockPosition() {
        try {
            if (leftPanel == null) return;
            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) leftPanel.getLayoutParams();
            lp.gravity = clockPos == 1 ? Gravity.RIGHT
                    : clockPos == 2 ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
            leftPanel.setLayoutParams(lp);
        } catch (Exception ignored) {}
    }

    private void cyclePlayerPosition() {
        playerPos = (playerPos + 1) % 3;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_PLAYER_POS, playerPos).apply();
        applyPlayerPosition();
        Toast.makeText(this, "Reproductor: " + playerPosName(), Toast.LENGTH_SHORT).show();
    }

    private String playerPosName() {
        if (playerPos == 1) return "a la izquierda";
        if (playerPos == 2) return "abajo a la derecha";
        return "a la derecha";
    }

    private void applyPlayerPosition() {
        try {
            if (playerCard == null) return;
            android.widget.FrameLayout.LayoutParams lp =
                    (android.widget.FrameLayout.LayoutParams) playerCard.getLayoutParams();
            if (playerPos == 1) lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
            else if (playerPos == 2) lp.gravity = Gravity.RIGHT | Gravity.BOTTOM;
            else lp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
            playerCard.setLayoutParams(lp);
        } catch (Exception ignored) {}
    }

    // Diálogo Mover: explica los gestos y da botones de posición para
    // el reloj y el reproductor, por si el toque/arrastre falla en el
    // estéreo o el reproductor está oculto (sin música no se puede tocar).
    private void showMoveDialog() {
        try {
            ScrollView scroll = new ScrollView(this);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dpToPx(20), dpToPx(8), dpToPx(20), dpToPx(8));
            scroll.addView(root);

            TextView help = new TextView(this);
            help.setText("Iconos: arrastra uno con pulsación larga hasta otro, "
                    + "o toca dos seguidos para intercambiarlos. "
                    + "Para quitar o desinstalar un icono, sal del modo Mover "
                    + "y manténlo presionado (también se puede en Todas las apps). "
                    + "Reloj y reproductor: tócalos para cambiarlos de sitio, "
                    + "o usa los botones de abajo.");
            help.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            help.setTextColor(0xFFFFFFFF);
            root.addView(help);

            root.addView(settingsSectionLabel("Reloj"));
            LinearLayout clockRow = new LinearLayout(this);
            clockRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(clockRow);
            final String[] clockLabels = {"Izquierda", "Derecha", "Centro"};
            for (int i = 0; i < 3; i++) {
                final int pos = i;
                Button b = new Button(this);
                b.setText(clockLabels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        clockPos = pos;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_CLOCK_POS, pos).apply();
                        applyClockPosition();
                        Toast.makeText(MainActivity.this,
                                "Reloj: " + clockPosName(), Toast.LENGTH_SHORT).show();
                    }
                });
                clockRow.addView(b);
            }

            root.addView(settingsSectionLabel("Reproductor"));
            LinearLayout playerRow = new LinearLayout(this);
            playerRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(playerRow);
            final String[] playerLabels = {"Derecha", "Izquierda", "Abajo"};
            for (int i = 0; i < 3; i++) {
                final int pos = i;
                Button b = new Button(this);
                b.setText(playerLabels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        playerPos = pos;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_PLAYER_POS, pos).apply();
                        applyPlayerPosition();
                        Toast.makeText(MainActivity.this,
                                "Reproductor: " + playerPosName(), Toast.LENGTH_SHORT).show();
                    }
                });
                playerRow.addView(b);
            }

            final AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("Mover iconos, reloj y reproductor")
                    .setView(scroll)
                    .setPositiveButton("Empezar a mover", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { enterEditMode(); }
                    })
                    .setNegativeButton(R.string.settings_close, null)
                    .create();
            dialog.show();
        } catch (Exception ignored) {}
    }

    private void applyCircleColor(TextView letter) {
        try {
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(effectiveAccent());
            letter.setBackground(d);
        } catch (Exception ignored) {}
    }

    // v8: el color que se usa en la interfaz: el elegido a mano en
    // Ajustes, si hay uno; si no, el automático sacado del fondo.
    private int effectiveAccent() {
        return manualAccent >= 0 ? manualAccent : accent;
    }

    private void applyAccentToUi() {
        try {
            accentLine.setBackgroundColor(effectiveAccent());
            if (homeGrid == null) return;
            for (int i = 0; i < homeGrid.getChildCount(); i++) {
                View tile = homeGrid.getChildAt(i);
                TextView letter = tile.findViewById(R.id.tileLetter);
                if (letter != null && letter.getVisibility() == View.VISIBLE) applyCircleColor(letter);
            }
            applyIconContrast();
        } catch (Exception ignored) {}
    }

    // ---- Contraste adaptativo de iconos y reloj (v7) ----
    // Problema: las etiquetas de las baldosas eran blancas fijas (@color/white,
    // 13sp, sin sombra ni fondo) y los iconos de acción son drawables del
    // sistema claros (ic_menu_view / ic_menu_gallery / ic_menu_add, casi
    // blancos). Sobre un fondo oscuro se leían bien, pero sobre una imagen
    // muy luminosa (cielo blanco, imagen clara) el texto blanco y los iconos
    // claros desaparecían. El reloj sí se leía porque leftPanel llevaba un
    // panel negro sólido (0xCC / 0xE6) detrás; en v6 ese panel se quita
    // (reloj transparente) y el texto se sostiene solo
    // con halo/sombra.
    //
    // v6 lo resolvió con un velo oscuro redondeado detrás de cada baldosa
    // y cada botón de acción, pero en pruebas se vio que "se ve muy
    // grande la sombra": el velo se ponía como fondo de toda la baldosa
    // (104dp de ancho x ~110dp de alto, radio 16dp) y de todo el botón de
    // acción (cada uno ocupa 1/3 del ancho de pantalla por layout_weight=1,
    // radio 14dp). Con fondo claro el velo era negro al 80% (0xCC), así que
    // se veían tres rectángulos grises enormes abajo y una caja gris detrás
    // de cada icono, tapando gran parte del wallpaper. Por eso en v7 el velo
    // se quita por completo: NINGUNA baldosa ni botón lleva fondo.
    //
    // Solución v7, igual que el reloj: solo sombra, sin caja.
    // v24: en Ajustes > "Sombra de iconos" se puede elegir Suave (v7,
    // por defecto), Fuerte (halo más grueso) o Texto oscuro (pastilla
    // solo detrás del texto); el reloj y el reproductor no cambian.
    // 1) Etiquetas: el mismo halo del reloj (applyClockContrast): texto
    //    blanco con setShadowLayer, radio 8 y negro 90% si la zona inferior
    //    del fondo es clara, radio 5 y negro 80% si es oscura. El halo
    //    dibuja el contorno de cada letra, como los subtítulos, sin tapar
    //    el fondo. La luminosidad usada es la de la zona INFERIOR
    //    (bgBrightBottom), donde están los iconos, no la global.
    // 2) Iconos: sombra suave por elevación (setElevation + outline
    //    rectangular del tamaño del icono), 6dp si el fondo de abajo es
    //    claro, 3dp si es oscuro. Es solo una sombra proyectada, no un
    //    fondo rellenado: el icono flota sobre el wallpaper. Los iconos
    //    reales de las apps no se retocan (son opacos y de color, ya se
    //    ven solos); la sombra solo les da un poco de separación del fondo.
    //    Los iconos de acción (drawables del sistema, líneas blancas sobre
    //    transparente) usan la misma sombra.
    private int dpToPx(float dp) {
        try {
            return Math.round(dp * getResources().getDisplayMetrics().density);
        } catch (Exception e) {
            return Math.round(dp * 2);
        }
    }

    private void applyLabelShadow(TextView label, boolean brightBottom) {
        if (label == null) return;
        try {
            label.setTextColor(0xFFFFFFFF);
            if (iconShadowMode == 2) {
                // v24 "Texto oscuro": pastilla oscura redondeada SOLO
                // detrás del texto de la etiqueta, con un poco de
                // relleno horizontal. No es el velo de v6 (caja grande
                // detrás de toda la baldosa): el icono queda libre y
                // solo el texto lleva fondo. Con pastilla no hace falta halo.
                GradientDrawable pill = new GradientDrawable();
                pill.setShape(GradientDrawable.RECTANGLE);
                pill.setColor(0xCC000000);
                pill.setCornerRadius(dpToPx(10));
                label.setBackground(pill);
                label.setPadding(dpToPx(8), dpToPx(1), dpToPx(8), dpToPx(1));
                label.setShadowLayer(0f, 0f, 0f, 0x00000000);
                return;
            }
            // Suave (0, v7) y Fuerte (1): sin fondo en la etiqueta,
            // solo halo. Al volver de "Texto oscuro" hay que quitar
            // la pastilla y el relleno.
            label.setBackground(null);
            label.setPadding(0, 0, 0, 0);
            if (iconShadowMode == 1) {
                // v24 "Fuerte": halo más grueso y negro sólido.
                label.setShadowLayer(12f, 0f, 2f, 0xFF000000);
            } else {
                // v7 "Suave": mismos parámetros que el reloj.
                float radius = brightBottom ? 8f : 5f;
                int shadow = brightBottom ? 0xE6000000 : 0xCC000000;
                label.setShadowLayer(radius, 0f, 2f, shadow);
            }
        } catch (Exception ignored) {}
    }

    private void applyIconDropShadow(View icon, boolean brightBottom) {
        if (icon == null) return;
        try {
            // Sombra proyectada por elevación, sin fondo rellenado. El
            // outline es el rectángulo del propio icono, así la sombra
            // sigue su forma y no aparece ninguna caja gris.
            icon.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View view, Outline outline) {
                    outline.setRect(0, 0, view.getWidth(), view.getHeight());
                }
            });
            icon.setClipToOutline(false);
            // v24: en "Fuerte" la elevación sube a 10dp/6dp; en "Suave"
            // y "Texto oscuro" se queda en 6dp/3dp como en v7.
            float elev = iconShadowMode == 1
                    ? (brightBottom ? 10f : 6f)
                    : (brightBottom ? 6f : 3f);
            icon.setElevation(dpToPx(elev));
        } catch (Exception ignored) {}
    }

    private void applyActionButton(View btn, int labelId) {
        if (btn == null) return;
        try {
            // v7: sin velo. El botón no lleva fondo: solo etiqueta con
            // halo (como el reloj) e icono con sombra por elevación.
            btn.setBackground(null);
            applyLabelShadow(btn.findViewById(labelId), bgBrightBottom);
            ImageView icon = null;
            if (labelId == R.id.btnAllAppsLabel) icon = btn.findViewById(R.id.btnAllAppsIcon);
            else if (labelId == R.id.btnFondoLabel) icon = btn.findViewById(R.id.btnFondoIcon);
            else if (labelId == R.id.btnAddAppLabel) icon = btn.findViewById(R.id.btnAddAppIcon);
            else if (labelId == R.id.btnSettingsLabel) icon = btn.findViewById(R.id.btnSettingsIcon);
            else if (labelId == R.id.btnMenuToggleLabel) icon = btn.findViewById(R.id.btnMenuToggleIcon);
            applyIconDropShadow(icon, bgBrightBottom);
        } catch (Exception ignored) {}
    }

    private void applyIconContrast() {
        try {
            if (homeGrid != null) {
                for (int i = 0; i < homeGrid.getChildCount(); i++) {
                    View tile = homeGrid.getChildAt(i);
                    if (tile == null) continue;
                    // v7: sin velo detrás de la baldosa.
                    tile.setBackground(null);
                    applyLabelShadow(tile.findViewById(R.id.tileLabel), bgBrightBottom);
                    applyIconDropShadow(tile.findViewById(R.id.tileIcon), bgBrightBottom);
                }
            }
            applyActionButton(findViewById(R.id.btnAllApps), R.id.btnAllAppsLabel);
            applyActionButton(findViewById(R.id.btnFondo), R.id.btnFondoLabel);
            applyActionButton(findViewById(R.id.btnAddApp), R.id.btnAddAppLabel);
            applyActionButton(findViewById(R.id.btnSettings), R.id.btnSettingsLabel);
            applyActionButton(findViewById(R.id.btnMenuToggle), R.id.btnMenuToggleLabel);
            applyClockContrast();
            applyPlayerContrast();
        } catch (Exception ignored) {}
    }

    // Reloj transparente (v6): leftPanel ya no lleva ningún fondo sólido
    // (ver activity_main.xml y los setBackgroundColor(TRANSPARENT) de
    // applyBackgroundUri / loadSavedTheme / resetBackground). El texto
    // blanco se sostiene con un halo negro (sombra sin desplazamiento
    // lateral, radio grande): es el mismo truco de los subtítulos, el halo
    // dibuja el contorno de cada letra sobre el fondo. Si el fondo es
    // claro (bgBright, luminosidad global > 0,55) el halo es más fuerte
    // (radio 8, negro 90%) y la fecha/clima pasan de gris apagado a blanco,
    // porque el gris #BDBDBD sobre blanco casi no se lee; si es oscuro el
    // halo es más suave (radio 5, negro 80%) y fecha/clima quedan en gris.
    private void applyClockContrast() {
        try {
            float radius = bgBright ? 8f : 5f;
            int shadow = bgBright ? 0xE6000000 : 0xCC000000;
            int subColor = bgBright ? 0xFFFFFFFF : 0xFFBDBDBD;
            if (monthText != null) {
                monthText.setTextColor(0xFFFFFFFF);
                monthText.setShadowLayer(radius, 0f, 2f, shadow);
            }
            if (clockText != null) {
                clockText.setTextColor(0xFFFFFFFF);
                clockText.setShadowLayer(radius, 0f, 2f, shadow);
            }
            if (dateText != null) {
                dateText.setTextColor(subColor);
                dateText.setShadowLayer(radius, 0f, 2f, shadow);
            }
            if (weatherText != null) {
                weatherText.setTextColor(subColor);
                weatherText.setShadowLayer(radius, 0f, 2f, shadow);
            }
        } catch (Exception ignored) {}
    }

    // ---- Reproductor "Sonando ahora" (v8) ----
    // Cómo funciona: MediaListener (NotificationListenerService) le pide
    // al MediaSessionManager las sesiones de medios activas del sistema
    // y guarda la que está sonando en MediaHub (título, artista, app,
    // sonando/pausa). Aquí solo se lee ese estado una vez por segundo
    // mientras el launcher está visible.
    //
    // Sin el permiso de acceso a notificaciones, Android no arranca el
    // servicio y MediaHub siempre está vacío: el reproductor no aparece.
    // Por eso la primera vez sale un aviso (showPlayerHintOnce) y en
    // Ajustes hay un botón para activarlo, en vez de no mostrar nada
    // sin explicar por qué.
    //
    // El reproductor es transparente, como el reloj: sin caja detrás,
    // solo texto blanco con el mismo halo del reloj e iconos con sombra
    // por elevación. Vive en el hueco vacío entre el reloj y la rejilla,
    // a la derecha, para no tapar ni el reloj ni los iconos.
    //
    // Se esconde solo: si no hay sesión, si no hay título, si lleva
    // más de 30 s en pausa, o si el usuario lo oculta con pulsación
    // larga (entonces no vuelve hasta que suene otra cosa).
    private void wirePlayerControls() {
        try {
            if (playerPrev != null) playerPrev.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    MediaHub.transport("prev");
                    refreshPlayerSoon();
                }
            });
            if (playerNext != null) playerNext.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    MediaHub.transport("next");
                    refreshPlayerSoon();
                }
            });
            if (playerPlayPause != null) playerPlayPause.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    MediaHub.Track t = MediaHub.get();
                    MediaHub.transport(t != null && t.playing ? "pause" : "play");
                    refreshPlayerSoon();
                }
            });
            // v25: aleatorio. Activa/desactiva el shuffle de la app que
            // está sonando; el estado se lee en refreshPlayer().
            if (playerShuffle != null) playerShuffle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    MediaHub.toggleShuffle();
                    refreshPlayerSoon();
                }
            });
            if (playerCard != null) {
                // Tocar el reproductor abre la app que está sonando.
                // v9: en modo Mover, tocarlo lo cambia de sitio.
                playerCard.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (editMode) { cyclePlayerPosition(); return; }
                        MediaHub.Track t = MediaHub.get();
                        if (t != null && t.pkg != null && !t.pkg.isEmpty()) {
                            try {
                                Intent i = getPackageManager().getLaunchIntentForPackage(t.pkg);
                                if (i != null) {
                                    // v15: como en el resto de lanzamientos,
                                    // tarea nueva: Atrás desde esa app vuelve
                                    // al inicio del launcher. v16: además
                                    // RESET_TASK_IF_NEEDED (como StradaOS).
                                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                                    startActivity(i);
                                }
                            } catch (Exception ignored) {}
                        }
                    }
                });
                // Pulsación larga: ocultar este tema hasta que suene otro.
                // v9: en modo Mover, la pulsación larga lo cambia de sitio
                // en vez de ocultarlo.
                playerCard.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) {
                        if (editMode) { cyclePlayerPosition(); return true; }
                        playerDismissedKey = lastPlayerKey;
                        refreshPlayer();
                        Toast.makeText(MainActivity.this,
                                "Reproductor oculto: vuelve cuando suene otra cosa",
                                Toast.LENGTH_SHORT).show();
                        return true;
                    }
                });
            }
        } catch (Exception ignored) {}
    }

    // Refresco único 300 ms después de tocar un control: el cambio
    // de estado llega por el servicio y se refleja sin esperar al
    // siguiente tick de 1 s. NO se reprograma playerTick aquí: eso
    // duplicaría el bucle de sondeo.
    private void refreshPlayerSoon() {
        try {
            playerHandler.postDelayed(new Runnable() {
                @Override public void run() { refreshPlayer(); }
            }, 300);
        } catch (Exception ignored) {}
    }

    private void refreshPlayer() {
        try {
            if (playerCard == null) return;
            MediaHub.Track t = MediaHub.get();
            if (t == null || t.title == null || t.title.trim().isEmpty()) {
                playerCard.setVisibility(View.GONE);
                playerPausedSince = 0;
                return;
            }
            String key = (t.pkg == null ? "" : t.pkg) + "|" + t.title;
            if (!key.equals(lastPlayerKey)) {
                lastPlayerKey = key;
                playerPausedSince = 0;
                playerDismissedKey = "";
            }
            if (key.equals(playerDismissedKey)) {
                playerCard.setVisibility(View.GONE);
                return;
            }
            long now = System.currentTimeMillis();
            if (t.playing) {
                playerPausedSince = 0;
            } else {
                if (playerPausedSince == 0) playerPausedSince = now;
                if (now - playerPausedSince > PLAYER_HIDE_AFTER_PAUSE_MS) {
                    playerCard.setVisibility(View.GONE);
                    return;
                }
            }
            playerApp.setText(t.appLabel == null || t.appLabel.isEmpty() ? "" : t.appLabel);
            playerTitle.setText(t.title);
            playerArtist.setText(t.artist == null ? "" : t.artist);
            playerArtist.setVisibility(
                    t.artist == null || t.artist.trim().isEmpty() ? View.GONE : View.VISIBLE);
            playerPlayPause.setImageResource(t.playing
                    ? android.R.drawable.ic_media_pause
                    : android.R.drawable.ic_media_play);
            // v25: aleatorio. Se lee el modo de la sesión en cada
            // refresco (1 s), así el botón refleja el estado aunque
            // cambie desde la propia app o al cambiar de app. Activado
            // (ALL o GROUP) se tiñe con el color de acento; si la app
            // no anuncia que lo soporta, se atenúa pero sigue intentándolo.
            if (playerShuffle != null) {
                int mode = MediaHub.getShuffleMode();
                boolean shuffleOn = mode == MediaHub.SHUFFLE_ALL
                        || mode == MediaHub.SHUFFLE_GROUP;
                if (shuffleOn) playerShuffle.setColorFilter(accent);
                else playerShuffle.clearColorFilter();
                playerShuffle.setAlpha(MediaHub.isShuffleSupported() ? 1.0f : 0.45f);
            }
            applyPlayerContrast();
            playerCard.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {
            try { if (playerCard != null) playerCard.setVisibility(View.GONE); } catch (Exception ignored2) {}
        }
    }

    // Halo del reloj aplicado al reproductor: el fondo es transparente
    // (v6/v7), así que el texto se sostiene con sombra, más fuerte si
    // el fondo es claro. Los iconos de control llevan sombra por elevación.
    private void applyPlayerContrast() {
        try {
            float radius = bgBright ? 8f : 5f;
            int shadow = bgBright ? 0xE6000000 : 0xCC000000;
            if (playerApp != null) {
                playerApp.setTextColor(bgBright ? 0xFFFFFFFF : 0xFFBDBDBD);
                playerApp.setShadowLayer(radius, 0f, 2f, shadow);
            }
            if (playerTitle != null) {
                playerTitle.setTextColor(0xFFFFFFFF);
                playerTitle.setShadowLayer(radius, 0f, 2f, shadow);
            }
            if (playerArtist != null) {
                playerArtist.setTextColor(bgBright ? 0xFFFFFFFF : 0xFFBDBDBD);
                playerArtist.setShadowLayer(radius, 0f, 2f, shadow);
            }
            applyIconDropShadow(playerPrev, bgBright);
            applyIconDropShadow(playerPlayPause, bgBright);
            applyIconDropShadow(playerNext, bgBright);
            applyIconDropShadow(playerShuffle, bgBright);
        } catch (Exception ignored) {}
    }

    private boolean isNotificationAccessGranted() {
        try {
            String enabled = Settings.Secure.getString(getContentResolver(),
                    "enabled_notification_listeners");
            return enabled != null && enabled.contains(getPackageName());
        } catch (Exception ignored) {
            return false;
        }
    }

    private void showPlayerHintOnce() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!isNotificationAccessGranted() && !p.getBoolean(KEY_PLAYER_HINT, false)) {
                p.edit().putBoolean(KEY_PLAYER_HINT, true).apply();
                Toast.makeText(this, R.string.player_hint, Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {}
    }

    private void openNotificationListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {}
        }
    }

    // ---- Ajustes: color de acento y tamaño (v8) ----
    // Se abre con el botón Ajustes de la fila de abajo o con pulsación
    // larga sobre una zona vacía del fondo.
    // - Color: 6 colores + "Auto" (el que sale del fondo). El manual
    //   manda sobre el automático hasta que se elige Auto o se resetea
    //   el fondo con pulsación larga en Fondo. No pelea con el contraste
    //   adaptativo: el acento solo pinta la línea del reloj y los
    //   círculos de letra; las sombras/halos se siguen calculando con
    //   la luminosidad del fondo.
    // - Tamaño: chico (0,85x), mediano (1x) o grande (1,18x). Escala
    //   reloj, fecha, clima, iconos, etiquetas y reproductor. Se guarda
    //   y sobrevive a reinicios.
    private float uiScaleFactor() {
        if (uiSize == 0) return 0.85f;
        if (uiSize == 2) return 1.18f;
        return 1.0f;
    }

    private void applyUiSize() {
        try {
            float f = uiScaleFactor();
            if (monthText != null) monthText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 58f * f);
            if (clockText != null) clockText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 38f * f);
            if (dateText != null) dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f * f);
            if (weatherText != null) weatherText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * f);
            if (accentLine != null) {
                ViewGroup.LayoutParams lp = accentLine.getLayoutParams();
                lp.width = dpToPx(120f * f);
                accentLine.setLayoutParams(lp);
            }
            tileIconDp = 56f * f;
            tileWidthDp = 104f * f;
            tileLabelSp = 13f * f;
            tileLetterSp = 24f * f;
            applyActionSize(findViewById(R.id.btnAllApps), R.id.btnAllAppsIcon, R.id.btnAllAppsLabel, f);
            applyActionSize(findViewById(R.id.btnFondo), R.id.btnFondoIcon, R.id.btnFondoLabel, f);
            applyActionSize(findViewById(R.id.btnAddApp), R.id.btnAddAppIcon, R.id.btnAddAppLabel, f);
            applyActionSize(findViewById(R.id.btnSettings), R.id.btnSettingsIcon, R.id.btnSettingsLabel, f);
            applyActionSize(findViewById(R.id.btnMenuToggle), R.id.btnMenuToggleIcon, R.id.btnMenuToggleLabel, f);
            if (playerTitle != null) playerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f * f);
            if (playerArtist != null) playerArtist.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * f);
            if (playerApp != null) playerApp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f * f);
            applyPlayerIconSize(playerPrev, 44f * f);
            applyPlayerIconSize(playerPlayPause, 52f * f);
            applyPlayerIconSize(playerNext, 44f * f);
            applyPlayerIconSize(playerShuffle, 44f * f);
        } catch (Exception ignored) {}
    }

    private void applyActionSize(View btn, int iconId, int labelId, float f) {
        try {
            if (btn == null) return;
            ImageView icon = btn.findViewById(iconId);
            if (icon != null) {
                ViewGroup.LayoutParams lp = icon.getLayoutParams();
                lp.width = dpToPx(44f * f);
                lp.height = dpToPx(44f * f);
                icon.setLayoutParams(lp);
            }
            TextView label = btn.findViewById(labelId);
            if (label != null) label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * f);
        } catch (Exception ignored) {}
    }

    private void applyPlayerIconSize(ImageView v, float dp) {
        try {
            if (v == null) return;
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            lp.width = dpToPx(dp);
            lp.height = dpToPx(dp);
            v.setLayoutParams(lp);
        } catch (Exception ignored) {}
    }

    private TextView settingsSectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(0xFFFFFFFF);
        tv.setPadding(0, dpToPx(16), 0, dpToPx(8));
        return tv;
    }

    private void showSettingsDialog() {
        try {
            final int[] accentColors = {
                    0xFF4FC3F7, 0xFFEF5350, 0xFF66BB6A,
                    0xFFFFA726, 0xFFAB47BC, 0xFFEC407A
            };
            final Button[] swatches = new Button[accentColors.length];
            final Button[] autoBtn = new Button[1];
            final Button[] sizeBtns = new Button[3];

            ScrollView scroll = new ScrollView(this);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dpToPx(20), dpToPx(8), dpToPx(20), dpToPx(8));
            scroll.addView(root);

            // --- Color de acento ---
            root.addView(settingsSectionLabel(getString(R.string.settings_accent)));
            LinearLayout colorRow = new LinearLayout(this);
            colorRow.setOrientation(LinearLayout.HORIZONTAL);
            colorRow.setGravity(Gravity.CENTER_VERTICAL);
            root.addView(colorRow);

            final Button auto = new Button(this);
            auto.setText(R.string.settings_accent_auto);
            auto.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            auto.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    manualAccent = -1;
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit().putInt(KEY_ACCENT_MANUAL, -1).apply();
                    applyAccentToUi();
                    refreshAccentSelection(swatches, autoBtn[0], accentColors);
                    Toast.makeText(MainActivity.this,
                            "Color automático (del fondo)", Toast.LENGTH_SHORT).show();
                }
            });
            autoBtn[0] = auto;
            colorRow.addView(auto);

            for (int i = 0; i < accentColors.length; i++) {
                final int color = accentColors[i];
                Button b = new Button(this);
                b.setBackgroundColor(color);
                b.setText("");
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        dpToPx(40), dpToPx(40));
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        manualAccent = color;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_ACCENT_MANUAL, color).apply();
                        applyAccentToUi();
                        refreshAccentSelection(swatches, autoBtn[0], accentColors);
                    }
                });
                swatches[i] = b;
                colorRow.addView(b);
            }
            refreshAccentSelection(swatches, autoBtn[0], accentColors);

            // --- Tamaño ---
            root.addView(settingsSectionLabel(getString(R.string.settings_size)));
            LinearLayout sizeRow = new LinearLayout(this);
            sizeRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(sizeRow);
            final String[] sizeLabels = {
                    getString(R.string.settings_size_small),
                    getString(R.string.settings_size_medium),
                    getString(R.string.settings_size_large)
            };
            for (int i = 0; i < 3; i++) {
                final int size = i;
                Button b = new Button(this);
                b.setText(sizeLabels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        uiSize = size;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_UI_SIZE, size).apply();
                        applyUiSize();
                        buildHomeGrid();
                        refreshSizeSelection(sizeBtns);
                    }
                });
                sizeBtns[i] = b;
                sizeRow.addView(b);
            }
            refreshSizeSelection(sizeBtns);

            // --- Fondo del cajón "Todas las apps" (v14) ---
            // Dos opciones: Normal (mismo wallpaper del inicio, sin
            // invertir, por defecto) o Invertido (colores invertidos,
            // v10). Se guarda y AllAppsActivity lo aplica al abrir el
            // cajón; en ambos modos hay velo oscuro adaptativo y halo.
            root.addView(settingsSectionLabel(getString(R.string.settings_drawer)));
            LinearLayout drawerRow = new LinearLayout(this);
            drawerRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(drawerRow);
            final String[] drawerLabels = {
                    getString(R.string.settings_drawer_normal),
                    getString(R.string.settings_drawer_inverted)
            };
            final Button[] drawerBtns = new Button[2];
            for (int i = 0; i < 2; i++) {
                final int mode = i;
                Button b = new Button(this);
                b.setText(drawerLabels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        drawerMode = mode;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_DRAWER_MODE, mode).apply();
                        refreshDrawerModeSelection(drawerBtns);
                    }
                });
                drawerBtns[i] = b;
                drawerRow.addView(b);
            }
            refreshDrawerModeSelection(drawerBtns);

            // --- Sombra de iconos (v24) ---
            // Tres opciones: Suave (v7, por defecto), Fuerte (halo más
            // grueso y sombra del icono más marcada) o Texto oscuro
            // (pastilla oscura solo detrás del texto de la etiqueta).
            // Se aplica en el momento a los iconos del inicio y a los
            // botones de acción; el reloj y el reproductor no cambian.
            root.addView(settingsSectionLabel(getString(R.string.settings_shadow)));
            LinearLayout shadowRow = new LinearLayout(this);
            shadowRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(shadowRow);
            final String[] shadowLabels = {
                    getString(R.string.settings_shadow_soft),
                    getString(R.string.settings_shadow_strong),
                    getString(R.string.settings_shadow_pill)
            };
            final Button[] shadowBtns = new Button[3];
            for (int i = 0; i < 3; i++) {
                final int mode = i;
                Button b = new Button(this);
                b.setText(shadowLabels[i]);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(dpToPx(4), 0, dpToPx(4), 0);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        iconShadowMode = mode;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                                .edit().putInt(KEY_ICON_SHADOW, mode).apply();
                        applyIconContrast();
                        refreshIconShadowSelection(shadowBtns);
                    }
                });
                shadowBtns[i] = b;
                shadowRow.addView(b);
            }
            refreshIconShadowSelection(shadowBtns);

            // --- Mover y ordenar (v9) ---
            root.addView(settingsSectionLabel(getString(R.string.settings_move)));
            TextView moveHelp = new TextView(this);
            moveHelp.setText(getString(R.string.settings_move_help));
            moveHelp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            moveHelp.setTextColor(0xFFFFFFFF);
            root.addView(moveHelp);
            Button moveBtn = new Button(this);
            moveBtn.setText(R.string.settings_move_open);
            moveBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            LinearLayout.LayoutParams moveLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            moveLp.topMargin = dpToPx(8);
            moveBtn.setLayoutParams(moveLp);
            moveBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showMoveDialog(); }
            });
            root.addView(moveBtn);

            // --- Reproductor ---
            root.addView(settingsSectionLabel(getString(R.string.settings_player)));
            TextView playerStatus = new TextView(this);
            boolean granted = isNotificationAccessGranted();
            playerStatus.setText(granted
                    ? getString(R.string.settings_player_on)
                    : getString(R.string.settings_player_off));
            playerStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            playerStatus.setTextColor(0xFFFFFFFF);
            root.addView(playerStatus);
            if (!granted) {
                Button enable = new Button(this);
                enable.setText(R.string.settings_player_enable);
                enable.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dpToPx(8);
                enable.setLayoutParams(lp);
                enable.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        openNotificationListenerSettings();
                    }
                });
                root.addView(enable);
            }

            // --- Actualización en la app (v11) ---
            // Sin abrir otra app: el launcher baja el
            // update.json y el APK nuevo desde el enlace configurado
            // y abre el instalador del sistema (que pide confirmar
            // "Instalar" una vez). Sin enlace configurado no hace nada.
            root.addView(settingsSectionLabel(getString(R.string.settings_update)));
            TextView updateStatus = new TextView(this);
            updateStatus.setText(getString(R.string.settings_update_current,
                    currentVersionCode())
                    + (updateUrl == null || updateUrl.trim().isEmpty()
                    ? "\n" + getString(R.string.settings_update_not_configured)
                    : "\n" + getString(R.string.settings_update_configured)));
            updateStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            updateStatus.setTextColor(0xFFFFFFFF);
            root.addView(updateStatus);
            TextView updateHelp = new TextView(this);
            updateHelp.setText(R.string.settings_update_help);
            updateHelp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            updateHelp.setTextColor(0xFFBDBDBD);
            root.addView(updateHelp);
            final EditText updateField = new EditText(this);
            updateField.setHint(R.string.settings_update_link_hint);
            updateField.setText(updateUrl == null ? "" : updateUrl);
            updateField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            updateField.setTextColor(0xFFFFFFFF);
            updateField.setHintTextColor(0xFF9E9E9E);
            updateField.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_URI);
            updateField.setSingleLine(true);
            LinearLayout.LayoutParams updateLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            updateLp.topMargin = dpToPx(8);
            updateField.setLayoutParams(updateLp);
            root.addView(updateField);
            LinearLayout updateRow = new LinearLayout(this);
            updateRow.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(updateRow);
            Button saveLink = new Button(this);
            saveLink.setText(R.string.settings_update_save);
            saveLink.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            saveLp.setMargins(0, dpToPx(8), dpToPx(4), 0);
            saveLink.setLayoutParams(saveLp);
            saveLink.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    updateUrl = updateField.getText().toString().trim();
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit().putString(KEY_UPDATE_URL, updateUrl).apply();
                    Toast.makeText(MainActivity.this,
                            R.string.settings_update_saved, Toast.LENGTH_SHORT).show();
                }
            });
            updateRow.addView(saveLink);
            final AlertDialog[] settingsDlg = new AlertDialog[1];
            Button checkUpdate = new Button(this);
            checkUpdate.setText(R.string.settings_update_check);
            checkUpdate.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            LinearLayout.LayoutParams checkLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            checkLp.setMargins(dpToPx(4), dpToPx(8), 0, 0);
            checkUpdate.setLayoutParams(checkLp);
            checkUpdate.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    updateUrl = updateField.getText().toString().trim();
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit().putString(KEY_UPDATE_URL, updateUrl).apply();
                    if (settingsDlg[0] != null) settingsDlg[0].dismiss();
                    checkForUpdate();
                }
            });
            updateRow.addView(checkUpdate);

            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle(R.string.settings_title)
                    .setView(scroll)
                    .setNegativeButton(R.string.settings_close, null)
                    .show();
            settingsDlg[0] = dlg;
        } catch (Exception ignored) {}
    }

    private void refreshAccentSelection(Button[] swatches, Button autoBtn, int[] colors) {
        try {
            if (autoBtn != null) {
                autoBtn.setText(manualAccent < 0
                        ? getString(R.string.settings_accent_auto) + " ✓"
                        : getString(R.string.settings_accent_auto));
            }
            for (int i = 0; i < swatches.length; i++) {
                if (swatches[i] == null) continue;
                swatches[i].setText(colors[i] == manualAccent ? "✓" : "");
                swatches[i].setTextColor(0xFFFFFFFF);
            }
        } catch (Exception ignored) {}
    }

    private void refreshSizeSelection(Button[] sizeBtns) {
        try {
            for (int i = 0; i < sizeBtns.length; i++) {
                if (sizeBtns[i] == null) continue;
                if (i == uiSize) {
                    sizeBtns[i].setBackgroundColor(effectiveAccent());
                    sizeBtns[i].setTextColor(0xFF000000);
                } else {
                    sizeBtns[i].setBackgroundColor(0x33FFFFFF);
                    sizeBtns[i].setTextColor(0xFFFFFFFF);
                }
            }
        } catch (Exception ignored) {}
    }

    private void refreshDrawerModeSelection(Button[] drawerBtns) {
        try {
            for (int i = 0; i < drawerBtns.length; i++) {
                if (drawerBtns[i] == null) continue;
                if (i == drawerMode) {
                    drawerBtns[i].setBackgroundColor(effectiveAccent());
                    drawerBtns[i].setTextColor(0xFF000000);
                } else {
                    drawerBtns[i].setBackgroundColor(0x33FFFFFF);
                    drawerBtns[i].setTextColor(0xFFFFFFFF);
                }
            }
        } catch (Exception ignored) {}
    }

    private void refreshIconShadowSelection(Button[] shadowBtns) {
        try {
            for (int i = 0; i < shadowBtns.length; i++) {
                if (shadowBtns[i] == null) continue;
                if (i == iconShadowMode) {
                    shadowBtns[i].setBackgroundColor(effectiveAccent());
                    shadowBtns[i].setTextColor(0xFF000000);
                } else {
                    shadowBtns[i].setBackgroundColor(0x33FFFFFF);
                    shadowBtns[i].setTextColor(0xFFFFFFFF);
                }
            }
        } catch (Exception ignored) {}
    }

    // ---- Actualización en la app (v11) ----
    // Cómo funciona:
    // 1. El responsable de la publicación sube el APK nuevo y un
    //    update.json al host del proyecto y los hace públicos.
    // 2. En Ajustes > Actualización se pega el enlace de update.json
    //    (o solo su ID). El enlace se guarda en SharedPreferences.
    // 3. Al tocar "Actualizar", el launcher baja update.json por su
    //    enlace directo, compara versionCode con el instalado y, si hay
    //    versión nueva, baja el APK a la caché y abre el instalador del
    //    sistema. Android SIEMPRE pide confirmar "Instalar" una vez: es
    //    un paso de seguridad del sistema, no se puede instalar en silencio.
    // El enlace puede ser un enlace directo público (por ejemplo de
    // Google Drive o de GitHub): no necesita cuenta ni claves, solo
    // internet (hotspot del celular). El APK pesa ~80 KB, así que un
    // host como Drive no muestra la página de aviso de virus que sale
    // con archivos grandes; si un día saliera, el chequeo falla con un
    // mensaje claro en vez de instalar un archivo HTML.
    private int currentVersionCode() {
        try {
            return (int) getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
        } catch (Exception e) {
            return 0;
        }
    }

    private void updateToast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Saca el ID de un archivo de Drive de casi cualquier forma en que
    // se pegue: enlace para compartir (/file/d/ID/view), enlace uc,
    // enlace de descarga, o el ID solo. (El actualizador acepta
    // cualquier URL http(s) de update.json; el formato de Drive es
    // solo una de las formas admitidas.)
    private String extractDriveFileId(String text) {
        if (text == null) return null;
        text = text.trim();
        if (text.isEmpty()) return null;
        int d = text.indexOf("/d/");
        if (d >= 0) {
            String rest = text.substring(d + 3);
            int end = rest.indexOf('/');
            if (end >= 0) rest = rest.substring(0, end);
            int q = rest.indexOf('?');
            if (q >= 0) rest = rest.substring(0, q);
            if (!rest.isEmpty()) return rest;
        }
        int id = text.indexOf("id=");
        if (id >= 0) {
            String rest = text.substring(id + 3);
            int amp = rest.indexOf('&');
            if (amp >= 0) rest = rest.substring(0, amp);
            if (!rest.isEmpty()) return rest;
        }
        // Solo el ID: letras, números, guiones y guiones bajos.
        if (text.matches("[A-Za-z0-9_-]{20,}")) return text;
        return null;
    }

    private String driveDownloadUrl(String fileId) {
        return "https://drive.google.com/uc?export=download&id=" + fileId;
    }

    // Convierte lo que pegó el usuario en la URL directa a bajar:
    // enlace de Drive -> uc?export=download; ID solo -> lo mismo;
    // cualquier otra URL http(s) se usa tal cual (por si un día el
    // update.json vive en otro host). Devuelve null si no se entiende.
    private String normalizeUpdateLink(String input) {
        if (input == null) return null;
        input = input.trim();
        if (input.isEmpty()) return null;
        if (input.startsWith("http://") || input.startsWith("https://")) {
            if (input.contains("drive.google.com")) {
                String fileId = extractDriveFileId(input);
                if (fileId != null) return driveDownloadUrl(fileId);
                return input;
            }
            return input;
        }
        String fileId = extractDriveFileId(input);
        if (fileId != null) return driveDownloadUrl(fileId);
        return null;
    }

    // Baja una URL completa a memoria (update.json y el APK son chicos).
    // Sigue redirecciones y rechaza páginas HTML (el aviso de virus de
    // Drive) en vez de tratarlas como archivo.
    // v22: solo https y con tope de tamaño (MAX_DOWNLOAD_BYTES).
    private static final int MAX_DOWNLOAD_BYTES = 5 * 1024 * 1024;

    private byte[] fetchBytes(String urlStr) throws Exception {
        HttpURLConnection c = null;
        try {
            if (urlStr == null || !urlStr.startsWith("https://")) {
                throw new Exception("Solo se permiten enlaces https");
            }
            URL url = new URL(urlStr);
            c = (HttpURLConnection) url.openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "LauncherEstereo-Updater");
            c.connect();
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new Exception("HTTP " + code);
            }
            // Tras redirecciones, la URL final tiene que seguir siendo https.
            if (!"https".equals(c.getURL().getProtocol())) {
                throw new Exception("La descarga salió de https");
            }
            String type = c.getContentType();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            InputStream in = c.getInputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > MAX_DOWNLOAD_BYTES) {
                    in.close();
                    throw new Exception("Archivo demasiado grande");
                }
            }
            in.close();
            byte[] data = out.toByteArray();
            if (data.length == 0) throw new Exception("Archivo vacío");
            // Página HTML = Drive mostró un aviso en vez del archivo.
            if (type != null && type.contains("text/html")) {
                throw new Exception("Drive mostró una página en vez del archivo");
            }
            return data;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // v22: hash SHA-256 en hexadecimal minúscula.
    private static String sha256Hex(byte[] data) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        byte[] h = md.digest(data);
        StringBuilder sb = new StringBuilder(h.length * 2);
        for (byte b : h) sb.append(String.format(Locale.ROOT, "%02x", b));
        return sb.toString();
    }

    private boolean looksLikeApk(byte[] data) {
        return data != null && data.length > 4
                && data[0] == 'P' && data[1] == 'K';
    }

    private File saveUpdateApk(byte[] data) throws Exception {
        File dir = new File(getCacheDir(), "updates");
        if (!dir.exists()) dir.mkdirs();
        File apk = new File(dir, "launcher-update.apk");
        FileOutputStream out = new FileOutputStream(apk);
        try { out.write(data); } finally { out.close(); }
        return apk;
    }

    // Punto de entrada: botón "Actualizar" en Ajustes. Todo el trabajo
    // de red va en un hilo aparte; los mensajes salen con toasts.
    private void checkForUpdate() {
        final String link = normalizeUpdateLink(updateUrl);
        if (link == null) {
            Toast.makeText(this, R.string.settings_update_not_configured,
                    Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, R.string.settings_update_checking,
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    byte[] data = fetchBytes(link);
                    if (looksLikeApk(data)) {
                        // v22: ya no se instala un APK pegado directamente,
                        // porque no hay forma de verificarlo. El enlace debe
                        // ser el de update.json (que lleva el sha256).
                        updateToast("El enlace debe ser el de update.json, no el del APK");
                        return;
                    }
                    String text = new String(data, "UTF-8").trim();
                    JSONObject json;
                    try {
                        json = new JSONObject(text);
                    } catch (Exception e) {
                        updateToast(getString(R.string.settings_update_bad_json));
                        return;
                    }
                    int remote = json.optInt("versionCode", -1);
                    if (remote < 0) {
                        updateToast(getString(R.string.settings_update_bad_json));
                        return;
                    }
                    int current = currentVersionCode();
                    if (remote <= current) {
                        updateToast(getString(R.string.settings_update_up_to_date, current));
                        return;
                    }
                    String apkUrl = json.optString("apkUrl", "").trim();
                    String apkId = json.optString("apkId", "").trim();
                    if (apkUrl.isEmpty() && !apkId.isEmpty()) {
                        apkUrl = driveDownloadUrl(apkId);
                    }
                    if (apkUrl.isEmpty()) {
                        updateToast(getString(R.string.settings_update_no_apk));
                        return;
                    }
                    // v22: el update.json debe traer el sha256 del APK.
                    String expectedHash = json.optString("sha256", "").trim().toLowerCase(Locale.ROOT);
                    if (!expectedHash.matches("[0-9a-f]{64}")) {
                        updateToast("update.json no trae un sha256 válido; no se instala");
                        return;
                    }
                    updateToast(getString(R.string.settings_update_downloading));
                    byte[] apkData = fetchBytes(apkUrl);
                    if (!looksLikeApk(apkData)) {
                        updateToast(getString(R.string.settings_update_bad_apk));
                        return;
                    }
                    String actualHash = sha256Hex(apkData);
                    if (!expectedHash.equals(actualHash)) {
                        android.util.Log.w("LauncherUpdate", "sha256 no coincide: esperado="
                                + expectedHash + " real=" + actualHash);
                        updateToast("El APK descargado no coincide con el sha256; no se instala");
                        return;
                    }
                    File apkFile = saveUpdateApk(apkData);
                    // v22: el APK debe ser de este mismo paquete y de la versión anunciada.
                    android.content.pm.PackageInfo info = getPackageManager()
                            .getPackageArchiveInfo(apkFile.getAbsolutePath(), 0);
                    if (info == null || !getPackageName().equals(info.packageName)
                            || (int) info.getLongVersionCode() != remote) {
                        updateToast("El APK no corresponde a esta app o a la versión anunciada");
                        return;
                    }
                    installApk(apkFile);
                } catch (java.net.UnknownHostException e) {
                    updateToast(getString(R.string.settings_update_no_internet));
                } catch (Exception e) {
                    android.util.Log.w("LauncherUpdate", "Fallo al actualizar", e);
                    updateToast(getString(R.string.settings_update_failed,
                            e.getMessage() == null ? "" : e.getMessage()));
                }
            }
        }).start();
    }

    // Instala el APK descargado. Ruta principal: PackageInstaller
    // (sesión MODE_FULL_INSTALL); el sistema muestra su diálogo de
    // confirmación y UpdateInstallReceiver avisa el resultado.
    // Si eso falla (firmware raro del estéreo), respaldo: ACTION_VIEW
    // con el APK servido por ApkProvider. Si el sistema no permite
    // instalar apps desconocidas, se abre esa pantalla de Ajustes.
    private void installApk(File apk) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (!getPackageManager().canRequestPackageInstalls()) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            Toast.makeText(MainActivity.this,
                                    R.string.settings_update_unknown_sources,
                                    Toast.LENGTH_LONG).show();
                            try {
                                Intent i = new Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:" + getPackageName()));
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(i);
                            } catch (Exception ignored) {}
                        }
                    });
                    return;
                }
            }
            PackageInstaller installer = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(
                            PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            // v22: la sesión solo puede instalar esta misma app.
            params.setAppPackageName(getPackageName());
            int sessionId = installer.createSession(params);
            PackageInstaller.Session session = installer.openSession(sessionId);
            try {
                OutputStream out = session.openWrite("launcher-update", 0, apk.length());
                InputStream in = new java.io.FileInputStream(apk);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                in.close();
                session.fsync(out);
                out.close();
            } catch (Exception e) {
                try { session.close(); } catch (Exception ignored) {}
                try { installer.abandonSession(sessionId); } catch (Exception ignored) {}
                throw e;
            }
            Intent result = new Intent(this, UpdateInstallReceiver.class);
            // v22: PackageInstaller necesita un PendingIntent MUTABLE para
            // añadir EXTRA_STATUS y EXTRA_INTENT (el intent es explícito).
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                flags |= PendingIntent.FLAG_MUTABLE;
            }
            PendingIntent pi = PendingIntent.getBroadcast(
                    this, sessionId, result, flags);
            session.commit(pi.getIntentSender());
            session.close();
            updateToast(getString(R.string.settings_update_installing));
        } catch (Exception e) {
            android.util.Log.w("LauncherUpdate", "PackageInstaller falló, usando respaldo", e);
            // Respaldo: abrir el APK con el instalador del sistema.
            try {
                installApkViaIntent(apk);
            } catch (Exception e2) {
                updateToast(getString(R.string.settings_update_failed,
                        e2.getMessage() == null ? "" : e2.getMessage()));
            }
        }
    }

    private void installApkViaIntent(final File apk) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    Uri uri = Uri.parse("content://"
                            + ApkProvider.AUTHORITY + "/launcher-update.apk");
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(uri, "application/vnd.android.package-archive");
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            getString(R.string.settings_update_failed,
                                    e.getMessage() == null ? "" : e.getMessage()),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    // ---- Lanzar apps instaladas, con fallbacks y sin crashear ----
    private void launchHomeItem(HomeItem item) {
        if (item.pkgs != null && launchAnyPackage(item.pkgs)) return;
        if (item.needles != null && launchAppByLabel(item.needles)) return;
        if ("Radio FM".equals(item.label) && launchAppByLabel("fm", "radio")) return;
        if (item.web != null) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(item.web));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                startActivity(i);
                return;
            } catch (Exception ignored) {}
        }
        // Cámara: si no se pudo abrir ninguna app, no es que falte
        // instalar nada: la cámara de reversa se abre sola al meter
        // reversa, no hay app que abrir. Avisarlo así, en vez de
        // "No está instalada", que sonaría a que hay que bajar algo.
        if ("Cámara".equals(item.label)) {
            Toast.makeText(this, "La cámara de reversa se abre sola al poner reversa",
                    Toast.LENGTH_LONG).show();
            return;
        }
        // Web fallback para Maps/Chrome/YouTube Music cuando no están instalados.
        if ("Maps".equals(item.label)) openWeb("https://www.google.com/maps");
        else if ("Chrome".equals(item.label)) openWeb("https://www.google.com");
        else if ("YouTube Music".equals(item.label)) openWeb("https://music.youtube.com");
        else Toast.makeText(this, "No está instalada: " + item.label, Toast.LENGTH_SHORT).show();
    }

    private void openWeb(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
        } catch (Exception ignored) {}
    }

    private boolean launchAnyPackage(String[] pkgs) {
        if (pkgs == null) return false;
        PackageManager pm = getPackageManager();
        for (String pkg : pkgs) {
            try {
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i != null) {
                    // v16: RESET_TASK_IF_NEEDED (como StradaOS).
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                    startActivity(i);
                    return true;
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    private boolean launchAppByLabel(String... needles) {
        try {
            String pkg = findPackageByLabel(needles);
            if (pkg != null) {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    // v16: RESET_TASK_IF_NEEDED (como StradaOS): si la
                    // app ya estaba abierta, vuelve a su pantalla
                    // inicial para que Atrás regrese al launcher.
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                    startActivity(i);
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    // v16: paquete real de la primera app instalable cuyo nombre o
    // paquete contiene alguna de las agujas (mismo criterio que
    // launchAppByLabel). Se usa para "Desinstalar" en iconos sin
    // paquete fijo, como la Radio FM.
    private String findPackageByLabel(String... needles) {
        try {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
            for (ResolveInfo ri : list) {
                String label = String.valueOf(ri.loadLabel(pm)).toLowerCase(es);
                String pkg = ri.activityInfo.packageName.toLowerCase(es);
                for (String n : needles) {
                    if (label.contains(n) || pkg.contains(n)) {
                        return ri.activityInfo.packageName;
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    // ---- Fondo: elegir imagen, guardarla y sacar sus colores ----
    private void pickBackground() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQ_PICK_BG);
        } catch (Exception e) {
            try {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.setType("image/*");
                startActivityForResult(i, REQ_PICK_BG);
            } catch (Exception e2) {
                Toast.makeText(this, "No se pudo abrir el selector de imágenes", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_BG && resultCode == RESULT_OK && data != null && data.getData() != null) {
            applyBackgroundUri(data.getData());
        }
    }

    private void applyBackgroundUri(Uri uri) {
        try {
            // Copiar a almacenamiento interno: así el fondo sobrevive a reinicios
            // sin depender de permisos persistentes del selector.
            File out = new File(getFilesDir(), "bg.jpg");
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) { Toast.makeText(this, "No se pudo leer la imagen", Toast.LENGTH_SHORT).show(); return; }
            OutputStream os = new FileOutputStream(out);
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            os.close(); in.close();

            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(out.getAbsolutePath(), o);
            // Si la imagen es más chica que la pantalla, avisar: al llenar
            // la pantalla se va a ver suave y ningún cargador puede inventar
            // el detalle que la imagen no trae. El fondo NO se estira
            // deformándolo: el ImageView es centerCrop, así que una imagen
            // más ancha que la pantalla se recorta por los lados para
            // llenar sin deformar, y se amplía lo justo para cubrir el alto.
            if (o.outWidth > 0 && o.outHeight > 0
                    && (o.outWidth < 2000 || o.outHeight < 1200)) {
                Toast.makeText(this, "La imagen es de " + o.outWidth + "x" + o.outHeight
                        + ", menor que la pantalla: se recortan los lados "
                        + "para llenar sin deformar y se verá suave. "
                        + "Usa una imagen de al menos el tamaño de la pantalla para que se vea nítida.",
                        Toast.LENGTH_LONG).show();
            }
            Bitmap bmp = decodeBackground(out);
            if (bmp == null) { Toast.makeText(this, "Elige una imagen válida", Toast.LENGTH_SHORT).show(); return; }

            int[] theme = extractTheme(bmp);
            accent = theme[0];
            // theme = {acento, 1 si el fondo es claro (global), 1 si la zona
            // inferior (iconos) es clara}. Ver extractTheme (v6).
            bgBright = theme[1] == 1;
            bgBrightBottom = theme[2] == 1;
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            p.edit().putInt(KEY_ACCENT, accent).putBoolean(KEY_BG, true)
                    .putBoolean(KEY_BRIGHT, bgBright)
                    .putBoolean(KEY_BRIGHT_BOTTOM, bgBrightBottom).apply();
            bgImage.setImageBitmap(bmp);
            // v6: reloj transparente — sin panel sólido detrás de la
            // fecha/hora; la legibilidad la da el halo de applyClockContrast.
            leftPanel.setBackgroundColor(Color.TRANSPARENT);
            applyAccentToUi();
            Toast.makeText(this, "Fondo aplicado", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo aplicar el fondo", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Decodifica el fondo a resolución de pantalla (resolución de
     * referencia 2000x1200; en pantallas más chicas el bitmap se baja
     * solo hasta ese tamaño para no gastar memoria de más).
     *
     * BUG CORREGIDO (v5): antes se calculaba inSampleSize con
     * "while (outWidth/sample > 400 || outHeight/sample > 400) sample *= 2",
     * o sea la imagen se reducía a 400 px como máximo. Una imagen de
     * 2000x1200 quedaba en 250x150 y el ImageView (centerCrop, a pantalla
     * completa) la estiraba 8x: por eso se veía pixeleada al cambiar el
     * fondo. La copia guardada en bg.jpg sí era la original completa;
     * solo la decodificación en memoria la achicaba.
     *
     * Ahora el sample es el mayor (potencia de 2) que deja el bitmap
     * todavía >= 2000x1200: una imagen de 2000x1200 se carga 1:1, y una
     * imagen más grande (p. ej. 4000x3000) se baja solo hasta 2000x1500
     * para no gastar memoria de más (2000x1200 en ARGB_8888 son ~9,6 MB).
     * Si la imagen original es más chica que la pantalla, sample = 1: no
     * se puede inventar detalle, solo se estira lo menos posible y se
     * avisa al elegirla (ver applyBackgroundUri).
     * inScaled = false evita que el decodificador reescale por densidad.
     *
     * Ejemplo: una imagen de 1920x960 (proporción 2:1 frente a 1,67:1
     * de una pantalla 2000x1200). Aquí sample queda en 1, así que se
     * carga completa. El ImageView es centerCrop, por lo que NO se
     * estira deformándola: se escala por el lado que más falta (el alto,
     * factor 1200/960 = 1,25x) hasta 2400x1200 y se recortan ~200 px de
     * cada lado. Eso es un 25 % de ampliación vertical, no un 8x como
     * antes, y sin deformación; se verá algo suave por ser más chica
     * que la pantalla, pero nítida en proporción, no pixeleada. La
     * alternativa (fit con barras negras) dejaría
     * franjas arriba/abajo y no es lo que pide el diseño de fondo completo.
     */
    private static Bitmap decodeBackground(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= 2000
                    && bounds.outHeight / (sample * 2) >= 1200) {
                sample *= 2;
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            o.inScaled = false;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        } catch (OutOfMemoryError e) {
            // Imagen gigantesca: reintentar con la mitad de resolución.
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                o.inPreferredConfig = Bitmap.Config.ARGB_8888;
                o.inScaled = false;
                return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            } catch (Exception ignored) {
                return null;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private void resetBackground() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            // Volver a la ola original también quita el color manual
            // (v8): se vuelve al aspecto de fábrica del launcher.
            manualAccent = -1;
            p.edit().putBoolean(KEY_BG, false).putInt(KEY_ACCENT, DEFAULT_ACCENT)
                    .putInt(KEY_ACCENT_MANUAL, -1)
                    .putBoolean(KEY_BRIGHT, false).putBoolean(KEY_BRIGHT_BOTTOM, false).apply();
            accent = DEFAULT_ACCENT;
            bgBright = false;
            bgBrightBottom = false;
            bgImage.setImageResource(R.drawable.wave);
            // v6: reloj transparente también con el fondo original.
            leftPanel.setBackgroundColor(Color.TRANSPARENT);
            applyAccentToUi();
            Toast.makeText(this, "Fondo original", Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {}
    }

    private void loadSavedTheme() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            accent = p.getInt(KEY_ACCENT, DEFAULT_ACCENT);
            bgBright = p.getBoolean(KEY_BRIGHT, false);
            bgBrightBottom = p.getBoolean(KEY_BRIGHT_BOTTOM, false);
            // v6: reloj transparente — sin panel sólido; el halo de
            // applyClockContrast (llamado vía buildHomeGrid -> applyIconContrast)
            // sostiene el texto sobre el fondo.
            leftPanel.setBackgroundColor(Color.TRANSPARENT);
            accentLine.setBackgroundColor(effectiveAccent());
            if (p.getBoolean(KEY_BG, false)) {
                File f = new File(getFilesDir(), "bg.jpg");
                if (f.exists()) {
                    Bitmap bmp = decodeBackground(f);
                    if (bmp != null) bgImage.setImageBitmap(bmp);
                }
            }
        } catch (Exception ignored) {}
    }

    /**
     * Extrae el color dominante: agrupa píxeles por cubos de color, puntúa por
     * frecuencia × saturación, y normaliza a HSL (saturación 62–92 %, luz 58 %)
     * para que el acento siempre se lea sobre fondo oscuro.
     * Devuelve {colorAcento, 1 si la imagen es clara (global),
     * 1 si la zona inferior es clara}.
     *
     * v6: además de la luminosidad global se mide la de la zona inferior
     * (el 40 % de abajo del bitmap, donde están la rejilla de iconos y la
     * fila de acciones). La global puede engañar: una foto con cielo
     * oscuro arriba y arena/playa clara abajo es oscura en promedio pero
     * los iconos, que están abajo, se pierden igual. La sombra de los
     * iconos (v7) usa la luminosidad inferior; el halo del reloj usa la
     * global.
     */
    private int[] extractTheme(Bitmap bmp) {
        int w = bmp.getWidth(), h = bmp.getHeight();
        Map<Integer, int[]> buckets = new HashMap<Integer, int[]>();
        long lumSum = 0; long count = 0;
        long lumBottomSum = 0; long countBottom = 0;
        int bottomStartY = (int) (h * 0.6);
        for (int y = 0; y < h; y += 4) {
            for (int x = 0; x < w; x += 4) {
                int px = bmp.getPixel(x, y);
                int r = Color.red(px), g = Color.green(px), b = Color.blue(px);
                int lum = (int) (0.2126 * r + 0.7152 * g + 0.0722 * b);
                lumSum += lum;
                count++;
                if (y >= bottomStartY) { lumBottomSum += lum; countBottom++; }
                int key = ((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4);
                int[] v = buckets.get(key);
                if (v == null) { v = new int[]{0, r, g, b}; buckets.put(key, v); }
                v[0]++;
            }
        }
        double avgLum = count == 0 ? 0 : (lumSum / (double) count) / 255.0;
        double avgBottomLum = countBottom == 0 ? avgLum
                : (lumBottomSum / (double) countBottom) / 255.0;
        int bestKey = -1; double bestScore = -1; int[] best = null;
        for (Map.Entry<Integer, int[]> e : buckets.entrySet()) {
            int[] v = e.getValue();
            float[] hsl = new float[3];
            Color.colorToHSV(Color.rgb(v[1], v[2], v[3]), hsl);
            double sat = hsl[1];
            double score = v[0] * (0.4 + sat);
            if (score > bestScore) { bestScore = score; bestKey = e.getKey(); best = v; }
        }
        int accentColor = DEFAULT_ACCENT;
        if (best != null) {
            float[] hsl = new float[3];
            Color.colorToHSV(Color.rgb(best[1], best[2], best[3]), hsl);
            float s = Math.max(0.62f, Math.min(0.92f, hsl[1]));
            if (s < 0.25f) s = 0.62f; // imagen casi gris: acento azul por defecto
            accentColor = Color.HSVToColor(new float[]{hsl[0], s, 0.58f});
            // Si el color dominante es casi blanco/negro, usar el azul por defecto.
            if (hsl[1] < 0.12f) accentColor = DEFAULT_ACCENT;
        }
        return new int[]{accentColor, avgLum > 0.55 ? 1 : 0, avgBottomLum > 0.55 ? 1 : 0};
    }

    // ---- Clima (Open-Meteo), opcional: sin permiso o sin red no bloquea nada ----
    private void maybeFetchWeather() {
        if (weatherTried) return;
        weatherTried = true;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
                return;
            }
            fetchWeather();
        } catch (Exception ignored) {
            showWeatherDash();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            boolean ok = false;
            for (int r : grantResults) if (r == PackageManager.PERMISSION_GRANTED) ok = true;
            if (ok) fetchWeather(); else showWeatherDash();
        }
    }

    private void showWeatherDash() {
        runOnUiThread(new Runnable() {
            @Override public void run() { weatherText.setText("—"); }
        });
    }

    private void fetchWeather() {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Location loc = null;
                    LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                    if (lm != null) {
                        try { loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER); } catch (Exception ignored) {}
                        if (loc == null) {
                            try { loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER); } catch (Exception ignored) {}
                        }
                    }
                    if (loc == null) { showWeatherDash(); return; }
                    // v22: coordenadas redondeadas a 2 decimales (~1 km): basta
                    // para el clima y no se manda la posición exacta.
                    String urlStr = "https://api.open-meteo.com/v1/forecast?latitude="
                            + String.format(Locale.US, "%.2f", loc.getLatitude())
                            + "&longitude=" + String.format(Locale.US, "%.2f", loc.getLongitude())
                            + "&current=temperature_2m,weather_code&timezone=auto";
                    HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
                    c.setConnectTimeout(6000);
                    c.setReadTimeout(6000);
                    c.setRequestMethod("GET");
                    if (c.getResponseCode() != 200) { c.disconnect(); showWeatherDash(); return; }
                    InputStream in = c.getInputStream();
                    // v22: acumular bytes y decodificar al final (decodificar por
                    // fragmentos podía partir caracteres UTF-8 multibyte).
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096]; int n;
                    while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                    in.close();
                    c.disconnect();
                    JSONObject cur = new JSONObject(bos.toString("UTF-8")).getJSONObject("current");
                    final double temp = cur.getDouble("temperature_2m");
                    final int code = cur.getInt("weather_code");
                    final String cond = weatherCodeText(code);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            weatherText.setText(((int) Math.round(temp)) + "° · " + cond);
                        }
                    });
                } catch (Exception e) {
                    android.util.Log.w("LauncherWeather", "Fallo al obtener el clima", e);
                    showWeatherDash();
                }
            }
        }).start();
    }

    private String weatherCodeText(int code) {
        if (code == 0) return "Despejado";
        if (code <= 3) return "Parcialmente nublado";
        if (code == 45 || code == 48) return "Niebla";
        if (code >= 51 && code <= 57) return "Llovizna";
        if (code >= 61 && code <= 67) return "Lluvia";
        if (code >= 71 && code <= 77) return "Nieve";
        if (code >= 80 && code <= 82) return "Chubascos";
        if (code >= 85 && code <= 86) return "Nieve";
        if (code >= 95) return "Tormenta";
        return "Nublado";
    }
}
