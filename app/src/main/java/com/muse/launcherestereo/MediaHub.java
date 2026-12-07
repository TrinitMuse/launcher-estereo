package com.muse.launcherestereo;

import android.media.session.MediaController;
import android.media.session.PlaybackState;

/**
 * Hub estático que comparte el estado de reproducción entre
 * MediaListener (el NotificationListenerService, que vive en el
 * sistema) y MainActivity (que dibuja el reproductor).
 *
 * No se guarda ningún audio ni imagen: solo título, artista, app
 * y si está sonando, más el MediaController para mandar
 * play/pausa/siguiente/anterior a la app que está sonando.
 * Todo se lee con try/catch: si una app no publica sesión, aquí
 * simplemente no hay nada que mostrar.
 */
public final class MediaHub {

    public static final class Track {
        public final String title;
        public final String artist;
        public final String appLabel;
        public final String pkg;
        public final boolean playing;
        public final long updatedAt;

        public Track(String title, String artist, String appLabel, String pkg, boolean playing) {
            this.title = title;
            this.artist = artist;
            this.appLabel = appLabel;
            this.pkg = pkg;
            this.playing = playing;
            this.updatedAt = System.currentTimeMillis();
        }
    }

    private static Track current = null;
    private static MediaController controller = null;

    private MediaHub() {}

    public static synchronized void update(Track t, MediaController c) {
        current = t;
        controller = c;
    }

    public static synchronized void clear() {
        current = null;
        controller = null;
    }

    public static synchronized Track get() {
        return current;
    }

    public static synchronized MediaController getController() {
        return controller;
    }

    /** Manda play/pausa/siguiente/anterior a la app que está sonando. */
    public static void transport(String action) {
        try {
            MediaController c;
            synchronized (MediaHub.class) { c = controller; }
            if (c == null || c.getTransportControls() == null) return;
            if ("play".equals(action)) c.getTransportControls().play();
            else if ("pause".equals(action)) c.getTransportControls().pause();
            else if ("next".equals(action)) c.getTransportControls().skipToNext();
            else if ("prev".equals(action)) c.getTransportControls().skipToPrevious();
        } catch (Exception ignored) {
            // La app cerró su sesión entre medias: no pasa nada, el
            // reproductor se esconde solo en el siguiente refresco.
        }
    }

    /**
     * Modo aleatorio actual de la sesión que está sonando (v25).
     * SHUFFLE_ALL / SHUFFLE_GROUP = activado, SHUFFLE_NONE =
     * desactivado. Si no hay sesión o la app no lo publica,
     * devuelve NONE (sin resaltar el botón).
     *
     * Nota: se usa reflexión porque el android.jar de compilación
     * de esta VM no trae los símbolos de aleatorio (API 26+); en el
     * estéreo (Android 14, API 34) sí existen. Los valores son los
     * de PlaybackState: NONE=0, ALL=1, GROUP=2.
     */
    public static final int SHUFFLE_NONE = 0;
    public static final int SHUFFLE_ALL = 1;
    public static final int SHUFFLE_GROUP = 2;
    // PlaybackState.ACTION_SET_SHUFFLE_MODE = 1L << 19.
    private static final long ACTION_SET_SHUFFLE_MODE = 1L << 19;

    public static int getShuffleMode() {
        try {
            MediaController c;
            synchronized (MediaHub.class) { c = controller; }
            if (c == null) return SHUFFLE_NONE;
            Object r = MediaController.class.getMethod("getShuffleMode").invoke(c);
            return r instanceof Integer ? (Integer) r : SHUFFLE_NONE;
        } catch (Exception ignored) {
            return SHUFFLE_NONE;
        }
    }

    /** ¿La app que suena anuncia que acepta cambiar el modo aleatorio? */
    public static boolean isShuffleSupported() {
        try {
            MediaController c;
            synchronized (MediaHub.class) { c = controller; }
            if (c == null) return false;
            PlaybackState st = c.getPlaybackState();
            return st != null && (st.getActions() & ACTION_SET_SHUFFLE_MODE) != 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Activa/desactiva el aleatorio en la app que está sonando (v25).
     * Se intenta siempre (algunas apps no anuncian la acción pero sí
     * la obedecen); si la app lo ignora, no pasa nada: el botón se
     * queda sin resaltar porque getShuffleMode() sigue en NONE.
     */
    public static void toggleShuffle() {
        try {
            MediaController c;
            synchronized (MediaHub.class) { c = controller; }
            if (c == null || c.getTransportControls() == null) return;
            int cur = getShuffleMode();
            int next = (cur == SHUFFLE_ALL || cur == SHUFFLE_GROUP)
                    ? SHUFFLE_NONE : SHUFFLE_ALL;
            c.getTransportControls().getClass()
                    .getMethod("setShuffleMode", int.class)
                    .invoke(c.getTransportControls(), next);
        } catch (Exception ignored) {
            // La app no soporta aleatorio o cerró su sesión: el
            // reproductor se actualiza solo en el siguiente refresco.
        }
    }
}
