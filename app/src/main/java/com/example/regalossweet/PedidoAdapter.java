package com.example.regalossweet;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class PedidoAdapter extends RecyclerView.Adapter<PedidoAdapter.PedidoViewHolder> {

    private List<Pedido> listaPedidos;

    public PedidoAdapter(List<Pedido> listaPedidos) {
        this.listaPedidos = listaPedidos;
    }

    @NonNull
    @Override
    public PedidoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pedido, parent, false);
        return new PedidoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PedidoViewHolder holder, int position) {
        Pedido pedido = listaPedidos.get(position);
        holder.tvCliente.setText(pedido.getCliente());
        holder.tvFechaHora.setText("Entrega: " + pedido.getFecha() + " - " + pedido.getHora());
        holder.tvTotal.setText("Total: $" + pedido.getTotal() + " | Saldo: $" + pedido.getSaldo());

        holder.btnVerDetalle.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, DetallePedido.class);
            intent.putExtra("ID_PEDIDO", pedido.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return listaPedidos.size();
    }

    public void actualizarLista(List<Pedido> nuevaLista) {
        this.listaPedidos = nuevaLista;
        notifyDataSetChanged();
    }

    static class PedidoViewHolder extends RecyclerView.ViewHolder {
        TextView tvCliente, tvFechaHora, tvTotal;
        Button btnVerDetalle;

        public PedidoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCliente = itemView.findViewById(R.id.tvClienteItem);
            tvFechaHora = itemView.findViewById(R.id.tvFechaHoraItem);
            tvTotal = itemView.findViewById(R.id.tvTotalItem);
            btnVerDetalle = itemView.findViewById(R.id.btnVerDetalleItem);
        }
    }
}