package com.muse.launcherestereo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

/**
 * Desinstalar apps (v18, corregido en v23).
 *
 * Recibe el resultado de PackageInstaller.uninstall(). Si falla, se
 * intenta el camino viejo (ACTION_DELETE) y, si tampoco se puede, se
 * abren los ajustes de la app, donde el botón Desinstalar sí está siempre.
 *
 * Por qué existe este receptor: en v15-v17 el launcher pedía
 * desinstalar solo con startActivity(ACTION_DELETE). En algunos
 * equipos ese intent se pierde en silencio: resolveActivity()
 * devuelve algo, startActivity() no lanza ninguna excepción, y aun
 * así el instalador del sistema nunca aparece. PackageInstaller.uninstall()
 * sí devuelve un estado, así que el fallo ya no es invisible.
 *
 * Corrección v23: cuando el sistema necesita que el usuario confirme,
 * manda STATUS_PENDING_USER_ACTION con el diálogo dentro de
 * EXTRA_INTENT, y la app tiene que abrirlo. Antes ese estado caía en
 * el "else" y se lanzaba ACTION_DELETE sin abrir el diálogo oficial.
 */
public class UninstallStatusReceiver extends BroadcastReceiver {

    private static final String TAG = "LauncherUninstall";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME);
            if (pkg == null) pkg = intent.getStringExtra("pkg");
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE);

            // El diálogo de confirmar no necesita el nombre del paquete, así
            // que se maneja antes de comprobar que "pkg" no sea null.
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = getConfirmIntent(intent);
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(confirm);
                } else {
                    Log.w(TAG, "PENDING_USER_ACTION sin EXTRA_INTENT, pkg=" + pkg);
                    if (pkg != null) uninstallViaDelete(context, pkg);
                }
                return;
            }

            if (pkg == null) return;

            if (status == PackageInstaller.STATUS_SUCCESS) {
                Toast.makeText(context, R.string.uninstall_done, Toast.LENGTH_LONG).show();
            } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                Toast.makeText(context, R.string.uninstall_cancelled, Toast.LENGTH_SHORT).show();
            } else {
                // El instalador del sistema rechazó el borrado: probar
                // el camino viejo (ACTION_DELETE) y, si tampoco se
                // puede, los ajustes de la app.
                String detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                Log.w(TAG, "Desinstalar falló: pkg=" + pkg + " status=" + status
                        + " detalle=" + detail);
                uninstallViaDelete(context, pkg);
            }
        } catch (Exception e) {
            Log.w(TAG, "Error en UninstallStatusReceiver", e);
        }
    }

    @SuppressWarnings("deprecation")
    private static Intent getConfirmIntent(Intent intent) {
        if (Build.VERSION.SDK_INT >= 33) {
            return intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
        }
        return intent.getParcelableExtra(Intent.EXTRA_INTENT);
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
            Log.w(TAG, "ACTION_DELETE falló, abriendo ajustes de la app", ex);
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
            Log.w(TAG, "No se pudieron abrir los ajustes de la app", ex);
            Toast.makeText(context, R.string.uninstall_failed, Toast.LENGTH_LONG).show();
        }
    }
}
