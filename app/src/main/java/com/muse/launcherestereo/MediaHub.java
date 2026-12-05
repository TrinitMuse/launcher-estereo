package com.muse.launcherestereo;

import android.media.session.MediaController;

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
}
