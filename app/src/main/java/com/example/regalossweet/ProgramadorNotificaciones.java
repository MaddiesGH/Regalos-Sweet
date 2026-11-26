package com.example.regalossweet;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProgramadorNotificaciones {

    public static void programarAlarma(Context context, String cliente, String fecha, String hora) {
        try {
            String fechaHoraString = fecha + " " + hora;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            sdf.setLenient(false);
            Date fechaEntrega = sdf.parse(fechaHoraString);

            if (fechaEntrega != null) {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(fechaEntrega);
                calendar.add(Calendar.HOUR_OF_DAY, -2);

                if (calendar.before(Calendar.getInstance())) {
                    return;
                }

                Intent intent = new Intent(context, NotificacionReceiver.class);
                intent.putExtra(NotificacionReceiver.EXTRA_TIPO, NotificacionReceiver.TIPO_ENTREGA);
                intent.putExtra("cliente", cliente);
                intent.putExtra("hora", hora);

                int requestCode = (int) (System.currentTimeMillis() & 0x7FFFFFFF);
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                if (alarmManager != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                calendar.getTimeInMillis(),
                                pendingIntent
                        );
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                calendar.getTimeInMillis(),
                                pendingIntent
                        );
                    }
                }
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
    }

    public static void notificarListaComprasActualizada(
            Context context,
            String nombreInsumo,
            String stockActualFormateado,
            String stockMinimoFormateado,
            String unidad
    ) {
        if (context == null) return;

        Log.d("NOTIFICACION", "Enviando broadcast de lista de compras...");

        Intent intent = new Intent(context, NotificacionReceiver.class);
        intent.putExtra(NotificacionReceiver.EXTRA_TIPO, NotificacionReceiver.TIPO_LISTA_COMPRAS);
        intent.putExtra("insumo", nombreInsumo);

        // Corregidos los nombres de las llaves para que coincidan con el receptor
        intent.putExtra("stock_actual", stockActualFormateado);
        intent.putExtra("stock_minimo", stockMinimoFormateado);
        intent.putExtra("unidad", unidad);

        context.sendBroadcast(intent);
    }
}