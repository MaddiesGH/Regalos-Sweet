package com.example.regalossweet;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class NotificacionReceiver extends BroadcastReceiver {

    public static final String EXTRA_TIPO = "tipo";
    public static final String TIPO_ENTREGA = "entrega";
    public static final String TIPO_LISTA_COMPRAS = "lista_compras";

    private static final String CHANNEL_ID_ENTREGAS = "entregas_sweet";
    private static final String CHANNEL_ID_COMPRAS = "lista_compras_sweet";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        Log.d("NOTIFICACION", "¡Broadcast recibido en el receptor!");

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) return;

        String tipo = intent.getStringExtra(EXTRA_TIPO);
        if (TIPO_LISTA_COMPRAS.equals(tipo)) {
            mostrarNotificacionListaCompras(context, notificationManager, intent);
        } else {
            mostrarNotificacionEntrega(context, notificationManager, intent);
        }
    }

    private void mostrarNotificacionEntrega(Context context, NotificationManager notificationManager, Intent intent) {
        String cliente = intent.getStringExtra("cliente");
        String horaEntrega = intent.getStringExtra("hora");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_ENTREGAS,
                    "Alertas de Entrega",
                    NotificationManager.IMPORTANCE_HIGH
            );
            notificationManager.createNotificationChannel(channel);
        }

        Intent openIntent = new Intent(context, Agenda_Entregas.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                (int) (System.currentTimeMillis() & 0x7FFFFFFF),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Uri sonidoUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_ENTREGAS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("¡Entrega próxima en 2 Horas!")
                .setContentText("Pedido de: " + (cliente != null ? cliente : "Cliente") + " programado para las " + (horaEntrega != null ? horaEntrega : ""))
                .setPriority(NotificationCompat.PRIORITY_HIGH) // Corregido NOTIFICATIONCompat
                .setSound(sonidoUri)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        notificationManager.notify((int) (System.currentTimeMillis() & 0x7FFFFFFF), builder.build());
    }

    private void mostrarNotificacionListaCompras(Context context, NotificationManager notificationManager, Intent intent) {
        String insumo = intent.getStringExtra("insumo");
        String stockActual = intent.getStringExtra("stock_actual"); // Ahora coincide con el emisor
        String stockMinimo = intent.getStringExtra("stock_minimo"); // Ahora coincide con el emisor
        String unidad = intent.getStringExtra("unidad");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID_COMPRAS,
                    "Lista de Compras e Inventario",
                    NotificationManager.IMPORTANCE_HIGH
            );
            notificationManager.createNotificationChannel(channel);
        }

        Intent openIntent = new Intent(context, Inventario_Almacen.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                (int) ((System.currentTimeMillis() + 1) & 0x7FFFFFFF),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Uri sonidoUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        String nombreInsumo = (insumo != null && !insumo.isEmpty()) ? insumo : "Un insumo";

        // Corregida la sintaxis y concatenación
        String textoDetalle = nombreInsumo + " bajó a "
                + (stockActual != null ? stockActual : "0")
                + ((unidad != null && !unidad.isEmpty()) ? " " + unidad : "")
                + " (mínimo: " + (stockMinimo != null ? stockMinimo : "0") + "). Lista de compras actualizada.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_COMPRAS)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Lista de compras actualizada")
                .setContentText(textoDetalle)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(textoDetalle))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(sonidoUri)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        notificationManager.notify((int) ((System.currentTimeMillis() + 2) & 0x7FFFFFFF), builder.build());
    }
}