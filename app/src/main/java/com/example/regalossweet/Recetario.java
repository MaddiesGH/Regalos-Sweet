package com.example.regalossweet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class Recetario extends AppCompatActivity {

    private LinearLayout cardAsignarInsumos;
    private RecyclerView rvListaProductosReceta;
    private DatabaseHelper dbHelper;
    private GestorProductoAdapter adapter;
    private final List<Producto> listaProductos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recetario);

        dbHelper = new DatabaseHelper(this);

        cardAsignarInsumos = findViewById(R.id.cardAsignarInsumos);
        rvListaProductosReceta = findViewById(R.id.rvListaProductosReceta);
        rvListaProductosReceta.setLayoutManager(new LinearLayoutManager(this));

        if (cardAsignarInsumos != null) {
            cardAsignarInsumos.setOnClickListener(v -> {
                Intent intent = new Intent(Recetario.this, AsignarInsumosActivity.class);
                startActivity(intent);
            });
        }

        cargarProductosRecetario();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarProductosRecetario();
    }

    private void cargarProductosRecetario() {
        listaProductos.clear();
        listaProductos.addAll(dbHelper.obtenerTodosLosProductos());

        adapter = new GestorProductoAdapter(listaProductos, new GestorProductoAdapter.OnProductoListener() {
            @Override
            public void onEditar(Producto producto) {
                Intent intent = new Intent(Recetario.this, Detalle_Producto.class);
                intent.putExtra("id_producto", producto.getId());
                startActivity(intent);
            }

            @Override
            public void onEliminar(Producto producto) {
                // En la sección de consulta del recetario no eliminamos directamente
            }
        });

        rvListaProductosReceta.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}