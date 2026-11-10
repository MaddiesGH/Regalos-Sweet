package com.example.regalossweet;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Detalle_Producto extends AppCompatActivity {

    private ImageButton btnVolverCatalogo, btnEliminarProducto;
    private ImageView ivDetalleImagen;
    private TextView tvDetalleNombre, tvDetalleCategoria, tvDetallePrecio;
    private RecyclerView rvDetalleInsumos;

    private DatabaseHelper dbHelper;
    private int idProducto = -1;
    private List<InsumoRecetaDetalle> listaInsumosDetalle;
    private DetalleInsumoAdapter adapterInsumos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_producto);

        dbHelper = new DatabaseHelper(this);
        listaInsumosDetalle = new ArrayList<>();

        // Obtener el ID del producto enviado por el Intent
        idProducto = getIntent().getIntExtra("id_producto", -1);

        // Vincular vistas con el XML
        btnVolverCatalogo = findViewById(R.id.btnVolverCatalogo);
        btnEliminarProducto = findViewById(R.id.btnEliminarProducto);
        ivDetalleImagen = findViewById(R.id.ivDetalleImagen);
        tvDetalleNombre = findViewById(R.id.tvDetalleNombre);
        tvDetalleCategoria = findViewById(R.id.tvDetalleCategoria);
        tvDetallePrecio = findViewById(R.id.tvDetallePrecio);
        rvDetalleInsumos = findViewById(R.id.rvDetalleInsumos);

        rvDetalleInsumos.setLayoutManager(new LinearLayoutManager(this));

        Button btnEditarProducto = findViewById(R.id.btnEditarProducto);
        btnEditarProducto.setOnClickListener(v -> mostrarDialogoEditarProducto());

        // Configuramos el adaptador con los eventos de editar y eliminar
        adapterInsumos = new DetalleInsumoAdapter(listaInsumosDetalle, new DetalleInsumoAdapter.OnDetalleListener() {
            @Override
            public void onEditar(InsumoRecetaDetalle item) {
                mostrarDialogoEditarInsumoReceta(item);
            }

            @Override
            public void onEliminar(InsumoRecetaDetalle item) {
                mostrarDialogoEliminarInsumoReceta(item);
            }
        });
        rvDetalleInsumos.setAdapter(adapterInsumos);

        // Botón para volver atrás
        btnVolverCatalogo.setOnClickListener(v -> finish());

        // Botón eliminar producto del catálogo
        btnEliminarProducto.setOnClickListener(v -> {
            if (idProducto != -1) {
                boolean eliminado = dbHelper.eliminarProducto(idProducto);
                if (eliminado) {
                    Toast.makeText(this, "Producto eliminado con éxito", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "Error al eliminar el producto", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Cargar información del producto y sus insumos
        if (idProducto != -1) {
            cargarDatosProducto();
            cargarInsumosReceta();
        } else {
            Toast.makeText(this, "Error al cargar los datos del producto", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void cargarDatosProducto() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + DatabaseHelper.TABLE_PRODUCTOS + " WHERE " + DatabaseHelper.COL_PROD_ID + " = ?", new String[]{String.valueOf(idProducto)});
        if (c.moveToFirst()) {
            String nombre = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_PROD_NOMBRE));
            String categoria = c.getString(c.getColumnIndexOrThrow(DatabaseHelper.COL_PROD_CATEGORIA));
            double precio = c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.COL_PROD_PRECIO));

            tvDetalleNombre.setText(nombre);
            tvDetalleCategoria.setText("Categoría: " + categoria);
            tvDetallePrecio.setText(String.format(Locale.getDefault(), "$%.2f MXN", precio));
        }
        c.close();
        db.close();
    }

    private void cargarInsumosReceta() {
        listaInsumosDetalle.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Consulta que incluye el ID de la receta (COL_REC_ID) para permitir modificaciones directas
        String sql = "SELECT r." + DatabaseHelper.COL_REC_ID + ", i." + DatabaseHelper.COL_INS_NOMBRE + ", r." + DatabaseHelper.COL_REC_CANTIDAD + ", i." + DatabaseHelper.COL_INS_UNIDAD
                + " FROM " + DatabaseHelper.TABLE_RECETA_INSUMOS + " r"
                + " INNER JOIN " + DatabaseHelper.TABLE_INSUMOS + " i ON r." + DatabaseHelper.COL_REC_INS_ID + " = i." + DatabaseHelper.COL_INS_ID
                + " WHERE r." + DatabaseHelper.COL_REC_PROD_ID + " = ?";

        Cursor c = db.rawQuery(sql, new String[]{String.valueOf(idProducto)});
        try {
            while (c.moveToNext()) {
                int idReceta = c.getInt(0);
                String nombreInsumo = c.getString(1);
                double cantidad = c.getDouble(2);
                String unidad = c.getString(3);
                listaInsumosDetalle.add(new InsumoRecetaDetalle(idReceta, nombreInsumo, cantidad, unidad));
            }
        } finally {
            c.close();
            db.close();
        }
        adapterInsumos.notifyDataSetChanged();
    }

    private void mostrarDialogoEditarInsumoReceta(InsumoRecetaDetalle item) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("✏️ Editar cantidad de " + item.nombre);

        final EditText input = new EditText(this);
        input.setText(String.valueOf(item.cantidad));
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        builder.setView(input);

        builder.setPositiveButton("Actualizar", (dialog, which) -> {
            String nuevaCantStr = input.getText().toString().trim();
            if (!nuevaCantStr.isEmpty()) {
                double nuevaCantidad = Double.parseDouble(nuevaCantStr);

                SQLiteDatabase db = dbHelper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put(DatabaseHelper.COL_REC_CANTIDAD, nuevaCantidad);
                int filas = db.update(DatabaseHelper.TABLE_RECETA_INSUMOS, cv, DatabaseHelper.COL_REC_ID + " = ?", new String[]{String.valueOf(item.idReceta)});
                db.close();

                if (filas > 0) {
                    Toast.makeText(this, "Cantidad actualizada con éxito", Toast.LENGTH_SHORT).show();
                    cargarInsumosReceta();
                } else {
                    Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show();
                }
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void mostrarDialogoEliminarInsumoReceta(InsumoRecetaDetalle item) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar insumo")
                .setMessage("¿Deseas quitar " + item.nombre + " de la receta?")
                .setPositiveButton("Sí, eliminar", (dialog, which) -> {
                    boolean eliminado = dbHelper.eliminarRecetaInsumo(item.idReceta);
                    if (eliminado) {
                        Toast.makeText(this, "Insumo removido de la receta", Toast.LENGTH_SHORT).show();
                        cargarInsumosReceta();
                    } else {
                        Toast.makeText(this, "Error al quitar el insumo", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // =========================================================================
    // MODELO Y ADAPTADOR PARA LOS INSUMOS DE LA RECETA
    // =========================================================================
    public static class InsumoRecetaDetalle {
        int idReceta;
        String nombre;
        double cantidad;
        String unidad;

        public InsumoRecetaDetalle(int idReceta, String nombre, double cantidad, String unidad) {
            this.idReceta = idReceta;
            this.nombre = nombre;
            this.cantidad = cantidad;
            this.unidad = unidad;
        }
    }

    public static class DetalleInsumoAdapter extends RecyclerView.Adapter<DetalleInsumoAdapter.ViewHolderDetalle> {
        private final List<InsumoRecetaDetalle> lista;
        private final OnDetalleListener listener;

        public interface OnDetalleListener {
            void onEditar(InsumoRecetaDetalle item);
            void onEliminar(InsumoRecetaDetalle item);
        }

        public DetalleInsumoAdapter(List<InsumoRecetaDetalle> lista, OnDetalleListener listener) {
            this.lista = lista;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolderDetalle onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolderDetalle(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolderDetalle holder, int position) {
            InsumoRecetaDetalle item = lista.get(position);
            holder.text1.setText("• " + item.nombre);
            holder.text2.setText("Cantidad: " + item.cantidad + " " + item.unidad + " (Toca para editar | Mantén presionado para borrar)");

            // Tocar para editar cantidad
            holder.itemView.setOnClickListener(v -> listener.onEditar(item));

            // Mantener presionado para eliminar insumo de la receta
            holder.itemView.setOnLongClickListener(v -> {
                listener.onEliminar(item);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return lista.size();
        }

        public static class ViewHolderDetalle extends RecyclerView.ViewHolder {
            TextView text1, text2;

            public ViewHolderDetalle(@NonNull View itemView) {
                super(itemView);
                text1 = itemView.findViewById(android.R.id.text1);
                text2 = itemView.findViewById(android.R.id.text2);
            }
        }
    }
    private void mostrarDialogoEditarProducto() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("✏️ Editar Producto");

        // Creamos un diseño lineal con campos de texto para Nombre, Categoría y Precio
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);

        final EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del producto");
        etNombre.setText(tvDetalleNombre.getText().toString());
        layout.addView(etNombre);

        final EditText etCategoria = new EditText(this);
        etCategoria.setHint("Categoría");
        // Extraemos el texto quitando el prefijo "Categoría: "
        String catActual = tvDetalleCategoria.getText().toString().replace("Categoría: ", "");
        etCategoria.setText(catActual);
        layout.addView(etCategoria);

        final EditText etPrecio = new EditText(this);
        etPrecio.setHint("Precio ($)");
        etPrecio.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        // Extraemos solo el número del precio actual
        String precioActual = tvDetallePrecio.getText().toString().replaceAll("[^0-9.]", "");
        etPrecio.setText(precioActual);
        layout.addView(etPrecio);

        builder.setView(layout);

        builder.setPositiveButton("Guardar Cambios", (dialog, which) -> {
            String nuevoNombre = etNombre.getText().toString().trim();
            String nuevaCategoria = etCategoria.getText().toString().trim();
            String nuevoPrecioStr = etPrecio.getText().toString().trim();

            if (nuevoNombre.isEmpty() || nuevoPrecioStr.isEmpty()) {
                Toast.makeText(this, "El nombre y el precio son obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            double nuevoPrecio = Double.parseDouble(nuevoPrecioStr);

            // Actualizamos en la base de datos
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put(DatabaseHelper.COL_PROD_NOMBRE, nuevoNombre);
            cv.put(DatabaseHelper.COL_PROD_CATEGORIA, nuevaCategoria);
            cv.put(DatabaseHelper.COL_PROD_PRECIO, nuevoPrecio);

            int filas = db.update(DatabaseHelper.TABLE_PRODUCTOS, cv, DatabaseHelper.COL_PROD_ID + " = ?", new String[]{String.valueOf(idProducto)});
            db.close();

            if (filas > 0) {
                Toast.makeText(this, "Producto actualizado con éxito ✔️", Toast.LENGTH_SHORT).show();
                cargarDatosProducto(); // Recarga la vista con los nuevos datos
            } else {
                Toast.makeText(this, "Error al actualizar el producto", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }
}