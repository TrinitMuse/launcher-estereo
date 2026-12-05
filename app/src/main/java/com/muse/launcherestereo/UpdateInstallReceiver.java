package com.muse.launcherestereo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/**
 * Actualización en la app (v11).
 *
 * Recibe el resultado de la instalación por PackageInstaller
 * (sesión confirmada por el usuario en el diálogo del sistema) y
 * avisa con un mensaje. No hace nada más: la instalación en sí la
 * hace el sistema, no el launcher.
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
                Toast.makeText(context,
                        "No se pudo instalar la actualización"
                                + (detail != null ? ": " + detail : ""),
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception ignored) {}
    }
}
