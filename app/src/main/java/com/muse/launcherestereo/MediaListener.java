package com.muse.launcherestereo;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Escucha las sesiones de medios activas del sistema.
 *
 * Es la forma oficial de saber qué está sonando en OTRA app
 * (Spotify, YouTube Music, Chrome, etc.): Android no deja que una
 * app lea directamente lo que suena en otra, pero un
 * NotificationListenerService sí puede pedirle al
 * MediaSessionManager la lista de sesiones activas, con su
 * metadato (título/artista) y su estado (sonando/pausa), y mandar
 * play/pausa/siguiente/anterior.
 *
 * Por eso el usuario tiene que activar el acceso a notificaciones
 * para "Launcher Estéreo" en Ajustes del sistema: sin ese permiso
 * este servicio nunca arranca y el reproductor no aparece.
 * El servicio no lee ni guarda notificaciones (no sobreescribe
 * onNotificationPosted): solo sesiones de medios.
 *
 * Limitación conocida: la Radio FM del estéreo casi nunca publica
 * una MediaSession (usa su propio camino de audio), así que con la
 * radio el reproductor no muestra emisora ni canción. No se inventa
 * ningún dato: si no hay sesión, no hay reproductor.
 *
 * Cambios v23:
 *  - Se vigilan TODAS las sesiones activas, no solo la elegida. Antes,
 *    si una app estaba en pausa y otra existente empezaba a sonar, el
 *    reproductor no se enteraba hasta que cambiara la lista de sesiones.
 *  - Las sesiones se comparan por token, no por referencia (cada
 *    getActiveSessions() devuelve objetos nuevos), así que ya no se
 *    desregistran y registran los callbacks en cada refresco.
 *  - Al desconectarse se quitan los listeners y callbacks.
 *  - Los errores se registran en logcat (etiqueta LauncherMedia).
 */
public class MediaListener extends NotificationListenerService {

    private static final String TAG = "LauncherMedia";

    private MediaSessionManager sessionManager;
    private boolean sessionsRegistered = false;
    // Sesiones en las que hay un callback registrado.
    private final List<MediaController> watched = new ArrayList<MediaController>();

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) { refresh(); }
        @Override public void onPlaybackStateChanged(PlaybackState state) { refresh(); }
        @Override public void onSessionDestroyed() { refresh(); }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> controllers) {
                    refresh();
                }
            };

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            sessionManager = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
        } catch (Exception e) {
            Log.w(TAG, "No se pudo obtener MediaSessionManager", e);
        }
        // El registro se hace en onListenerConnected: antes de eso el
        // servicio aún no está conectado y el sistema lo rechazaría.
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        registerSessions();
        refresh();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        cleanup();
        try {
            // Pedir al sistema que nos vuelva a conectar.
            requestRebind(new ComponentName(this, MediaListener.class));
        } catch (Exception e) {
            Log.w(TAG, "requestRebind falló", e);
        }
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }

    /** Quita el listener de sesiones y todos los callbacks, y vacía el reproductor. */
    private void cleanup() {
        try {
            if (sessionManager != null && sessionsRegistered) {
                sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
            }
        } catch (Exception e) {
            Log.w(TAG, "No se pudo quitar el listener de sesiones", e);
        }
        sessionsRegistered = false;
        unwatchAll();
        MediaHub.clear();
    }

    private void registerSessions() {
        if (sessionManager == null || sessionsRegistered) return;
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener,
                    new ComponentName(this, MediaListener.class));
            sessionsRegistered = true;
        } catch (SecurityException e) {
            // Sin acceso a notificaciones: el sistema rechaza el registro.
            Log.w(TAG, "Sin acceso a notificaciones: no se pueden leer las sesiones", e);
        } catch (Exception e) {
            Log.w(TAG, "No se pudo registrar el listener de sesiones", e);
        }
    }

    private void unwatchAll() {
        for (MediaController c : watched) {
            try { c.unregisterCallback(controllerCallback); } catch (Exception ignored) {}
        }
        watched.clear();
    }

    /** ¿Son las mismas sesiones, en el mismo orden? Se comparan por token. */
    private static boolean sameSessions(List<MediaController> a, List<MediaController> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            Object ta = a.get(i).getSessionToken();
            Object tb = b.get(i).getSessionToken();
            if (ta == null || !ta.equals(tb)) return false;
        }
        return true;
    }

    /** Registra el callback en todas las sesiones, solo si el conjunto cambió. */
    private void watchAll(List<MediaController> controllers) {
        List<MediaController> clean = new ArrayList<MediaController>();
        for (MediaController c : controllers) {
            if (c != null) clean.add(c);
        }
        if (sameSessions(watched, clean)) return;
        unwatchAll();
        for (MediaController c : clean) {
            try {
                c.registerCallback(controllerCallback);
                watched.add(c);
            } catch (Exception e) {
                Log.w(TAG, "No se pudo registrar el callback de una sesión", e);
            }
        }
    }

    private void refresh() {
        try {
            if (sessionManager == null) { MediaHub.clear(); return; }
            List<MediaController> controllers = sessionManager.getActiveSessions(
                    new ComponentName(this, MediaListener.class));
            if (controllers == null || controllers.isEmpty()) {
                unwatchAll();
                MediaHub.clear();
                return;
            }

            watchAll(controllers);

            // Elegir la mejor sesión: primero una que esté sonando;
            // si ninguna suena, la primera con título (la más reciente).
            MediaController best = null;
            MediaController firstWithTitle = null;
            for (MediaController c : controllers) {
                if (c == null) continue;
                String title = metadataTitle(c);
                if (title == null || title.isEmpty()) continue;
                if (firstWithTitle == null) firstWithTitle = c;
                PlaybackState st = null;
                try { st = c.getPlaybackState(); } catch (Exception ignored) {}
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    best = c;
                    break;
                }
            }
            if (best == null) best = firstWithTitle;
            if (best == null) { MediaHub.clear(); return; }

            publish(best);
        } catch (SecurityException e) {
            // El acceso a notificaciones se quitó mientras el servicio vivía.
            Log.w(TAG, "Sin permiso al leer las sesiones", e);
            MediaHub.clear();
        } catch (Exception e) {
            Log.w(TAG, "Error al refrescar las sesiones", e);
            MediaHub.clear();
        }
    }

    private void publish(MediaController c) {
        try {
            String title = metadataTitle(c);
            String artist = "";
            try {
                MediaMetadata m = c.getMetadata();
                if (m != null) {
                    CharSequence a = m.getText(MediaMetadata.METADATA_KEY_ARTIST);
                    if (a == null || a.length() == 0) a = m.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
                    if (a == null || a.length() == 0) a = m.getText(MediaMetadata.METADATA_KEY_ALBUM);
                    if (a != null) artist = a.toString();
                }
            } catch (Exception ignored) {}
            boolean playing = false;
            try {
                PlaybackState st = c.getPlaybackState();
                playing = st != null && st.getState() == PlaybackState.STATE_PLAYING;
            } catch (Exception ignored) {}
            String pkg = "";
            try { pkg = c.getPackageName(); } catch (Exception ignored) {}
            String appLabel = pkg;
            try {
                PackageManager pm = getPackageManager();
                appLabel = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
            } catch (Exception ignored) {}
            if (title == null) title = "";
            MediaHub.update(new MediaHub.Track(title, artist, appLabel, pkg, playing), c);
        } catch (Exception e) {
            Log.w(TAG, "Error al publicar la pista", e);
            MediaHub.clear();
        }
    }

    private String metadataTitle(MediaController c) {
        try {
            MediaMetadata m = c.getMetadata();
            if (m == null) return null;
            CharSequence t = m.getText(MediaMetadata.METADATA_KEY_TITLE);
            return t == null ? null : t.toString();
        } catch (Exception ignored) {
            return null;
        }
    }
}
