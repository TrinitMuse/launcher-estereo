package com.muse.launcherestereo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;
import android.net.Uri;
import java.io.File;

/**
 * Actualización en la app (v11, corregido en v20, v22).
 *
 * Recibe el resultado de la instalación por PackageInstaller.
 *
 * Corrección v20/v22: cuando el sistema necesita que el usuario confirme
 * "Instalar", manda STATUS_PENDING_USER_ACTION con el diálogo dentro de
 * EXTRA_INTENT, y la app tiene que abrirlo. Antes ese estado caía en el
 * "else" y se mostraba "No se pudo instalar" sin abrir nunca el diálogo.
 */
public class UpdateInstallReceiver extends BroadcastReceiver {

    private static final String TAG = "LauncherUpdate";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE);

            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = getConfirmIntent(intent);
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(confirm);
                } else {
                    Log.w(TAG, "PENDING_USER_ACTION sin EXTRA_INTENT");
                    Toast.makeText(context,
                            "No se pudo abrir la confirmación de instalación",
                            Toast.LENGTH_LONG).show();
                }
                return;
            }

            if (status == PackageInstaller.STATUS_SUCCESS) {
                Toast.makeText(context, "Actualización instalada",
                        Toast.LENGTH_LONG).show();
            } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                Toast.makeText(context, "Actualización cancelada",
                        Toast.LENGTH_SHORT).show();
            } else {
                String detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                Log.w(TAG, "Instalación falló: status=" + status + " detalle=" + detail);
                Toast.makeText(context,
                        "No se pudo instalar la actualización (código " + status
                                + (detail != null && !detail.trim().isEmpty() ? ": " + detail : "")
                                + ")",
                        Toast.LENGTH_LONG).show();
                // v21 (se mantiene en v22): respaldo tras un fallo de la
                // sesión de PackageInstaller. Abre el APK ya descargado
                // con el instalador del sistema (ACTION_VIEW con el APK
                // servido por ApkProvider). NO es otra sesión de
                // PackageInstaller, así que no hay bucle. No se aplica
                // en ABORTED (cancelado) ni en PENDING_USER_ACTION.
                openSystemInstaller(context);
            }
        } catch (Exception e) {
            Log.w(TAG, "Error en UpdateInstallReceiver", e);
        }
    }

    @SuppressWarnings("deprecation")
    private static Intent getConfirmIntent(Intent intent) {
        if (Build.VERSION.SDK_INT >= 33) {
            return intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
        }
        return intent.getParcelableExtra(Intent.EXTRA_INTENT);
    }

    // v21: respaldo tras un fallo de la sesión de PackageInstaller.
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
