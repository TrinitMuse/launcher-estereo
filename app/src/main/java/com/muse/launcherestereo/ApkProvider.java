package com.muse.launcherestereo;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Actualización en la app (v11, corregido en v20) — ruta de respaldo.
 *
 * Sirve el APK descargado al instalador del sistema (ACTION_VIEW) cuando
 * la instalación por PackageInstaller no funciona en el firmware del
 * estéreo. No usa AndroidX/FileProvider (el proyecto se compila sin
 * Gradle ni librerías externas), así que es un ContentProvider mínimo.
 *
 * Solo sirve archivos de getCacheDir()/updates/ y rechaza cualquier ruta
 * que se salga de ahí.
 *
 * Cambios v20:
 *  - La comprobación de ruta compara contra "carpeta + separador", para
 *    que una carpeta vecina como "updates-x" no pase el filtro.
 *  - query() devuelve _display_name y _size (OpenableColumns); algunos
 *    instaladores los piden y fallaban con null.
 */
public class ApkProvider extends ContentProvider {

    public static final String AUTHORITY = "com.muse.launcherestereo.apkprovider";

    @Override
    public boolean onCreate() {
        return true;
    }

    /** Resuelve la URI a un archivo dentro de la carpeta de actualizaciones. */
    private File resolveFile(Uri uri) throws FileNotFoundException {
        try {
            File dir = new File(getContext().getCacheDir(), "updates");
            String name = uri.getLastPathSegment();
            if (name == null) throw new FileNotFoundException("Sin nombre de archivo");
            File file = new File(dir, name);
            String dirPath = dir.getCanonicalPath() + File.separator;
            if (!file.getCanonicalPath().startsWith(dirPath)) {
                throw new FileNotFoundException("Ruta no permitida");
            }
            if (!file.exists()) throw new FileNotFoundException("No existe: " + name);
            return file;
        } catch (FileNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveFile(uri);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        try {
            File file = resolveFile(uri);
            String[] cols = projection != null ? projection
                    : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                    row[i] = file.getName();
                } else if (OpenableColumns.SIZE.equals(cols[i])) {
                    row[i] = file.length();
                } else {
                    row[i] = null;
                }
            }
            MatrixCursor cursor = new MatrixCursor(cols, 1);
            cursor.addRow(row);
            return cursor;
        } catch (Exception e) {
            return null;
        }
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
