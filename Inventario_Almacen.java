package com.example.regalossweet;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Inventario_Almacen extends AppCompatActivity {

    private static final int DECIMAL = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

    // ---- Lista de compras ----
    private static final double FACTOR_REABASTECIMIENTO = 2.0;

    /**
     * Condición SQL de "insumo por reabastecer": tiene stock mínimo configurado (> 0)
     * y la existencia es igual o menor a ese mínimo (misma regla que el aviso de stock crítico).
     * Si prefieres solo "estrictamente por debajo", cambia <= por <.
     */
    private static final String CONDICION_REABASTECER =
            DatabaseHelper.COL_INS_STOCK_MINIMO + " > 0 AND "
                    + DatabaseHelper.COL_INS_STOCK_ACTUAL + " <= " + DatabaseHelper.COL_INS_STOCK_MINIMO;

    // Vistas
    private RecyclerView rvInsumos;
    private TextInputEditText etBuscar;
    private MaterialButton btnBuscar, btnAgregar, btnListaCompras;

    // Datos
    private InsumoAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<Insumo> insumosActuales = new ArrayList<>();

    // ====================================================================================== //
    //  CICLO DE VIDA
    // ====================================================================================== //
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventario_almacen);

        dbHelper = new DatabaseHelper(this);

        rvInsumos = findViewById(R.id.rvInsumosAlmacen);
        etBuscar = findViewById(R.id.etBuscarInsumo);
        btnBuscar = findViewById(R.id.btnBuscarInsumo);
        btnAgregar = findViewById(R.id.btnAgregarInsumo);
        btnListaCompras = findViewById(R.id.btnListaCompras);

        // Botones de cada tarjeta: Actualizar stock / Eliminar
        adapter = new InsumoAdapter(new InsumoAdapter.OnInsumoAccion() {
            @Override public void onActualizar(Insumo insumo) { mostrarDialogoAjuste(insumo); }
            @Override public void onEliminar(Insumo insumo) { confirmarEliminar(insumo); }
        });
        rvInsumos.setLayoutManager(new LinearLayoutManager(this));
        rvInsumos.setAdapter(adapter);

        // Buscar: en vivo mientras se escribe...
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { aplicarFiltro(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        // ...y con el botón "Buscar" o la lupa del teclado
        btnBuscar.setOnClickListener(v -> buscarInsumo());
        etBuscar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                buscarInsumo();
                return true;
            }
            return false;
        });

        btnAgregar.setOnClickListener(v -> mostrarDialogoAgregar());
        btnListaCompras.setOnClickListener(v -> mostrarListaCompras());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recarga cada vez que se vuelve a la pantalla (el stock pudo cambiar tras un pedido)
        cargarInsumos();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbHelper.close();
    }

    // ====================================================================================== //
    //  LEER / BUSCAR
    // ====================================================================================== //
    private void cargarInsumos() {
        insumosActuales = consultarInsumos();
        adapter.setInsumos(insumosActuales);
        aplicarFiltro();
        actualizarEtiquetaListaCompras();
    }

    private void aplicarFiltro() {
        String texto = etBuscar.getText() != null ? etBuscar.getText().toString() : "";
        adapter.filtrar(texto);
    }

    /** Botón "Buscar": cierra el teclado, aplica el filtro y avisa cuántos resultados hay. */
    private void buscarInsumo() {
        ocultarTeclado();
        aplicarFiltro();

        String texto = etBuscar.getText() != null ? etBuscar.getText().toString().trim() : "";
        if (texto.isEmpty()) return;

        int n = adapter.getItemCount();
        Toast.makeText(this,
                n == 0 ? "No se encontró ningún insumo" : n + " resultado(s)",
                Toast.LENGTH_SHORT).show();
    }

    private void ocultarTeclado() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        View foco = getCurrentFocus();
        if (imm != null && foco != null) {
            imm.hideSoftInputFromWindow(foco.getWindowToken(), 0);
        }
    }

    /** Lee la tabla Insumos; los de stock crítico (actual <= mínimo) aparecen primero. */
    private List<Insumo> consultarInsumos() {
        List<Insumo> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + DatabaseHelper.COL_INS_ID + ", "
                + DatabaseHelper.COL_INS_NOMBRE + ", "
                + DatabaseHelper.COL_INS_TIPO + ", "
                + DatabaseHelper.COL_INS_UNIDAD + ", "
                + DatabaseHelper.COL_INS_STOCK_ACTUAL + ", "
                + DatabaseHelper.COL_INS_STOCK_MINIMO
                + " FROM " + DatabaseHelper.TABLE_INSUMOS
                + " ORDER BY (" + DatabaseHelper.COL_INS_STOCK_ACTUAL + " <= "
                + DatabaseHelper.COL_INS_STOCK_MINIMO + ") DESC, "
                + DatabaseHelper.COL_INS_NOMBRE;
        Cursor c = db.rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                lista.add(new Insumo(c.getInt(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getDouble(4), c.getDouble(5)));
            }
        } finally {
            c.close();
        }
        return lista;
    }

    // ====================================================================================== //
    //  CREATE: Agregar insumo
    // ====================================================================================== //
    private void mostrarDialogoAgregar() {
        LinearLayout form = crearFormulario();

        EditText etNombre = crearCampo("Nombre del insumo",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner spTipo = crearSpinner(new String[]{"Ingrediente", "Empaque"});
        Spinner spUnidad = crearSpinner(new String[]{"kg", "g", "l", "ml", "piezas"});
        EditText etStock = crearCampo("Cantidad que tienes ahora", DECIMAL);
        EditText etMinimo = crearCampo("Cantidad mínima (te avisamos si baja de aquí)", DECIMAL);

        form.addView(etNombre);
        form.addView(crearEtiqueta("Tipo de insumo"));
        form.addView(spTipo);
        form.addView(crearEtiqueta("¿En qué se mide?"));
        form.addView(spUnidad);
        form.addView(etStock);
        form.addView(etMinimo);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("➕ Agregar insumo")
                .setView(envolverEnScroll(form))
                .setPositiveButton("Guardar", null)   // se define abajo para no cerrar si hay errores
                .setNegativeButton("Cancelar", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            if (nombre.isEmpty()) {
                etNombre.setError("Escribe el nombre del insumo");
                return;
            }
            if (existeNombre(nombre, -1)) {
                etNombre.setError("Ya existe un insumo con ese nombre");
                return;
            }
            Double stock = leerDecimal(etStock);
            if (stock == null) {
                etStock.setError("Escribe una cantidad, por ejemplo 2 o 1.5 (puede ser 0)");
                return;
            }
            Double minimo = leerDecimal(etMinimo);
            if (minimo == null) {
                etMinimo.setError("Escribe una cantidad, por ejemplo 2 o 1.5");
                return;
            }

            long id = insertarInsumo(nombre,
                    spTipo.getSelectedItem().toString(),
                    spUnidad.getSelectedItem().toString(),
                    stock, minimo);

            if (id == -1) {
                Toast.makeText(this, "No se pudo guardar. Intenta de nuevo.", Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, "Insumo agregado: " + nombre, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            cargarInsumos();
        }));
        dialog.show();
    }

    private long insertarInsumo(String nombre, String tipo, String unidad, double stock, double minimo) {
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_INS_NOMBRE, nombre);
        cv.put(DatabaseHelper.COL_INS_TIPO, tipo);
        cv.put(DatabaseHelper.COL_INS_UNIDAD, unidad);
        cv.put(DatabaseHelper.COL_INS_STOCK_ACTUAL, stock);
        cv.put(DatabaseHelper.COL_INS_STOCK_MINIMO, minimo);
        return dbHelper.getWritableDatabase().insert(DatabaseHelper.TABLE_INSUMOS, null, cv);
    }

    /** ¿Ya hay otro insumo con ese nombre? (excluirId = el que se está editando, o -1) */
    private boolean existeNombre(String nombre, int excluirId) {
        for (Insumo i : insumosActuales) {
            if (i.getId() != excluirId && i.getNombre().equalsIgnoreCase(nombre)) return true;
        }
        return false;
    }

    // ====================================================================================== //
    //  UPDATE: Actualizar insumo = ajuste manual de inventario
    // ====================================================================================== //
    private void mostrarDialogoAjuste(Insumo insumo) {
        String unidad = insumo.getUnidad();
        LinearLayout form = crearFormulario();

        TextView tvInfo = new TextView(this);
        tvInfo.setText(insumo.getNombre() + "\nTienes: "
                + formatearCantidad(insumo.getStockActual()) + " " + unidad);
        tvInfo.setTextColor(Color.parseColor("#333333"));
        tvInfo.setTextSize(15);
        tvInfo.setTypeface(null, Typeface.BOLD);

        RadioGroup grupo = new RadioGroup(this);
        grupo.setOrientation(RadioGroup.VERTICAL);
        grupo.setPadding(0, dp(8), 0, 0);
        RadioButton rbSumar = crearOpcion("➕ Sumar");
        RadioButton rbRestar = crearOpcion("➖ Restar");
        RadioButton rbFijar = crearOpcion("✏️ Poner total");
        grupo.addView(rbSumar);
        grupo.addView(rbRestar);
        grupo.addView(rbFijar);
        rbSumar.setChecked(true);

        EditText etCantidad = crearCampo("Cantidad (" + unidad + ")", DECIMAL);

        // Muestra cuánto va a quedar antes de guardar
        TextView tvResultado = new TextView(this);
        tvResultado.setTextSize(14);
        tvResultado.setTypeface(null, Typeface.BOLD);
        tvResultado.setPadding(0, dp(8), 0, 0);

        Runnable actualizarVista = () -> {
            Double cant = leerDecimal(etCantidad);
            if (cant == null) {
                tvResultado.setText("");
                return;
            }
            double resultado = calcularNuevoStock(insumo.getStockActual(), cant,
                    rbSumar.isChecked(), rbRestar.isChecked());
            if (resultado < 0) {
                tvResultado.setTextColor(Color.parseColor("#D32F2F"));
                tvResultado.setText("Solo tienes " + formatearCantidad(insumo.getStockActual()) + " " + unidad);
            } else {
                tvResultado.setTextColor(Color.parseColor("#2E7D32"));
                tvResultado.setText("Quedarán: " + formatearCantidad(resultado) + " " + unidad);
            }
        };
        grupo.setOnCheckedChangeListener((g, idSeleccionado) -> actualizarVista.run());
        etCantidad.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence t, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence t, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { actualizarVista.run(); }
        });

        form.addView(tvInfo);
        form.addView(grupo);
        form.addView(etCantidad);
        form.addView(tvResultado);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Actualizar cantidad")
                .setView(envolverEnScroll(form))
                .setPositiveButton("Guardar", null)   // se define abajo para no cerrar si hay error
                .setNegativeButton("Cancelar", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Double cantidad = leerDecimal(etCantidad);
            if (cantidad == null) {
                etCantidad.setError("Escribe una cantidad");
                return;
            }

            double nuevo = calcularNuevoStock(insumo.getStockActual(), cantidad,
                    rbSumar.isChecked(), rbRestar.isChecked());
            if (nuevo < 0) {
                etCantidad.setError("Solo tienes " + formatearCantidad(insumo.getStockActual()) + " " + unidad);
                return;
            }

            // El mínimo no cambia: se define al agregar el insumo
            if (!actualizarStock(insumo.getId(), nuevo, insumo.getStockMinimo())) {
                Toast.makeText(this, "No se pudo guardar. Intenta de nuevo.", Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, insumo.getNombre() + " ahora tiene "
                    + formatearCantidad(nuevo) + " " + unidad, Toast.LENGTH_LONG).show();
            dialog.dismiss();
            cargarInsumos();
        }));
        dialog.show();
    }

    /** Sumar, restar o poner el total. El resultado se redondea para evitar 0.30000000000000004. */
    private double calcularNuevoStock(double actual, double cantidad, boolean sumar, boolean restar) {
        double nuevo = sumar ? actual + cantidad : restar ? actual - cantidad : cantidad;
        return Math.round(nuevo * 1000.0) / 1000.0;
    }

    private boolean actualizarStock(int idInsumo, double stockActual, double stockMinimo) {
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_INS_STOCK_ACTUAL, stockActual);
        cv.put(DatabaseHelper.COL_INS_STOCK_MINIMO, stockMinimo);
        int filas = dbHelper.getWritableDatabase().update(DatabaseHelper.TABLE_INSUMOS, cv,
                DatabaseHelper.COL_INS_ID + " = ?", new String[]{String.valueOf(idInsumo)});
        return filas > 0;
    }

    // ====================================================================================== //
    //  DELETE: Eliminar insumo
    // ====================================================================================== //
    private void confirmarEliminar(Insumo insumo) {
        int recetas = contarRecetasConInsumo(insumo.getId());

        StringBuilder msg = new StringBuilder("¿Seguro que quieres eliminar «")
                .append(insumo.getNombre()).append("»?");
        if (recetas > 0) {
            msg.append("\n\nEste insumo está en ").append(recetas)
                    .append(recetas == 1 ? " receta." : " recetas.")
                    .append(" Si lo eliminas, esos productos ya no lo descontarán de tu almacén.");
        }
        msg.append("\n\nEsta acción no se puede deshacer.");

        new AlertDialog.Builder(this)
                .setTitle("Eliminar insumo")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setMessage(msg.toString())
                .setPositiveButton("Eliminar", (d, w) -> {
                    if (eliminarInsumo(insumo.getId())) {
                        Toast.makeText(this, "Insumo eliminado: " + insumo.getNombre(),
                                Toast.LENGTH_SHORT).show();
                        cargarInsumos();
                    } else {
                        Toast.makeText(this, "No se pudo eliminar. Intenta de nuevo.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private int contarRecetasConInsumo(int idInsumo) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_RECETA_INSUMOS
                + " WHERE " + DatabaseHelper.COL_REC_INS_ID + " = ?", new String[]{String.valueOf(idInsumo)});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Borra el insumo y sus filas en Receta_Insumos dentro de una sola transacción. */
    private boolean eliminarInsumo(int idInsumo) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String[] args = new String[]{String.valueOf(idInsumo)};
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TABLE_RECETA_INSUMOS, DatabaseHelper.COL_REC_INS_ID + " = ?", args);
            int filas = db.delete(DatabaseHelper.TABLE_INSUMOS, DatabaseHelper.COL_INS_ID + " = ?", args);
            db.setTransactionSuccessful();
            return filas > 0;
        } finally {
            db.endTransaction();
        }
    }

    // ====================================================================================== //
    //  GENERADOR DE LISTA DE COMPRAS
    //  Consulta SQL que agrupa los insumos que están por debajo del stock mínimo configurado.
    // ====================================================================================== //

    /** Un renglón de la lista de compras. */
    static class ItemCompra {
        final String nombre;
        final String grupo;      // tipo: Ingrediente / Empaque
        final String unidad;
        final double actual;
        final double minimo;
        final double sugerido;   // cantidad sugerida a comprar

        ItemCompra(String nombre, String grupo, String unidad, double actual, double minimo, double sugerido) {
            this.nombre = nombre;
            this.grupo = grupo;
            this.unidad = unidad;
            this.actual = actual;
            this.minimo = minimo;
            this.sugerido = sugerido;
        }
    }

    /**
     * CONSULTA 1 (detalle): insumos por reabastecer, ordenados por grupo y nombre.
     *
     *   SELECT nombre, COALESCE(tipo,'Otros') AS grupo, unidad_medida, stock_actual, stock_minimo,
     *          (stock_minimo * 2.0 - stock_actual) AS sugerido
     *   FROM Insumos
     *   WHERE stock_minimo > 0 AND stock_actual <= stock_minimo
     *   ORDER BY grupo, nombre
     */
    private List<ItemCompra> consultarListaCompras() {
        List<ItemCompra> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + DatabaseHelper.COL_INS_NOMBRE
                + ", COALESCE(" + DatabaseHelper.COL_INS_TIPO + ", 'Otros') AS grupo"
                + ", " + DatabaseHelper.COL_INS_UNIDAD
                + ", " + DatabaseHelper.COL_INS_STOCK_ACTUAL
                + ", " + DatabaseHelper.COL_INS_STOCK_MINIMO
                + ", (" + DatabaseHelper.COL_INS_STOCK_MINIMO + " * " + FACTOR_REABASTECIMIENTO
                + " - " + DatabaseHelper.COL_INS_STOCK_ACTUAL + ") AS sugerido"
                + " FROM " + DatabaseHelper.TABLE_INSUMOS
                + " WHERE " + CONDICION_REABASTECER
                + " ORDER BY grupo, " + DatabaseHelper.COL_INS_NOMBRE;
        Cursor c = db.rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                lista.add(new ItemCompra(c.getString(0), c.getString(1), c.getString(2),
                        c.getDouble(3), c.getDouble(4), c.getDouble(5)));
            }
        } finally {
            c.close();
        }
        return lista;
    }

    /**
     * CONSULTA 2 (agrupada): cuántos insumos por reabastecer hay en cada grupo.
     *
     *   SELECT COALESCE(tipo,'Otros') AS grupo, COUNT(*)
     *   FROM Insumos
     *   WHERE stock_minimo > 0 AND stock_actual <= stock_minimo
     *   GROUP BY grupo
     *   ORDER BY grupo
     */
    private Map<String, Integer> contarPorGrupo() {
        Map<String, Integer> conteos = new LinkedHashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COALESCE(" + DatabaseHelper.COL_INS_TIPO + ", 'Otros') AS grupo, COUNT(*)"
                + " FROM " + DatabaseHelper.TABLE_INSUMOS
                + " WHERE " + CONDICION_REABASTECER
                + " GROUP BY grupo ORDER BY grupo";
        Cursor c = db.rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                conteos.put(c.getString(0), c.getInt(1));
            }
        } finally {
            c.close();
        }
        return conteos;
    }

    /** CONSULTA 3: total de insumos por reabastecer (para el número del botón). */
    private int contarPorReabastecer() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_INSUMOS
                + " WHERE " + CONDICION_REABASTECER, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    private void actualizarEtiquetaListaCompras() {
        int n = contarPorReabastecer();
        btnListaCompras.setText(n > 0 ? "🛒 Lista de compras (" + n + ")" : "🛒 Lista de compras");
    }

    /** Botón "Lista de compras": muestra la lista agrupada y permite compartirla. */
    private void mostrarListaCompras() {
        List<ItemCompra> items = consultarListaCompras();
        if (items.isEmpty()) {
            Toast.makeText(this, "No hay nada por comprar: todo está arriba del mínimo", Toast.LENGTH_LONG).show();
            return;
        }

        String texto = armarTextoListaCompras(items, contarPorGrupo());

        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(14);
        tv.setTextColor(Color.parseColor("#333333"));
        tv.setPadding(dp(20), dp(12), dp(20), dp(8));
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);

        new AlertDialog.Builder(this)
                .setTitle("🛒 Lista de compras")
                .setView(sv)
                .setPositiveButton("Compartir", (d, w) -> compartirTexto(texto))
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private String armarTextoListaCompras(List<ItemCompra> items, Map<String, Integer> conteos) {
        StringBuilder sb = new StringBuilder("LISTA DE COMPRAS - Regalos Sweet\n");
        sb.append(new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date())).append("\n");

        for (Map.Entry<String, Integer> grupo : conteos.entrySet()) {
            String nombreGrupo = grupo.getKey();
            sb.append("\n").append("Empaque".equalsIgnoreCase(nombreGrupo) ? "📦 " : "🥚 ")
                    .append(nombreGrupo.toUpperCase(Locale.getDefault()))
                    .append(" (").append(grupo.getValue()).append(")\n");

            for (ItemCompra it : items) {
                if (!it.grupo.equals(nombreGrupo)) continue;
                // Las piezas se compran enteras: se redondea hacia arriba
                double comprar = "piezas".equalsIgnoreCase(it.unidad) ? Math.ceil(it.sugerido) : it.sugerido;
                sb.append("• ").append(it.nombre)
                        .append(": te quedan ").append(formatearCantidad(it.actual)).append(" ").append(it.unidad)
                        .append(" (mínimo ").append(formatearCantidad(it.minimo)).append(")")
                        .append(" → compra ").append(formatearCantidad(comprar)).append(" ").append(it.unidad)
                        .append("\n");
            }
        }
        return sb.toString();
    }

    private void compartirTexto(String texto) {
        Intent envio = new Intent(Intent.ACTION_SEND);
        envio.setType("text/plain");
        envio.putExtra(Intent.EXTRA_SUBJECT, "Lista de compras - Regalos Sweet");
        envio.putExtra(Intent.EXTRA_TEXT, texto);
        startActivity(Intent.createChooser(envio, "Compartir lista de compras"));
    }

    // ====================================================================================== //
    //  UTILIDADES PARA LOS DIÁLOGOS (se crean por código, no requieren archivos XML nuevos)
    // ====================================================================================== //
    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private LinearLayout crearFormulario() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(12), dp(20), dp(4));
        return l;
    }

    private ScrollView envolverEnScroll(LinearLayout contenido) {
        ScrollView sv = new ScrollView(this);
        sv.addView(contenido);
        return sv;
    }

    private EditText crearCampo(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setSingleLine(true);
        return e;
    }

    private TextView crearEtiqueta(String texto) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextColor(Color.parseColor("#8B263E"));
        t.setTextSize(13);
        t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0, dp(12), 0, dp(2));
        return t;
    }

    private Spinner crearSpinner(String[] opciones) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opciones));
        return s;
    }

    private RadioButton crearOpcion(String texto) {
        RadioButton rb = new RadioButton(this);
        rb.setText(texto);
        rb.setId(View.generateViewId());
        return rb;
    }

    /** Lee un número >= 0 (acepta coma o punto). Devuelve null si está vacío o es inválido. */
    private Double leerDecimal(EditText et) {
        String t = et.getText().toString().trim().replace(',', '.');
        if (t.isEmpty()) return null;
        try {
            double v = Double.parseDouble(t);
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 0) return null;
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ====================================================================================== //
    //  VALIDACIÓN DE INVENTARIO (se llama desde la pantalla de pedidos)
    //
    //  Uso:  if (!Inventario_Almacen.hayStockSuficiente(this, dbHelper, mapaPedido)) return;
    //  mapaPedido = id_producto -> cantidad pedida
    // ====================================================================================== //

    /** Insumo que necesita el pedido: cuánto requiere vs. cuánto hay en el almacén. */
    static class Requerimiento {
        final String nombre;
        final String unidad;
        final double disponible;
        double requerido;

        Requerimiento(String nombre, String unidad, double disponible) {
            this.nombre = nombre;
            this.unidad = unidad;
            this.disponible = disponible;
        }

        double getFaltante() { return requerido - disponible; }
    }

    /**
     * Consulta Receta_Insumos y suma lo que necesita TODO el pedido
     * por insumo. Si dos productos usan la misma harina, se acumula.
     */
    private static Map<Integer, Requerimiento> calcularRequerimientos(
            SQLiteDatabase db, Map<Integer, Integer> pedido) {

        Map<Integer, Requerimiento> requeridos = new LinkedHashMap<>();
        if (pedido == null || pedido.isEmpty()) return requeridos;

        // IN (?, ?, ?) con un "?" por cada producto del pedido
        StringBuilder marcas = new StringBuilder();
        String[] args = new String[pedido.size()];
        int n = 0;
        for (Integer idProducto : pedido.keySet()) {
            marcas.append(n == 0 ? "?" : ", ?");
            args[n++] = String.valueOf(idProducto);
        }

        String sql = "SELECT r." + DatabaseHelper.COL_REC_PROD_ID
                + ", r." + DatabaseHelper.COL_REC_INS_ID
                + ", r." + DatabaseHelper.COL_REC_CANTIDAD
                + ", i." + DatabaseHelper.COL_INS_NOMBRE
                + ", i." + DatabaseHelper.COL_INS_UNIDAD
                + ", i." + DatabaseHelper.COL_INS_STOCK_ACTUAL
                + " FROM " + DatabaseHelper.TABLE_RECETA_INSUMOS + " r"
                + " INNER JOIN " + DatabaseHelper.TABLE_INSUMOS + " i"
                + " ON i." + DatabaseHelper.COL_INS_ID + " = r." + DatabaseHelper.COL_REC_INS_ID
                + " WHERE r." + DatabaseHelper.COL_REC_PROD_ID + " IN (" + marcas + ")";

        Cursor c = db.rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                int idProducto = c.getInt(0);
                int idInsumo = c.getInt(1);
                double porUnidad = c.getDouble(2);      // cantidad de insumo por 1 producto
                Integer cantidadPedida = pedido.get(idProducto);
                if (cantidadPedida == null) continue;

                Requerimiento req = requeridos.get(idInsumo);
                if (req == null) {
                    req = new Requerimiento(c.getString(3), c.getString(4), c.getDouble(5));
                    requeridos.put(idInsumo, req);
                }
                req.requerido += porUnidad * cantidadPedida;
            }
        } finally {
            c.close();
        }
        return requeridos;
    }

    /**
     * Valida el pedido contra el inventario.
     */
    public static boolean hayStockSuficiente(Context activity, DatabaseHelper dbHelper,
                                             Map<Integer, Integer> pedido) {
        List<Requerimiento> faltantes = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        for (Requerimiento r : calcularRequerimientos(db, pedido).values()) {
            if (r.requerido > r.disponible + 1e-9) faltantes.add(r);
        }

        if (faltantes.isEmpty()) return true;

        mostrarDialogoStockInsuficiente(activity, faltantes);
        return false;
    }

    private static void mostrarDialogoStockInsuficiente(Context activity, List<Requerimiento> faltantes) {
        StringBuilder sb = new StringBuilder("No se puede guardar el pedido porque no alcanza lo siguiente:\n");
        for (Requerimiento f : faltantes) {
            sb.append("\n• ").append(f.nombre)
                    .append("\n   Necesitas: ").append(formatearCantidad(f.requerido)).append(" ").append(f.unidad)
                    .append("\n   Tienes: ").append(formatearCantidad(f.disponible)).append(" ").append(f.unidad)
                    .append("\n   Te faltan: ").append(formatearCantidad(f.getFaltante())).append(" ").append(f.unidad)
                    .append("\n");
        }
        new AlertDialog.Builder(activity)
                .setTitle("No alcanzan los insumos")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setMessage(sb.toString())
                .setPositiveButton("Entendido", null)
                .show();
    }

    /**
     * Descuenta del inventario lo que consume el pedido. Llamar DENTRO de la
     * transacción de guardado, con la misma "db" abierta con getWritableDatabase().
     */
    public static void descontarStock(SQLiteDatabase db, Map<Integer, Integer> pedido) {
        for (Map.Entry<Integer, Requerimiento> e : calcularRequerimientos(db, pedido).entrySet()) {
            db.execSQL("UPDATE " + DatabaseHelper.TABLE_INSUMOS
                            + " SET " + DatabaseHelper.COL_INS_STOCK_ACTUAL
                            + " = " + DatabaseHelper.COL_INS_STOCK_ACTUAL + " - ?"
                            + " WHERE " + DatabaseHelper.COL_INS_ID + " = ?",
                    new Object[]{e.getValue().requerido, e.getKey()});
        }
    }

    private static String formatearCantidad(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.format(Locale.getDefault(), "%.0f", v);
        }
        return String.format(Locale.getDefault(), "%.2f", v);
    }

    // ====================================================================================== //
    //  MODELO: un insumo del almacén
    // ====================================================================================== //
    static class Insumo {
        private final int id;
        private final String nombre;
        private final String tipo;
        private final String unidad;
        private final double stockActual;
        private final double stockMinimo;

        Insumo(int id, String nombre, String tipo, String unidad,
               double stockActual, double stockMinimo) {
            this.id = id;
            this.nombre = nombre;
            this.tipo = tipo;
            this.unidad = unidad;
            this.stockActual = stockActual;
            this.stockMinimo = stockMinimo;
        }

        int getId() { return id; }
        String getNombre() { return nombre; }
        String getTipo() { return tipo; }
        String getUnidad() { return unidad; }
        double getStockActual() { return stockActual; }
        double getStockMinimo() { return stockMinimo; }

        /** Stock crítico: la existencia es igual o menor al mínimo. */
        boolean esCritico() { return stockActual <= stockMinimo; }
    }

    // ====================================================================================== //
    //  ADAPTADOR: pinta cada insumo con item_insumo_almacen.xml
    // ====================================================================================== //
    static class InsumoAdapter extends RecyclerView.Adapter<InsumoAdapter.ViewHolder> {

        /** Acciones de los botones de cada tarjeta. */
        interface OnInsumoAccion {
            void onActualizar(Insumo insumo);
            void onEliminar(Insumo insumo);
        }

        private final List<Insumo> todos = new ArrayList<>();
        private final List<Insumo> visibles = new ArrayList<>();
        private final OnInsumoAccion listener;

        InsumoAdapter(OnInsumoAccion listener) {
            this.listener = listener;
        }

        /** Reemplaza la lista completa. Después llama a filtrar(...) para refrescar la vista. */
        void setInsumos(List<Insumo> nuevos) {
            todos.clear();
            todos.addAll(nuevos);
        }

        /** Filtra por nombre o tipo, sin distinguir mayúsculas. */
        void filtrar(String texto) {
            String q = texto == null ? "" : texto.trim().toLowerCase(Locale.getDefault());
            visibles.clear();
            for (Insumo i : todos) {
                if (q.isEmpty()
                        || i.getNombre().toLowerCase(Locale.getDefault()).contains(q)
                        || i.getTipo().toLowerCase(Locale.getDefault()).contains(q)) {
                    visibles.add(i);
                }
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_insumo_almacen, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int position) {
            Insumo i = visibles.get(position);

            h.tvIcono.setText("Empaque".equalsIgnoreCase(i.getTipo()) ? "📦" : "🥚");
            h.tvNombre.setText(i.getNombre());
            h.tvTipo.setText(i.getTipo());
            h.tvStockMinimo.setText(formatear(i.getStockMinimo()) + " " + i.getUnidad());
            h.tvStockActual.setText(formatear(i.getStockActual()));
            h.tvUnidad.setText(i.getUnidad());

            // Alerta roja solo si el stock es crítico
            boolean critico = i.esCritico();
            h.tvAlerta.setVisibility(critico ? View.VISIBLE : View.GONE);
            h.tvStockActual.setTextColor(Color.parseColor(critico ? "#D32F2F" : "#2E7D32"));

            // Botones de la tarjeta
            h.btnActualizar.setOnClickListener(v -> {
                int pos = h.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onActualizar(visibles.get(pos));
                }
            });
            h.btnEliminar.setOnClickListener(v -> {
                int pos = h.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onEliminar(visibles.get(pos));
                }
            });
        }

        @Override
        public int getItemCount() {
            return visibles.size();
        }

        private String formatear(double v) {
            return formatearCantidad(v);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvIcono, tvNombre, tvTipo, tvStockMinimo, tvAlerta, tvStockActual, tvUnidad;
            final MaterialButton btnActualizar, btnEliminar;

            ViewHolder(@NonNull View v) {
                super(v);
                tvIcono = v.findViewById(R.id.tvIconoTipo);
                tvNombre = v.findViewById(R.id.tvNombreInsumo);
                tvTipo = v.findViewById(R.id.tvTipoInsumo);
                tvStockMinimo = v.findViewById(R.id.tvStockMinimo);
                tvAlerta = v.findViewById(R.id.tvAlertaStock);
                tvStockActual = v.findViewById(R.id.tvStockActual);
                tvUnidad = v.findViewById(R.id.tvUnidadMedida);
                btnActualizar = v.findViewById(R.id.btnActualizarInsumo);
                btnEliminar = v.findViewById(R.id.btnEliminarInsumo);
            }
        }
    }
}