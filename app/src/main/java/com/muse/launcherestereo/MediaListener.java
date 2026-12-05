package com.muse.launcherestereo;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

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
 * El servicio no lee ni guarda notificaciones: solo sesiones de medios.
 *
 * Limitación conocida: la Radio FM del estéreo casi nunca publica
 * una MediaSession (usa su propio camino de audio), así que con la
 * radio el reproductor no muestra emisora ni canción. No se inventa
 * ningún dato: si no hay sesión, no hay reproductor.
 */
public class MediaListener extends NotificationListenerService {

    private MediaSessionManager sessionManager;
    private MediaController activeController;
    private MediaController.Callback controllerCallback;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            sessionManager = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            registerSessions();
        } catch (Exception ignored) {}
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
        try {
            MediaHub.clear();
            // Pedir al sistema que nos vuelva a conectar.
            requestRebind(new ComponentName(this, MediaListener.class));
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        try {
            if (sessionManager != null) sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        } catch (Exception ignored) {}
        try {
            if (activeController != null && controllerCallback != null) {
                activeController.unregisterCallback(controllerCallback);
            }
        } catch (Exception ignored) {}
        MediaHub.clear();
        super.onDestroy();
    }

    private void registerSessions() {
        try {
            if (sessionManager == null) return;
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener,
                    new ComponentName(this, MediaListener.class));
        } catch (Exception ignored) {
            // Sin acceso a notificaciones: el sistema rechaza el registro.
        }
    }

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> controllers) {
                    refresh();
                }
            };

    private void refresh() {
        try {
            if (sessionManager == null) { MediaHub.clear(); return; }
            List<MediaController> controllers = sessionManager.getActiveSessions(
                    new ComponentName(this, MediaListener.class));
            if (controllers == null || controllers.isEmpty()) { MediaHub.clear(); return; }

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

            attachCallback(best);
            publish(best);
        } catch (Exception ignored) {
            MediaHub.clear();
        }
    }

    private void attachCallback(MediaController c) {
        try {
            if (activeController == c) return;
            if (activeController != null && controllerCallback != null) {
                try { activeController.unregisterCallback(controllerCallback); } catch (Exception ignored) {}
            }
            activeController = c;
            if (controllerCallback == null) {
                controllerCallback = new MediaController.Callback() {
                    @Override public void onMetadataChanged(MediaMetadata metadata) { refresh(); }
                    @Override public void onPlaybackStateChanged(PlaybackState state) { refresh(); }
                    @Override public void onSessionDestroyed() { refresh(); }
                };
            }
            c.registerCallback(controllerCallback);
        } catch (Exception ignored) {}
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
        } catch (Exception ignored) {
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
