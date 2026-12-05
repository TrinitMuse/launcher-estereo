package com.muse.launcherestereo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.widget.Toast;

import java.io.File;

/**
 * Actualización en la app (v11).
 *
 * Recibe el resultado de la instalación por PackageInstaller
 * (sesión confirmada por el usuario en el diálogo del sistema) y
 * avisa con un mensaje. No hace nada más: la instalación en sí la
 * hace el sistema, no el launcher.
 *
 * v21: en la v20 la actualización falló en el estéreo ZS65 con
 * "No se pudo instalar la actualización" y sin ningún detalle:
 * la sesión de PackageInstaller fue rechazada por el firmware y
 * EXTRA_STATUS_MESSAGE venía null, así que el motivo real se
 * perdió. Ahora, si falla, el mensaje muestra el código de estado
 * y el detalle si lo hay, y se abre automáticamente el instalador
 * del sistema (ACTION_VIEW con el APK servido por ApkProvider,
 * el mismo camino con el que siempre se instalaron las v1-v19
 * a mano). El respaldo NO es otra sesión de PackageInstaller,
 * así que no se puede entrar en bucle: si el instalador del
 * sistema tampoco se abre, ahí termina el intento.
 * Si el usuario canceló (ABORTED), no se hace nada de esto.
 */
public class UpdateInstallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_SUCCESS) {
                Toast.makeText(context, "Actualización instalada",
                        Toast.LENGTH_LONG).show();
            } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                Toast.makeText(context, "Actualización cancelada",
                        Toast.LENGTH_SHORT).show();
            } else {
                String detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                String msg = "No se pudo instalar la actualización (código " + status
                        + (detail != null && !detail.trim().isEmpty()
                                ? ": " + detail : "") + ")";
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show();
                openSystemInstaller(context);
            }
        } catch (Exception ignored) {}
    }

    // v21: respaldo tras un fallo de la sesión de PackageInstaller.
    // Abre el APK ya descargado (getCacheDir()/updates/
    // launcher-update.apk) con el instalador del sistema, igual que
    // MainActivity.installApkViaIntent. ACTION_VIEW, no otra sesión.
    private void openSystemInstaller(Context context) {
        try {
            File apk = new File(new File(context.getCacheDir(), "updates"),
                    "launcher-update.apk");
            if (!apk.exists()) return;
            Toast.makeText(context, "Abriendo el instalador del sistema...",
                    Toast.LENGTH_LONG).show();
            Uri uri = Uri.parse("content://"
                    + ApkProvider.AUTHORITY + "/launcher-update.apk");
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(i);
        } catch (Exception ignored) {}
    }
}
