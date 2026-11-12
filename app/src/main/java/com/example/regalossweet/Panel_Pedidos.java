package com.example.regalossweet;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class Panel_Pedidos extends AppCompatActivity {

    private EditText etBuscador;
    private RecyclerView rvPedidos;
    private DatabaseHelper dbHelper;
    private PedidoAdapter pedidoAdapter;
    private List<Pedido> listaCompletaPedidos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_panel_pedidos);

        etBuscador = findViewById(R.id.etBuscadorPedidos);
        rvPedidos = findViewById(R.id.rvPedidosRegistrados);
        dbHelper = new DatabaseHelper(this);

        rvPedidos.setLayoutManager(new LinearLayoutManager(this));

        // Cargamos todos los pedidos al abrir la pantalla
        listaCompletaPedidos = dbHelper.obtenerTodosLosPedidos();
        pedidoAdapter = new PedidoAdapter(listaCompletaPedidos);
        rvPedidos.setAdapter(pedidoAdapter);

        // Configuramos el buscador en tiempo real
        etBuscador.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarPedidos(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filtrarPedidos(String texto) {
        List<Pedido> listaFiltrada = new ArrayList<>();
        String textoMinuscula = texto.toLowerCase();

        for (Pedido p : listaCompletaPedidos) {
            // Permite buscar por cliente, categoría o fecha tal como pide el croquis
            if (p.getCliente().toLowerCase().contains(textoMinuscula) ||
                    p.getCategoria().toLowerCase().contains(textoMinuscula) ||
                    p.getFecha().toLowerCase().contains(textoMinuscula)) {
                listaFiltrada.add(p);
            }
        }

        pedidoAdapter.actualizarLista(listaFiltrada);
    }
}