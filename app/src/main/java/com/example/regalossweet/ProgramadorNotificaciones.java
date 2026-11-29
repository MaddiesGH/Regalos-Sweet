package com.example.regalossweet;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProgramadorNotificaciones {

    private static final String TAG = "NotifSweet";

    public static void programarAlarma(Context context, String cliente, String fecha, String hora) {
        Context appContext = context.getApplicationContext();
        try {
            Log.e(TAG, "Recibido -> cliente=" + cliente + ", fecha=" + fecha + ", hora=" + hora);

            String fechaHoraString = fecha.trim() + " " + hora.trim();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date fechaEntrega = sdf.parse(fechaHoraString);

            if (fechaEntrega == null) {
                Log.e(TAG, "No se pudo convertir la fecha/hora: " + fechaHoraString);
                return;
            }

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fechaEntrega);
            calendar.add(Calendar.HOUR_OF_DAY, -2);

            Calendar ahora = Calendar.getInstance();
            String horaAlarmaTexto = sdf.format(calendar.getTime());
            Log.e(TAG, "Hora actual: " + sdf.format(ahora.getTime())
                    + " | Alarma calculada (-2h): " + horaAlarmaTexto);

            if (calendar.before(ahora)) {
                Log.e(TAG, "Alarma descartada: la hora calculada (-2h) ya pasó.");
                Toast.makeText(appContext,
                        "Pedido guardado (falta menos de 2h, sin alerta previa)",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Intent intent = new Intent(appContext, NotificacionReceiver.class);
            intent.putExtra(NotificacionReceiver.EXTRA_TIPO, NotificacionReceiver.TIPO_ENTREGA);
            intent.putExtra("cliente", cliente);
            intent.putExtra("hora", hora);

            int requestCode = (int) (System.currentTimeMillis() & 0x7FFFFFFF);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) {
                Log.e(TAG, "AlarmManager es null");
                return;
            }

            long triggerAtMillis = calendar.getTimeInMillis();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                Log.e(TAG, "Sin permiso de alarmas exactas; usando setAndAllowWhileIdle");
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                );
            } else {
                // setAlarmClock atraviesa Doze y las restricciones de MIUI/HyperOS
                Intent openIntent = new Intent(appContext, Agenda_Entregas.class);
                PendingIntent showIntent = PendingIntent.getActivity(
                        appContext,
                        requestCode + 1,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                AlarmManager.AlarmClockInfo info = new AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent);
                alarmManager.setAlarmClock(info, pendingIntent);
            }

            Log.e(TAG, "Alarma programada correctamente para: " + horaAlarmaTexto);
            Toast.makeText(appContext,
                    "Alerta programada para: " + horaAlarmaTexto,
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e(TAG, "Error al programar alarma", e);
        }
    }

    public static void notificarListaComprasActualizada(
            Context context,
            String nombreInsumo,
            String stockActual,
            String stockMinimo,
            String unidad
    ) {
        Context appContext = context.getApplicationContext();
        Intent intent = new Intent(appContext, NotificacionReceiver.class);
        intent.putExtra(NotificacionReceiver.EXTRA_TIPO, NotificacionReceiver.TIPO_LISTA_COMPRAS);
        intent.putExtra("insumo", nombreInsumo);
        intent.putExtra("stock_actual", stockActual);
        intent.putExtra("stock_minimo", stockMinimo);
        intent.putExtra("unidad", unidad);
        appContext.sendBroadcast(intent);
        Log.e(TAG, "Broadcast de stock bajo enviado para: " + nombreInsumo);
    }
}