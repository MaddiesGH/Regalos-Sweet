package com.example.regalossweet;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class AsignarInsumosActivity extends AppCompatActivity {

    private Spinner spProducto, spInsumo, spUnidadMedida;
    private EditText etCantidad;
    private Button btnAgregarALista, btnGuardarRecetaFinal;
    private RecyclerView rvInsumosAsignados;

    private DatabaseHelper dbHelper;
    private List<Producto> listaProductos;
    private List<Inventario_Almacen.Insumo> listaInsumos;

    // Lista temporal para los insumos que el usuario va añadiendo a este producto antes de guardar
    private List<ItemRecetaTemporal> listaTemporal;
    private AdaptadorRecetaTemporal adapterTemporal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asignar_insumos);

        dbHelper = new DatabaseHelper(this);
        listaTemporal = new ArrayList<>();

        // Vincular vistas del XML
        spProducto = findViewById(R.id.spAsignarProducto);
        spInsumo = findViewById(R.id.spAsignarInsumo);
        spUnidadMedida = findViewById(R.id.spUnidadMedida);
        etCantidad = findViewById(R.id.etAsignarCantidad);
        btnAgregarALista = findViewById(R.id.btnAgregarALista);
        btnGuardarRecetaFinal = findViewById(R.id.btnGuardarRecetaFinal);
        rvInsumosAsignados = findViewById(R.id.rvInsumosAsignados);

        rvInsumosAsignados.setLayoutManager(new LinearLayoutManager(this));
        adapterTemporal = new AdaptadorRecetaTemporal(listaTemporal, new AdaptadorRecetaTemporal.OnItemClickListener() {
            @Override
            public void onEditar(int position) {
                mostrarDialogoEditarItem(position);
            }

            @Override
            public void onEliminar(int position) {
                listaTemporal.remove(position);
                adapterTemporal.notifyDataSetChanged();
                Toast.makeText(AsignarInsumosActivity.this, "Insumo removido de la lista", Toast.LENGTH_SHORT).show();
            }
        });
        rvInsumosAsignados.setAdapter(adapterTemporal);

        // Cargar datos en los Spinners
        cargarSpinners();

        // Botón para agregar elemento a la lista temporal
        btnAgregarALista.setOnClickListener(v -> agregarInsumoTemporal());

        // Botón final para guardar todo en la base de datos
        btnGuardarRecetaFinal.setOnClickListener(v -> guardarRecetaEnBaseDeDatos());
    }

    private void cargarSpinners() {
        // 1. Cargar Productos
        listaProductos = dbHelper.obtenerTodosLosProductos();
        List<String> nombresProd = new ArrayList<>();
        for (Producto p : listaProductos) {
            nombresProd.add(p.getNombre());
        }
        ArrayAdapter<String> adapterProd = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, nombresProd);
        adapterProd.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProducto.setAdapter(adapterProd);

        // 2. Cargar Insumos
        listaInsumos = dbHelper.obtenerTodosLosInsumos();
        List<String> nombresIns = new ArrayList<>();
        for (Inventario_Almacen.Insumo i : listaInsumos) {
            nombresIns.add(i.getNombre());
        }
        ArrayAdapter<String> adapterIns = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, nombresIns);
        adapterIns.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spInsumo.setAdapter(adapterIns);

        // 3. Cargar Unidades de medida comunes en el Spinner
        String[] unidades = {"kg", "g", "pzas", "ml", "lt", "cajas", "paquetes"};
        ArrayAdapter<String> adapterUnidad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, unidades);
        adapterUnidad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spUnidadMedida.setAdapter(adapterUnidad);
    }

    private void agregarInsumoTemporal() {
        if (listaProductos.isEmpty() || listaInsumos.isEmpty()) {
            Toast.makeText(this, "No hay productos o insumos registrados en el sistema", Toast.LENGTH_SHORT).show();
            return;
        }

        String cantidadStr = etCantidad.getText().toString().trim();
        if (cantidadStr.isEmpty()) {
            etCantidad.setError("Ingresa una cantidad");
            return;
        }

        double cantidad = Double.parseDouble(cantidadStr);
        int indexInsumo = spInsumo.getSelectedItemPosition();
        Inventario_Almacen.Insumo insumoSeleccionado = listaInsumos.get(indexInsumo);
        String unidadMedida = spUnidadMedida.getSelectedItem().toString();

        // Añadir a la lista temporal
        listaTemporal.add(new ItemRecetaTemporal(insumoSeleccionado.getId(), insumoSeleccionado.getNombre(), cantidad, unidadMedida));
        adapterTemporal.notifyDataSetChanged();

        etCantidad.setText("");
        Toast.makeText(this, "Insumo añadido a la lista temporal", Toast.LENGTH_SHORT).show();
    }

    private void mostrarDialogoEditarItem(int position) {
        ItemRecetaTemporal item = listaTemporal.get(position);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar cantidad: " + item.nombreInsumo);

        final EditText input = new EditText(this);
        input.setText(String.valueOf(item.cantidad));
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        builder.setView(input);

        builder.setPositiveButton("Actualizar", (dialog, which) -> {
            String nuevaCantStr = input.getText().toString().trim();
            if (!nuevaCantStr.isEmpty()) {
                item.cantidad = Double.parseDouble(nuevaCantStr);
                adapterTemporal.notifyDataSetChanged();
                Toast.makeText(this, "Cantidad actualizada", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void guardarRecetaEnBaseDeDatos() {
        if (listaTemporal.isEmpty()) {
            Toast.makeText(this, "La lista está vacía. Añade al menos un insumo.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (listaProductos.isEmpty()) {
            Toast.makeText(this, "Selecciona un producto válido.", Toast.LENGTH_SHORT).show();
            return;
        }

        int indexProducto = spProducto.getSelectedItemPosition();
        Producto productoSeleccionado = listaProductos.get(indexProducto);

        boolean exitoTotal = true;
        for (ItemRecetaTemporal item : listaTemporal) {
            boolean guardado = dbHelper.insertarRecetaInsumo(productoSeleccionado.getId(), item.idInsumo, item.cantidad);
            if (!guardado) {
                exitoTotal = false;
                break;
            }
        }

        if (exitoTotal) {
            Toast.makeText(this, "¡Receta guardada con éxito en la base de datos! ✔️", Toast.LENGTH_LONG).show();
            finish(); // Cierra la actividad y regresa al recetario principal
        } else {
            Toast.makeText(this, "Hubo un error al guardar algunos insumos", Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // MODELO Y ADAPTADOR PARA LA LISTA TEMPORAL
    // =========================================================================
    public static class ItemRecetaTemporal {
        int idInsumo;
        String nombreInsumo;
        double cantidad;
        String unidad;

        public ItemRecetaTemporal(int idInsumo, String nombreInsumo, double cantidad, String unidad) {
            this.idInsumo = idInsumo;
            this.nombreInsumo = nombreInsumo;
            this.cantidad = cantidad;
            this.unidad = unidad;
        }
    }

    public static class AdaptadorRecetaTemporal extends RecyclerView.Adapter<AdaptadorRecetaTemporal.ViewHolderTemporal> {

        private final List<ItemRecetaTemporal> items;
        private final OnItemClickListener listener;

        public interface OnItemClickListener {
            void onEditar(int position);
            void onEliminar(int position);
        }

        public AdaptadorRecetaTemporal(List<ItemRecetaTemporal> items, OnItemClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolderTemporal onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // Reutilizamos o creamos un diseño limpio para cada fila de insumo añadido
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolderTemporal(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolderTemporal holder, int position) {
            ItemRecetaTemporal item = items.get(position);
            holder.text1.setText(item.nombreInsumo + " - " + item.cantidad + " " + item.unidad);
            holder.text2.setText("Toca para Editar | Desliza o usa el menú para quitar");

            holder.itemView.setOnClickListener(v -> listener.onEditar(position));
            holder.itemView.setOnLongClickListener(v -> {
                listener.onEliminar(position);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        public static class ViewHolderTemporal extends RecyclerView.ViewHolder {
            TextView text1, text2;

            public ViewHolderTemporal(@NonNull View itemView) {
                super(itemView);
                text1 = itemView.findViewById(android.R.id.text1);
                text2 = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}