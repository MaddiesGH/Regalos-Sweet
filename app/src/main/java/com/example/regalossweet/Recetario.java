package com.example.regalossweet;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class Recetario extends AppCompatActivity {

    private LinearLayout cardAsignarInsumos;
    private RecyclerView rvListaProductosReceta;

    private DatabaseHelper dbHelper;
    private GestorProductoAdapter adapter;
    private List<Producto> listaProductos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recetario);

        dbHelper = new DatabaseHelper(this);
        listaProductos = new ArrayList<>();

        // Vinculación de vistas con los IDs de tu XML
        cardAsignarInsumos = findViewById(R.id.cardAsignarInsumos);
        rvListaProductosReceta = findViewById(R.id.rvListaProductosReceta);

        rvListaProductosReceta.setLayoutManager(new LinearLayoutManager(this));

        // 1. Clic en la tarjeta de "Asignar Insumos" (Abre la nueva actividad de asignación)
        if (cardAsignarInsumos != null) {
            cardAsignarInsumos.setOnClickListener(v -> {
                Intent intent = new Intent(Recetario.this, AsignarInsumosActivity.class);
                startActivity(intent);
            });
        }

        // 2. Cargar los productos para la sección de consulta
        cargarProductosRecetario();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recargamos la lista por si se añadieron nuevos productos o recetas recientemente
        cargarProductosRecetario();
    }

    private void cargarProductosRecetario() {
        listaProductos.clear();
        listaProductos.addAll(dbHelper.obtenerTodosLosProductos());

        adapter = new GestorProductoAdapter(listaProductos, new GestorProductoAdapter.OnProductoListener() {
            @Override
            public void onEditar(Producto producto) {
                // Al hacer clic en un producto, abrimos su ficha detallada pasando el ID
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
}