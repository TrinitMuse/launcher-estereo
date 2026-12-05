package com.muse.launcherestereo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.widget.Toast;

/**
 * Desinstalar apps (v18).
 *
 * Recibe el resultado de PackageInstaller.uninstall(): el sistema
 * mismo muestra el diálogo de confirmación y avisa aquí si la
 * desinstalación tuvo éxito o falló. Si falla, se intenta el camino
 * viejo (ACTION_DELETE) y, si tampoco se puede, se abren los
 * ajustes de la app, donde el botón Desinstalar sí está siempre.
 *
 * Por qué existe este receptor: en v15-v17 el launcher pedía
 * desinstalar solo con startActivity(ACTION_DELETE). En algunos
 * equipos ese intent se pierde en silencio: resolveActivity()
 * devuelve algo (así que el respaldo de v17 nunca se disparaba),
 * startActivity() no lanza ninguna excepción, y aun así el instalador
 * del sistema nunca aparece. Sin un resultado real, el launcher no
 * tenía forma de saber que falló. PackageInstaller.uninstall() sí
 * devuelve un estado, así que el fallo ya no es invisible.
 */
public class UninstallStatusReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME);
            if (pkg == null) pkg = intent.getStringExtra("pkg");
            if (pkg == null) return;
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_SUCCESS) {
                Toast.makeText(context, R.string.uninstall_done, Toast.LENGTH_LONG).show();
            } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                Toast.makeText(context, R.string.uninstall_cancelled, Toast.LENGTH_SHORT).show();
            } else {
                // El instalador del sistema rechazó el borrado: probar
                // el camino viejo (ACTION_DELETE) y, si tampoco se
                // puede, los ajustes de la app.
                uninstallViaDelete(context, pkg);
            }
        } catch (Exception ignored) {}
    }

    /** Camino viejo: pedirle al instalador del sistema que borre la app. */
    public static void uninstallViaDelete(Context context, String pkg) {
        try {
            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (i.resolveActivity(context.getPackageManager()) == null) {
                Toast.makeText(context, R.string.uninstall_open_settings, Toast.LENGTH_LONG).show();
                openAppDetails(context, pkg);
                return;
            }
            context.startActivity(i);
        } catch (Exception ex) {
            Toast.makeText(context, R.string.uninstall_open_settings, Toast.LENGTH_LONG).show();
            openAppDetails(context, pkg);
        }
    }

    /** Ajustes del sistema de una app: ahí Android siempre pone
     * Desinstalar (apps de usuario), Desinstalar actualizaciones o
     * Deshabilitar (apps del sistema). */
    public static void openAppDetails(Context context, String pkg) {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception ex) {
            Toast.makeText(context, R.string.uninstall_failed, Toast.LENGTH_LONG).show();
        }
    }
}
