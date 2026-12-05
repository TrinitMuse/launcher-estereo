package com.muse.launcherestereo;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Actualización en la app (v11) — ruta de respaldo.
 *
 * Sirve el APK descargado de Google Drive al instalador del sistema
 * (ACTION_VIEW) cuando la instalación por PackageInstaller no funciona
 * en el firmware del estéreo. No usa AndroidX/FileProvider (el proyecto
 * se compila sin Gradle ni librerías externas, solo con android.jar),
 * así que es un ContentProvider mínimo propio.
 *
 * Solo sirve archivos de la carpeta de actualizaciones del propio
 * launcher (getCacheDir()/updates/) y rechaza cualquier ruta que se
 * salga de ahí (".." y similares).
 */
public class ApkProvider extends ContentProvider {

    public static final String AUTHORITY = "com.muse.launcherestereo.apkprovider";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        try {
            File dir = new File(getContext().getCacheDir(), "updates");
            String name = uri.getLastPathSegment();
            if (name == null) throw new FileNotFoundException("Sin nombre de archivo");
            File file = new File(dir, name);
            // No dejar salir de la carpeta de actualizaciones.
            if (!file.getCanonicalPath().startsWith(dir.getCanonicalPath())) {
                throw new FileNotFoundException("Ruta no permitida");
            }
            if (!file.exists()) throw new FileNotFoundException("No existe: " + name);
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (FileNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
