package com.example.regalossweet;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class DetallePedido extends AppCompatActivity {

    private TextView tvCliente, tvTelefono, tvDireccion, tvCategoria, tvFechaHora, tvTotales, tvPagoEstado;
    private TextView tvDato1, tvDato2, tvDato3, tvDato4, tvTituloSeccionEspecial;
    private ImageView ivReferencia;
    private LinearLayout layoutPersonalizado;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_pedido);

        // Vistas generales
        tvCliente = findViewById(R.id.tvDetalleCliente);
        tvTelefono = findViewById(R.id.tvDetalleTelefono);
        tvDireccion = findViewById(R.id.tvDetalleDireccion);
        tvCategoria = findViewById(R.id.tvDetalleCategoria);
        tvFechaHora = findViewById(R.id.tvDetalleFechaHora);
        tvTotales = findViewById(R.id.tvDetalleTotales);
        tvPagoEstado = findViewById(R.id.tvDetallePagoEstado);

        // Vistas de la sección especial
        layoutPersonalizado = findViewById(R.id.layoutPersonalizadoDetalle);
        tvTituloSeccionEspecial = findViewById(R.id.tvTituloSeccionEspecial);
        tvDato1 = findViewById(R.id.tvDetalleSaborPan);
        tvDato2 = findViewById(R.id.tvDetalleRelleno);
        tvDato3 = findViewById(R.id.tvDetalleTematica);
        tvDato4 = findViewById(R.id.tvDetalleMensaje);
        ivReferencia = findViewById(R.id.ivDetalleReferencia);

        dbHelper = new DatabaseHelper(this);

        try {
            long idPedidoLong = -1;
            if (getIntent() != null && getIntent().hasExtra("ID_PEDIDO")) {
                idPedidoLong = getIntent().getLongExtra("ID_PEDIDO", -1);
                if (idPedidoLong == -1) {
                    int idInt = getIntent().getIntExtra("ID_PEDIDO", -1);
                    idPedidoLong = idInt;
                }
            }

            if (idPedidoLong != -1) {
                int idPedido = (int) idPedidoLong;
                Pedido pedido = dbHelper.obtenerPedidoPorId(idPedido);

                if (pedido != null) {
                    if (tvCliente != null) tvCliente.setText("Cliente: " + pedido.getCliente());
                    if (tvTelefono != null) tvTelefono.setText("Teléfono: " + (pedido.getTelefono() != null ? pedido.getTelefono() : "No registrado"));
                    if (tvDireccion != null) tvDireccion.setText("Dirección: " + (pedido.getDireccion() != null ? pedido.getDireccion() : "Entrega en local"));
                    if (tvFechaHora != null) tvFechaHora.setText("Entrega: " + pedido.getFecha() + " a las " + pedido.getHora() + " hrs");
                    if (tvTotales != null) tvTotales.setText("Total: $" + pedido.getTotal() + " | Saldo: $" + pedido.getSaldo());
                    if (tvPagoEstado != null) tvPagoEstado.setText("Pago: " + pedido.getMetodoPago() + " | Estado: " + pedido.getEstado());

                    String categoria = pedido.getCategoria();
                    boolean esEspecial = false;

                    if (categoria != null) {
                        String catLower = categoria.toLowerCase();

                        if (catLower.contains("rápido") || catLower.contains("rapido") || catLower.contains("comida") || catLower.contains("postre")) {
                            esEspecial = false;
                            String nombreProd = dbHelper.obtenerNombreProductoRapido(idPedido);
                            if (tvCategoria != null) tvCategoria.setText("Producto: " + nombreProd);
                        } else {
                            esEspecial = true;
                            if (tvCategoria != null) tvCategoria.setText("Categoría: " + categoria);

                            switch (catLower) {
                                case "ramos":
                                case "ramo":
                                    cargarDetallesRamo(idPedido);
                                    break;
                                case "bocadillos":
                                case "bocadillo":
                                    cargarDetallesBocadillo(idPedido);
                                    break;
                                case "desayunos":
                                case "desayuno":
                                    cargarDetallesDesayuno(idPedido);
                                    break;
                                case "regalos":
                                case "regalo":
                                    cargarDetallesRegalo(idPedido);
                                    break;
                                default:
                                    if (tvTituloSeccionEspecial != null) tvTituloSeccionEspecial.setText("🎨 Especificaciones del Pastel");
                                    if (tvDato1 != null) tvDato1.setText("Sabor de Pan: " + (pedido.getSaborPan() != null ? pedido.getSaborPan() : "-"));
                                    if (tvDato2 != null) tvDato2.setText("Relleno: " + (pedido.getRelleno() != null ? pedido.getRelleno() : "-"));
                                    if (tvDato3 != null) tvDato3.setText("Temática: " + (pedido.getTematica() != null ? pedido.getTematica() : "-"));
                                    if (tvDato4 != null) tvDato4.setText("Mensaje: " + (pedido.getMensajeDedicatoria() != null ? pedido.getMensajeDedicatoria() : "-"));
                                    break;
                            }
                        }
                    }

                    // CARGAR LA IMAGEN DIRECTAMENTE DESDE LA TABLA CENTRAL "Pedidos" (vía el objeto Pedido)
                    cargarImagen(pedido.getImagenReferenciaUri());

                    if (layoutPersonalizado != null) {
                        layoutPersonalizado.setVisibility(esEspecial ? View.VISIBLE : View.GONE);
                    }

                } else {
                    Toast.makeText(this, "Aviso: No se encontró el pedido ID " + idPedido, Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(this, "Aviso: El ID del pedido llegó vacío (-1)", Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error interno: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void cargarDetallesRamo(int idPedido) {
        if (tvTituloSeccionEspecial != null) tvTituloSeccionEspecial.setText("💐 Especificaciones del Ramo");
        Cursor c = dbHelper.obtenerDatosRamo(idPedido);
        if (c.moveToFirst()) {
            if (tvDato1 != null) tvDato1.setText("Tipo de Flores: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_RAMO_TIPO_FLORES)));
            if (tvDato2 != null) tvDato2.setText("Piezas: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_RAMO_PIEZAS)));
            if (tvDato3 != null) tvDato3.setText("Colores: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_RAMO_COLORES)));
            if (tvDato4 != null) tvDato4.setText("Recibe: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_RAMO_RECIBE)));
        }
        c.close();
    }

    private void cargarDetallesBocadillo(int idPedido) {
        if (tvTituloSeccionEspecial != null) tvTituloSeccionEspecial.setText("🥪 Especificaciones de Bocadillos");
        Cursor c = dbHelper.obtenerDatosBocadillo(idPedido);
        if (c.moveToFirst()) {
            if (tvDato1 != null) tvDato1.setText("Tipo: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_BOC_TIPO)));
            if (tvDato2 != null) tvDato2.setText("Piezas: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_BOC_PIEZAS)));
            if (tvDato3 != null) tvDato3.setVisibility(View.GONE);
            if (tvDato4 != null) tvDato4.setText("Recibe: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_BOC_RECIBE)));
        }
        c.close();
    }

    private void cargarDetallesDesayuno(int idPedido) {
        if (tvTituloSeccionEspecial != null) tvTituloSeccionEspecial.setText("🥐 Especificaciones del Desayuno");
        Cursor c = dbHelper.obtenerDatosDesayuno(idPedido);
        if (c.moveToFirst()) {
            if (tvDato1 != null) tvDato1.setText("Incluye: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_DES_INCLUYE)));
            if (tvDato2 != null) tvDato2.setText("Colores: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_DES_COLORES)));
            if (tvDato3 != null) tvDato3.setText("Mensaje: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_DES_MENSAJE)));
            if (tvDato4 != null) tvDato4.setText("Recibe: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_DES_RECIBE)));
        }
        c.close();
    }

    private void cargarDetallesRegalo(int idPedido) {
        if (tvTituloSeccionEspecial != null) tvTituloSeccionEspecial.setText("🎁 Especificaciones del Regalo");
        Cursor c = dbHelper.obtenerDatosRegalo(idPedido);
        if (c.moveToFirst()) {
            if (tvDato1 != null) tvDato1.setText("Tamaño/Modelo: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_REG_TAMANO_MODELO)));
            if (tvDato2 != null) tvDato2.setText("Colores: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_REG_COLORES)));
            if (tvDato3 != null) tvDato3.setText("Mensaje: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_REG_MENSAJE)));
            if (tvDato4 != null) tvDato4.setText("Recibe: " + c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_REG_RECIBE)));
        }
        c.close();
    }

    private void cargarImagen(String imgUriStr) {
        if (ivReferencia != null) {
            if (imgUriStr != null && !imgUriStr.isEmpty() && !imgUriStr.equals("null")) {
                try {
                    ivReferencia.setVisibility(View.VISIBLE);
                    ivReferencia.setImageURI(Uri.parse(imgUriStr));
                } catch (Exception e) {
                    Log.e("PEDIDOS", "Error pintando la imagen: " + e.getMessage());
                    ivReferencia.setVisibility(View.GONE);
                }
            } else {
                ivReferencia.setVisibility(View.GONE);
            }
        }
    }
}