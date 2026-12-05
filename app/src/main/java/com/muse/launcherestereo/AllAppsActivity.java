package com.muse.launcherestereo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Outline;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.text.Collator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cajón de apps: lista todas las apps instaladas que se pueden abrir, con buscador.
 * Modo normal: tocar una app la abre.
 * Modo "pick" (extra pick_mode=true, desde el botón Agregar del inicio):
 * tocar una app la agrega al menú principal y cierra el cajón.
 */
public class AllAppsActivity extends Activity {

    private static final String PREFS = "launcher_prefs";
    private static final String KEY_HOME = "home_apps";

    private final List<AppEntry> all = new ArrayList<AppEntry>();
    private final List<AppEntry> shown = new ArrayList<AppEntry>();
    // v22: entradas ya cargadas (etiqueta + icono), por "paquete/actividad".
    // onResume() recarga la lista cada vez que se vuelve al cajón; sin esta
    // caché se volvían a cargar etiquetas e iconos de todas las apps.
    private final Map<String, AppEntry> entryCache = new HashMap<String, AppEntry>();
    private AppsAdapter adapter;
    private boolean pickMode = false;
    // v14: ¿qué tan claro quedó el fondo que se muestra en el cajón?
    // Depende del modo elegido en Ajustes ("drawer_mode", 0 = Normal,
    // 1 = Invertido): en modo Normal es la luminosidad original del
    // wallpaper (bg_bright); en modo Invertido es la contraria, porque
    // la inversión cambia claro por oscuro y viceversa. Decide el velo
    // oscuro adaptativo, el halo de las etiquetas y la sombra de iconos.
    private boolean drawerBright = false;

    static class AppEntry {
        String label; String pkg; Drawable icon; ResolveInfo ri;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_apps);
        pickMode = getIntent() != null && getIntent().getBooleanExtra("pick_mode", false);
        if (pickMode) {
            TextView title = findViewById(R.id.titleText);
            if (title != null) title.setText(R.string.add_app_title);
        }

        loadApps();
        setupDrawerBackground();
        adapter = new AppsAdapter();
        GridView grid = findViewById(R.id.appGridView);
        grid.setAdapter(adapter);
        // v19: NO usar grid.setOnItemClickListener. En v17 la pulsación
        // larga se puso en cada baldosa en getView() (así llega seguro
        // en equipos donde la pulsación larga del GridView no llega),
        // y eso rompió el toque: una baldosa con su propio
        // OnLongClickListener se vuelve long-clickable y consume el
        // toque, así que el GridView nunca ve el tap y onItemClick
        // jamás se dispara — tocar una app no abría nada, aunque el
        // código de lanzar estaba bien. Por eso el toque ahora va en
        // la propia baldosa en getView() (launchOrPick), igual que las
        // baldosas del inicio en MainActivity, que sí funcionan: su
        // propio OnClickListener + OnLongClickListener en la baldosa.
        // v17: pulsación larga sobre una app del cajón: ofrece
        // desinstalarla. También en modo agregar (pick): la pulsación
        // larga desinstala, el toque normal agrega al inicio.
        // La pulsación larga se pone en cada baldosa en getView():
        // en algunos equipos la pulsación larga del GridView no llega
        // y la app no se podía desinstalar desde el cajón aunque el
        // código estuviera bien.

        EditText search = findViewById(R.id.searchBox);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        findViewById(R.id.btnClose).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
    }

    // v19: abrir una app desde el cajón. Lo llamaba antes el
    // onItemClick del GridView; ahora lo llama el OnClickListener de
    // la propia baldosa en getView() (ver comentario en onCreate).
    // En modo agregar (pick) el toque agrega al inicio; en modo
    // normal abre la app.
    private void launchOrPick(AppEntry e) {
        if (e == null) return;
        if (pickMode) {
            addToHome(e);
            return;
        }
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(e.pkg);
            if (i != null) {
                // v20: REVERSIÓN de v15/v16 SOLO para el cajón.
                // En v15/v16 el cajón se cerraba (finish) y la app
                // se abría en tarea nueva con NEW_TASK |
                // RESET_TASK_IF_NEEDED, así que Atrás desde la app
                // volvía al inicio del launcher. Trinity lo reportó
                // en v19: abre una app desde Todas las apps, pulsa
                // Atrás y quiere volver al cajón (el menú), no al
                // inicio. Por eso aquí ya NO se pone ningún flag
                // ni se hace finish(): la app se abre en la MISMA
                // tarea, encima del cajón, que queda vivo debajo;
                // Atrás la saca de la pila y vuelve al cajón de
                // forma natural. El inicio NO cambia: sus iconos
                // siguen con NEW_TASK | RESET_TASK_IF_NEEDED, así
                // que Atrás desde una app abierta desde el inicio
                // sigue volviendo al inicio. El modo Agregar
                // (pick) tampoco cambia: addToHome() sigue
                // cerrando el cajón con finish().
                // v22: se mantiene este comportamiento v20; la
                // versión de Claude revertía a NEW_TASK+finish(),
                // y eso rompería el Atrás-al-cajón.
                startActivity(i);
            }
            else Toast.makeText(AllAppsActivity.this, "No se pudo abrir", Toast.LENGTH_SHORT).show();
        } catch (Exception ex) {
            Toast.makeText(AllAppsActivity.this, "No se pudo abrir", Toast.LENGTH_SHORT).show();
        }
    }

    // v15: al volver al cajón (por ejemplo, después de desinstalar
    // una app), recargar la lista: si no, la app borrada seguiría
    // apareciendo hasta cerrar y volver a abrir el cajón. Se conserva
    // el texto del buscador.
    @Override
    protected void onResume() {
        super.onResume();
        try {
            all.clear();
            shown.clear();
            loadApps();
            EditText search = findViewById(R.id.searchBox);
            filter(search != null ? search.getText().toString() : "");
        } catch (Exception ignored) {}
    }

    // v17: desinstalar desde el cajón. Igual que en el inicio: no se
    // borra nada en silencio, se abre el instalador del sistema
    // (ACTION_DELETE) y Android pide confirmar.
    // Una app de galería instalada por el usuario podía no dejar
    // desinstalarse porque en estos estéreos la galería suele ser una
    // app DEL SISTEMA o una app del sistema ACTUALIZADA: en el primer
    // caso Android no la deja borrar (solo deshabilitar) y en el
    // segundo solo deja quitar las actualizaciones. Antes el launcher
    // solo avisaba "No se puede desinstalar" y no dejaba hacer nada.
    // Ahora ofrece abrir los ajustes de esa app, donde Android sí
    // pone Desinstalar / Desinstalar actualizaciones / Deshabilitar.
    // El propio launcher no se puede desinstalar desde aquí. Al
    // volver, onResume() recarga la lista y la app ya no aparece.
    private void confirmUninstall(final AppEntry e) {
        try {
            if (e == null || e.pkg == null) return;
            if (e.pkg.equals(getPackageName())) {
                Toast.makeText(this, R.string.uninstall_self, Toast.LENGTH_LONG).show();
                return;
            }
            PackageManager pm = getPackageManager();
            boolean isSystem = false;
            boolean isUpdatedSystem = false;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(e.pkg, 0);
                isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                isUpdatedSystem = isSystem
                        && (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            } catch (Exception ignored) {}
            if (isSystem && !isUpdatedSystem) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.uninstall_system_title)
                        .setMessage(e.label + "\n" + getString(R.string.uninstall_system_message))
                        .setPositiveButton(R.string.open_app_settings, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                openAppDetails(e.pkg);
                            }
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
                return;
            }
            final String msg = isUpdatedSystem
                    ? e.label + "\n" + getString(R.string.uninstall_updates_message)
                    : e.label + "\n" + getString(R.string.uninstall_message);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.uninstall_title)
                    .setMessage(msg)
                    .setPositiveButton(R.string.uninstall, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            uninstallPackage(e.pkg);
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } catch (Exception ignored) {}
    }

    // Ajustes del sistema de una app: ahí Android siempre pone
    // Desinstalar (apps de usuario), Desinstalar actualizaciones o
    // Deshabilitar (apps del sistema). Es el camino que nunca se
    // bloquea, aunque el instalador directo no se abra en este equipo.
    private void openAppDetails(String pkg) {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception ex) {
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
                } catch (Exception ex) {
                    // Cae al ACTION_DELETE de abajo.
                }
            }
            UninstallStatusReceiver.uninstallViaDelete(this, pkg);
        } catch (Exception ex) {
            openAppDetails(pkg);
        }
    }

    /**
     * v14: fondo del cajón transparente con el MISMO wallpaper del
     * inicio (bg.jpg a resolución completa, o la ola si no hay fondo
     * propio) en un ImageView centerCrop, SIN invertir los colores.
     * Es el modo por defecto ("Normal"). En Ajustes se puede elegir
     * el modo "Invertido" (v10): ahí sí se aplica una INVERSION DE
     * COLOR REAL por píxel (ColorMatrix: cada canal pasa a 255 -
     * valor), porque algunos fondos se leen mejor invertidos.
     * Encima va un velo negro adaptativo según lo claro que quede el
     * fondo que se muestra: si quedó claro, el velo es fuerte (60%
     * negro) para que las etiquetas blancas no se pierdan; si quedó
     * oscuro, basta un velo suave (30%) que solo apaga los detalles
     * del fondo. Un velo CLARO sobre fondo oscuro no se usa:
     * blanquearía el fondo y las letras blancas se perderían.
     * Las etiquetas usan el mismo halo del reloj (v6/v7): radio 8 y
     * negro 90% si el fondo que se muestra es claro, radio 5 y negro
     * 80% si es oscuro. Los iconos reales no se retocan.
     */
    private void setupDrawerBackground() {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean bgBright = p.getBoolean("bg_bright", false);
            // v14: modo del cajón, elegido en Ajustes. 0 = Normal (mismo
            // wallpaper, sin invertir, por defecto); 1 = Invertido (v10).
            boolean inverted = p.getInt("drawer_mode", 0) == 1;
            drawerBright = inverted ? !bgBright : bgBright;
            android.widget.ImageView bg = findViewById(R.id.drawerBg);
            if (bg != null) {
                if (p.getBoolean("bg_exists", false)) {
                    File f = new File(getFilesDir(), "bg.jpg");
                    if (f.exists()) {
                        Bitmap bmp = decodeBackground(f);
                        if (bmp != null) bg.setImageBitmap(bmp);
                    }
                }
                if (inverted) {
                    float[] invert = {
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    };
                    bg.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(invert)));
                } else {
                    // Modo Normal: mismo fondo que el inicio, sin invertir.
                    bg.clearColorFilter();
                }
            }
            View dim = findViewById(R.id.drawerDim);
            if (dim != null) dim.setBackgroundColor(drawerBright ? 0x99000000 : 0x4D000000);
            float radius = drawerBright ? 8f : 5f;
            int shadow = drawerBright ? 0xE6000000 : 0xCC000000;
            TextView title = findViewById(R.id.titleText);
            if (title != null) title.setShadowLayer(radius, 0f, 2f, shadow);
            EditText search = findViewById(R.id.searchBox);
            if (search != null) search.setShadowLayer(radius, 0f, 2f, shadow);
        } catch (Exception ignored) {}
    }

    // Misma decodificación a resolución completa que MainActivity
    // (v5): sample mayor que deja el bitmap >= 2000x1200, sin estirar.
    private static Bitmap decodeBackground(File f) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= 2000
                    && bounds.outHeight / (sample * 2) >= 1200) sample *= 2;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            o.inScaled = false;
            try {
                return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            } catch (OutOfMemoryError oom) {
                // v22: OutOfMemoryError no es una Exception; antes cerraba la
                // app. Se reintenta con la mitad de resolución.
                o.inSampleSize = sample * 2;
                return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void applyDrawerLabelShadow(TextView label) {
        if (label == null) return;
        float radius = drawerBright ? 8f : 5f;
        int shadow = drawerBright ? 0xE6000000 : 0xCC000000;
        label.setTextColor(0xFFFFFFFF);
        label.setShadowLayer(radius, 0f, 2f, shadow);
    }

    private void applyDrawerIconShadow(ImageView icon) {
        if (icon == null) return;
        try {
            icon.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View view, Outline outline) {
                    outline.setRect(0, 0, view.getWidth(), view.getHeight());
                }
            });
            icon.setClipToOutline(false);
            float density = getResources().getDisplayMetrics().density;
            icon.setElevation(Math.round((drawerBright ? 6f : 3f) * density));
        } catch (Exception ignored) {}
    }

    private void addToHome(AppEntry e) {
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String saved = p.getString(KEY_HOME, "zlink,maps,chrome,fm,ytmusic");
            List<String> keys = new ArrayList<String>(Arrays.asList(saved.split(",")));
            // Si la app ya es uno de los botones especiales, no duplicarla.
            String[] specialPkgs = {"com.zjinnova.zlink", "com.google.android.apps.maps",
                    "com.android.chrome", "com.google.android.apps.youtube.music"};
            for (String sp : specialPkgs) {
                if (sp.equals(e.pkg)) {
                    Toast.makeText(this, R.string.already_on_home, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
            }
            String key = "pkg:" + e.pkg;
            if (keys.contains(key)) {
                Toast.makeText(this, R.string.already_on_home, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            keys.add(key);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < keys.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(keys.get(i).trim());
            }
            p.edit().putString(KEY_HOME, sb.toString()).apply();
            Toast.makeText(this, getString(R.string.added_to_home) + ": " + e.label, Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception ex) {
            Toast.makeText(this, "No se pudo agregar", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadApps() {
        try {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
            Map<String, AppEntry> fresh = new HashMap<String, AppEntry>();
            for (ResolveInfo ri : list) {
                String key = ri.activityInfo.packageName + "/" + ri.activityInfo.name;
                AppEntry e = entryCache.get(key);
                if (e == null) {
                    e = new AppEntry();
                    e.label = String.valueOf(ri.loadLabel(pm));
                    e.pkg = ri.activityInfo.packageName;
                }
                e.ri = ri; // el icono se carga perezosamente en getView, no aquí:
                           // cargar 100+ iconos al abrir el cajón congelaba la UI
                fresh.put(key, e);
                all.add(e);
            }
            // Solo se conservan las apps que siguen instaladas.
            entryCache.clear();
            entryCache.putAll(fresh);
            // v22: Collator en español, para que los acentos ordenen bien.
            final Collator collator = Collator.getInstance(new Locale("es", "MX"));
            collator.setStrength(Collator.PRIMARY);
            Collections.sort(all, new Comparator<AppEntry>() {
                @Override public int compare(AppEntry a, AppEntry b) {
                    return collator.compare(a.label, b.label);
                }
            });
            shown.addAll(all);
        } catch (Exception e) {
            android.util.Log.w("LauncherApps", "No se pudo cargar la lista de apps", e);
        }
    }

    private void filter(String q) {
        shown.clear();
        String needle = q == null ? "" : q.toLowerCase(Locale.ROOT).trim();
        if (needle.isEmpty()) { shown.addAll(all); }
        else {
            for (AppEntry e : all) {
                if (e.label.toLowerCase(Locale.ROOT).contains(needle)
                        || e.pkg.toLowerCase(Locale.ROOT).contains(needle)) shown.add(e);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private class AppsAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int p) { return shown.get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                // v10: baldosa en rejilla (igual que el menú principal),
                // no fila de texto: icono real de 56dp + etiqueta debajo.
                v = LayoutInflater.from(AllAppsActivity.this).inflate(R.layout.home_app_tile, parent, false);
                // v22: la sombra del icono se configura una sola vez por vista
                // (antes se creaba un ViewOutlineProvider nuevo en cada getView).
                applyDrawerIconShadow((ImageView) v.findViewById(R.id.tileIcon));
            }
            AppEntry e = shown.get(position);
            // v17: pulsación larga en la propia baldosa (además del
            // listener del GridView): así llega seguro a
            // confirmUninstall aunque el GridView no la entregue.
            // v19: la baldosa también lleva su propio toque
            // (launchOrPick). La pulsación larga de v17 rompió el
            // toque del cajón porque el onItemClick del GridView
            // dejó de dispararse (ver comentario en onCreate); con
            // el toque en la propia baldosa, tocar abre y mantener
            // desinstala, igual que en el inicio. La pulsación larga
            // devuelve true y consume el gesto, así que no dispara
            // el toque al soltar.
            final AppEntry entry = e;
            v.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    launchOrPick(entry);
                }
            });
            v.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View view) {
                    confirmUninstall(entry);
                    return true;
                }
            });
            ImageView icon = v.findViewById(R.id.tileIcon);
            TextView letter = v.findViewById(R.id.tileLetter);
            TextView label = v.findViewById(R.id.tileLabel);
            label.setText(e.label);
            // Halo del reloj (v7), con la luminosidad del fondo que se muestra.
            applyDrawerLabelShadow(label);
            if (e.icon == null && e.ri != null) {
                try { e.icon = e.ri.loadIcon(getPackageManager()); } catch (Exception ignored) {}
            }
            if (e.icon != null) {
                icon.setImageDrawable(e.icon);
                icon.setVisibility(View.VISIBLE);
                letter.setVisibility(View.GONE);
            } else {
                // Al reciclar la vista hay que restaurar el círculo: si no,
                // una baldosa sin icono heredaba el icono de otra app.
                icon.setVisibility(View.GONE);
                letter.setVisibility(View.VISIBLE);
                letter.setBackgroundResource(R.drawable.circle_accent);
                letter.setText(e.label.isEmpty() ? "?" : e.label.substring(0, 1).toUpperCase(Locale.ROOT));
            }
            return v;
        }
    }
}
