package com.example.regalossweet;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CalendarView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class Agenda_Entregas extends AppCompatActivity {

    private CalendarView cvAgenda;
    private RecyclerView rvEntregasAgenda;
    private TextView tvFechaSeleccionada;
    private TextView tvContadorEntregas;
    private DatabaseHelper dbHelper;
    private EntregaAdapter adapter;
    private List<PedidoItem> listaPedidos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agenda_entregas);

        dbHelper = new DatabaseHelper(this);
        listaPedidos = new ArrayList<>();

        cvAgenda = findViewById(R.id.cvAgenda);
        rvEntregasAgenda = findViewById(R.id.rvEntregasAgenda);
        tvFechaSeleccionada = findViewById(R.id.tvFechaSeleccionada);
        tvContadorEntregas = findViewById(R.id.tvContadorEntregas);

        rvEntregasAgenda.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EntregaAdapter(listaPedidos);
        rvEntregasAgenda.setAdapter(adapter);

        Calendar calendar = Calendar.getInstance();
        int anio = calendar.get(Calendar.YEAR);
        int mes = calendar.get(Calendar.MONTH);
        int dia = calendar.get(Calendar.DAY_OF_MONTH);

        cargarEntregas(anio, mes, dia);

        if (cvAgenda != null) {
            cvAgenda.setOnDateChangeListener((view, year, month, dayOfMonth) ->
                    cargarEntregas(year, month, dayOfMonth));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cvAgenda != null) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(cvAgenda.getDate());
            cargarEntregas(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        }
    }

    private void cargarEntregas(int year, int month, int dayOfMonth) {
        listaPedidos.clear();

        String fechaSeleccionada = String.format(
                Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth
        );

        if (tvFechaSeleccionada != null) {
            tvFechaSeleccionada.setText("Entregas del " + fechaSeleccionada);
        }

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String query = "SELECT " + DatabaseHelper.COL_PED_ID + ", "
                + DatabaseHelper.COL_PED_CLIENTE + ", "
                + DatabaseHelper.COL_PED_CATEGORIA + ", "
                + DatabaseHelper.COL_PED_HORA + ", "
                + DatabaseHelper.COL_PED_SALDO + ", "
                + DatabaseHelper.COL_PED_DIRECCION + ", "
                + DatabaseHelper.COL_PED_ESTADO
                + " FROM " + DatabaseHelper.TABLE_PEDIDOS
                + " WHERE " + DatabaseHelper.COL_PED_FECHA + " = ?"
                + " ORDER BY " + DatabaseHelper.COL_PED_HORA + " ASC";

        Cursor cursor = db.rawQuery(query, new String[]{fechaSeleccionada});

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(0);
                String cliente = cursor.getString(1);
                String categoria = cursor.getString(2);
                String hora = cursor.getString(3);
                double saldo = cursor.getDouble(4);
                String direccion = cursor.getString(5);
                String estado = cursor.getString(6);

                listaPedidos.add(new PedidoItem(id, cliente, categoria, hora, saldo, direccion, estado));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        if (tvContadorEntregas != null) {
            int total = listaPedidos.size();
            tvContadorEntregas.setText(total + (total == 1 ? " entrega" : " entregas"));
        }

        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }

    private static class PedidoItem {
        final int id;
        final String cliente, categoria, hora, direccion, estado;
        final double saldo;

        PedidoItem(int id, String cliente, String categoria, String hora, double saldo, String direccion, String estado) {
            this.id = id;
            this.cliente = cliente;
            this.categoria = categoria;
            this.hora = hora;
            this.saldo = saldo;
            this.direccion = direccion;
            this.estado = estado;
        }
    }

    private class EntregaAdapter extends RecyclerView.Adapter<EntregaAdapter.ViewHolder> {
        private final List<PedidoItem> items;

        EntregaAdapter(List<PedidoItem> items) {
            this.items = items;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_entrega_agenda, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            PedidoItem item = items.get(position);

            holder.tvHoraEntrega.setText(
                    (item.hora != null && !item.hora.isEmpty()) ? item.hora : "--:--"
            );
            holder.tvNombreClienteAgenda.setText(item.cliente);
            holder.tvDetallePedidoAgenda.setText(item.categoria);

            String ubicacion = (item.direccion != null && !item.direccion.isEmpty())
                    ? item.direccion
                    : "Entrega en local";
            holder.tvDireccionAgenda.setText(ubicacion);

            boolean entregado = item.estado != null && item.estado.equalsIgnoreCase("Entregado");
            if (entregado) {
                holder.tvEstadoSaldo.setText("Entregado");
                holder.tvEstadoSaldo.setTextColor(Color.parseColor("#1565C0"));
                holder.tvEstadoSaldo.setBackgroundColor(Color.parseColor("#E3F2FD"));
            } else if (item.saldo > 0) {
                holder.tvEstadoSaldo.setText("Pendiente: $" + String.format(Locale.getDefault(), "%.2f", item.saldo));
                holder.tvEstadoSaldo.setTextColor(Color.parseColor("#8B263E"));
                holder.tvEstadoSaldo.setBackgroundColor(Color.parseColor("#FCE4EC"));
            } else {
                holder.tvEstadoSaldo.setText("Liquidado");
                holder.tvEstadoSaldo.setTextColor(Color.parseColor("#2E7D32"));
                holder.tvEstadoSaldo.setBackgroundColor(Color.parseColor("#E8F5E9"));
            }

            holder.itemView.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    PedidoItem seleccionado = items.get(pos);
                    Intent intent = new Intent(Agenda_Entregas.this, DetallePedido.class);
                    intent.putExtra("ID_PEDIDO", seleccionado.id);
                    startActivity(intent);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvHoraEntrega, tvNombreClienteAgenda, tvDetallePedidoAgenda, tvDireccionAgenda, tvEstadoSaldo;

            ViewHolder(View itemView) {
                super(itemView);
                tvHoraEntrega = itemView.findViewById(R.id.tvHoraEntrega);
                tvNombreClienteAgenda = itemView.findViewById(R.id.tvNombreClienteAgenda);
                tvDetallePedidoAgenda = itemView.findViewById(R.id.tvDetallePedidoAgenda);
                tvDireccionAgenda = itemView.findViewById(R.id.tvDireccionAgenda);
                tvEstadoSaldo = itemView.findViewById(R.id.tvEstadoSaldo);
            }
        }
    }
}