package com.example.regalossweet;

import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class Catologo extends AppCompatActivity {

    private TabLayout tabLayoutCategorias;
    private RecyclerView rvProductosCatalogo;
    private FloatingActionButton fabAgregarProducto;
    private DatabaseHelper dbHelper;
    private GestorProductoAdapter adapter;
    private final List<Producto> listaProductos = new ArrayList<>();

    private final String[] categoriasNombres = {
            "Comida rápida",
            "Postres",
            "Pasteles",
            "Desayunos",
            "Regalos",
            "Ramos",
            "Bocadillos"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_catologo);

        dbHelper = new DatabaseHelper(this);

        tabLayoutCategorias = findViewById(R.id.tabLayoutCategorias);
        rvProductosCatalogo = findViewById(R.id.rvProductosCatalogo);
        fabAgregarProducto = findViewById(R.id.fabAgregarProducto);

        rvProductosCatalogo.setLayoutManager(new LinearLayoutManager(this));

        cargarProductosPorCategoria(categoriasNombres[0]);

        tabLayoutCategorias.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                if (position >= 0 && position < categoriasNombres.length) {
                    cargarProductosPorCategoria(categoriasNombres[position]);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        if (fabAgregarProducto != null) {
            fabAgregarProducto.setOnClickListener(v -> mostrarDialogoFormulario(null));
        }
    }

    private void cargarProductosPorCategoria(String categoria) {
        listaProductos.clear();
        listaProductos.addAll(dbHelper.obtenerProductosPorCategoria(categoria));

        adapter = new GestorProductoAdapter(listaProductos, new GestorProductoAdapter.OnProductoListener() {
            @Override
            public void onEditar(Producto producto) {
                mostrarDialogoFormulario(producto);
            }

            @Override
            public void onEliminar(Producto producto) {
                dbHelper.eliminarProducto(producto.getId());
                Toast.makeText(Catologo.this, "Producto dado de baja", Toast.LENGTH_SHORT).show();
                recargarCategoriaActual();
            }
        });

        rvProductosCatalogo.setAdapter(adapter);
    }

    private void recargarCategoriaActual() {
        int tabIndex = tabLayoutCategorias.getSelectedTabPosition();
        if (tabIndex >= 0 && tabIndex < categoriasNombres.length) {
            cargarProductosPorCategoria(categoriasNombres[tabIndex]);
        }
    }

    private void mostrarDialogoFormulario(Producto productoExistente) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del producto");

        EditText etPrecio = new EditText(this);
        etPrecio.setHint("Precio estándar");
        etPrecio.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        Spinner spCat = new Spinner(this);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categoriasNombres
        );
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCat.setAdapter(catAdapter);

        if (productoExistente != null) {
            etNombre.setText(productoExistente.getNombre());
            etPrecio.setText(String.valueOf(productoExistente.getPrecio()));
            for (int i = 0; i < categoriasNombres.length; i++) {
                if (categoriasNombres[i].equals(productoExistente.getCategoria())) {
                    spCat.setSelection(i);
                    break;
                }
            }
        } else {
            int tabIndex = tabLayoutCategorias.getSelectedTabPosition();
            if (tabIndex >= 0 && tabIndex < categoriasNombres.length) {
                spCat.setSelection(tabIndex);
            }
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);
        layout.addView(etNombre);
        layout.addView(etPrecio);
        layout.addView(spCat);

        builder.setView(layout);
        builder.setTitle(productoExistente == null ? "Alta de Producto" : "Editar Producto");

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            String nombre = etNombre.getText().toString().trim();
            String precioStr = etPrecio.getText().toString().trim();
            String categoria = spCat.getSelectedItem().toString();

            if (nombre.isEmpty() || precioStr.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            double precio;
            try {
                precio = Double.parseDouble(precioStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Ingresa un precio válido", Toast.LENGTH_SHORT).show();
                return;
            }

            if (productoExistente == null) {
                dbHelper.insertarProducto(nombre, categoria, precio);
                Toast.makeText(this, "Producto agregado con éxito", Toast.LENGTH_SHORT).show();
            } else {
                dbHelper.actualizarProducto(productoExistente.getId(), nombre, categoria, precio);
                Toast.makeText(this, "Producto actualizado con éxito", Toast.LENGTH_SHORT).show();
            }
            recargarCategoriaActual();
        });

        if (productoExistente != null) {
            builder.setNeutralButton("Dar de baja", (dialog, which) -> {
                dbHelper.eliminarProducto(productoExistente.getId());
                Toast.makeText(Catologo.this, "Producto dado de baja", Toast.LENGTH_SHORT).show();
                recargarCategoriaActual();
            });
        }

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}