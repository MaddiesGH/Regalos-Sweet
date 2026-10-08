package com.example.regalossweet;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class Pedido_Personalizado extends Activity {

    // ============================================================
    // COMPONENTES DE LA INTERFAZ
    // ============================================================

    private EditText etNombreClienteEspecial;
    private EditText etTelefonoClienteEspecial;
    private EditText etDireccionEntregaEspecial;
    private EditText etFechaEntregaEspecial;
    private EditText etHoraEntregaEspecial;

    private Spinner spCategoriaEspecial;

    private EditText etSaborPan;
    private EditText etRelleno;
    private EditText etTematica;
    private EditText etMensajeDedicatoria;

    private ImageView ivFotoReferencia;
    private Button btnCargarFoto;

    private EditText etPrecioTotalEspecial;
    private Spinner spMetodoPagoEspecial;
    private EditText etAnticipoEspecial;

    private TextView tvSaldoRestanteEspecial;

    private Button btnGuardarPedidoEspecial;

    // ============================================================
    // BASE DE DATOS
    // ============================================================

    private DatabaseHelper databaseHelper;

    // URI de la imagen seleccionada
    private String imagenReferenciaUri = "";

    // Código para seleccionar imagen
    private static final int REQUEST_IMAGEN = 100;

    // ============================================================
    // CICLO DE VIDA
    // ============================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_pedido_personalizado);

        // Inicializar BD
        databaseHelper = new DatabaseHelper(this);

        // Inicializar componentes
        inicializarVistas();

        // Configurar Spinners
        configurarSpinners();

        // Configurar fecha y hora
        configurarFecha();
        configurarHora();

        // Configurar imagen
        configurarSelectorImagen();

        // Configurar cálculo de saldo
        configurarCalculoSaldo();

        // Configurar comportamiento dinámico
        configurarCategoria();

        // Configurar botón guardar
        configurarBotonGuardar();
    }

    // ============================================================
    // INICIALIZAR VISTAS
    // ============================================================

    private void inicializarVistas() {

        // Cliente y entrega
        etNombreClienteEspecial =
                findViewById(R.id.etNombreClienteEspecial);

        etTelefonoClienteEspecial =
                findViewById(R.id.etTelefonoClienteEspecial);

        etDireccionEntregaEspecial =
                findViewById(R.id.etDireccionEntregaEspecial);

        etFechaEntregaEspecial =
                findViewById(R.id.etFechaEntregaEspecial);

        etHoraEntregaEspecial =
                findViewById(R.id.etHoraEntregaEspecial);

        // Categoría
        spCategoriaEspecial =
                findViewById(R.id.spCategoriaEspecial);

        // Personalización
        etSaborPan =
                findViewById(R.id.etSaborPan);

        etRelleno =
                findViewById(R.id.etRelleno);

        etTematica =
                findViewById(R.id.etTematica);

        etMensajeDedicatoria =
                findViewById(R.id.etMensajeDedicatoria);

        // Imagen
        ivFotoReferencia =
                findViewById(R.id.ivFotoReferencia);

        btnCargarFoto =
                findViewById(R.id.btnCargarFoto);

        // Pago
        etPrecioTotalEspecial =
                findViewById(R.id.etPrecioTotalEspecial);

        spMetodoPagoEspecial =
                findViewById(R.id.spMetodoPagoEspecial);

        etAnticipoEspecial =
                findViewById(R.id.etAnticipoEspecial);

        tvSaldoRestanteEspecial =
                findViewById(R.id.tvSaldoRestanteEspecial);

        // Guardar
        btnGuardarPedidoEspecial =
                findViewById(R.id.btnGuardarPedidoEspecial);
    }

    // ============================================================
    // SPINNERS
    // ============================================================

    private void configurarSpinners() {

        // Categorías disponibles
        String[] categorias = {
                "Pasteles",
                "Desayunos",
                "Regalos",
                "Ramos",
                "Postres",
                "Bocadillos",
                "Comida rápida"
        };

        ArrayAdapter<String> adapterCategorias =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categorias
                );

        adapterCategorias.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spCategoriaEspecial.setAdapter(
                adapterCategorias
        );

        // Métodos de pago
        String[] metodosPago = {
                "Efectivo",
                "Transferencia",
                "Tarjeta"
        };

        ArrayAdapter<String> adapterPago =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        metodosPago
                );

        adapterPago.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spMetodoPagoEspecial.setAdapter(
                adapterPago
        );
    }

    // ============================================================
    // FECHA
    // ============================================================

    private void configurarFecha() {

        etFechaEntregaEspecial.setOnClickListener(v -> {

            Calendar calendario =
                    Calendar.getInstance();

            int anio =
                    calendario.get(Calendar.YEAR);

            int mes =
                    calendario.get(Calendar.MONTH);

            int dia =
                    calendario.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog dialog =
                    new DatePickerDialog(
                            Pedido_Personalizado.this,
                            (view, year, month, dayOfMonth) -> {

                                String fecha =
                                        String.format(
                                                Locale.getDefault(),
                                                "%04d-%02d-%02d",
                                                year,
                                                month + 1,
                                                dayOfMonth
                                        );

                                etFechaEntregaEspecial
                                        .setText(fecha);
                            },
                            anio,
                            mes,
                            dia
                    );

            dialog.show();
        });
    }

    // ============================================================
    // HORA
    // ============================================================

    private void configurarHora() {

        etHoraEntregaEspecial.setOnClickListener(v -> {

            Calendar calendario =
                    Calendar.getInstance();

            int hora =
                    calendario.get(Calendar.HOUR_OF_DAY);

            int minuto =
                    calendario.get(Calendar.MINUTE);

            TimePickerDialog dialog =
                    new TimePickerDialog(
                            Pedido_Personalizado.this,
                            (view, hourOfDay, minute) -> {

                                String horaSeleccionada =
                                        String.format(
                                                Locale.getDefault(),
                                                "%02d:%02d",
                                                hourOfDay,
                                                minute
                                        );

                                etHoraEntregaEspecial
                                        .setText(horaSeleccionada);
                            },
                            hora,
                            minuto,
                            true
                    );

            dialog.show();
        });
    }

    // ============================================================
    // SELECTOR DE IMAGEN
    // ============================================================

    private void configurarSelectorImagen() {

        btnCargarFoto.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            Intent.ACTION_OPEN_DOCUMENT
                    );

            intent.setType("image/*");

            intent.addCategory(
                    Intent.CATEGORY_OPENABLE
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            );

            startActivityForResult(
                    intent,
                    REQUEST_IMAGEN
            );
        });
    }

    // ============================================================
    // RESULTADO DE SELECCIÓN DE IMAGEN
    // ============================================================

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (
                requestCode == REQUEST_IMAGEN &&
                        resultCode == RESULT_OK &&
                        data != null
        ) {

            Uri uri = data.getData();

            if (uri != null) {

                imagenReferenciaUri =
                        uri.toString();

                // Mostrar imagen
                ivFotoReferencia.setImageURI(uri);

                try {

                    getContentResolver()
                            .takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            );

                } catch (Exception e) {

                    e.printStackTrace();
                }

                Toast.makeText(
                        this,
                        "Imagen seleccionada correctamente",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // ============================================================
    // CÁLCULO DEL SALDO
    // ============================================================

    private void configurarCalculoSaldo() {

        etPrecioTotalEspecial.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        calcularSaldo();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );

        etAnticipoEspecial.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        calcularSaldo();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );
    }

    // ============================================================
    // CALCULAR SALDO
    // ============================================================

    private void calcularSaldo() {

        double total = obtenerNumero(
                etPrecioTotalEspecial
        );

        double anticipo = obtenerNumero(
                etAnticipoEspecial
        );

        double saldo =
                total - anticipo;

        if (saldo < 0) {
            saldo = 0;
        }

        tvSaldoRestanteEspecial.setText(
                String.format(
                        Locale.getDefault(),
                        "$%.2f",
                        saldo
                )
        );
    }

    // ============================================================
    // OBTENER NÚMERO DE EDITTEXT
    // ============================================================

    private double obtenerNumero(
            EditText editText
    ) {

        String texto =
                editText.getText()
                        .toString()
                        .trim();

        if (texto.isEmpty()) {
            return 0.0;
        }

        try {

            return Double.parseDouble(texto);

        } catch (NumberFormatException e) {

            return 0.0;
        }
    }

    // ============================================================
    // COMPORTAMIENTO DINÁMICO
    // ============================================================

    private void configurarCategoria() {

        spCategoriaEspecial.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        String categoria =
                                parent
                                        .getItemAtPosition(position)
                                        .toString();

                        actualizarCamposCategoria(
                                categoria
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent
                    ) {
                    }
                }
        );
    }

    // ============================================================
    // ACTUALIZAR CAMPOS SEGÚN CATEGORÍA
    // ============================================================

    private void actualizarCamposCategoria(
            String categoria
    ) {

        if (categoria.equals("Pasteles")) {

            etSaborPan.setHint(
                    "Sabor de Pan / Base (ej: Vainilla, Chocolate, Red Velvet)"
            );

            etRelleno.setHint(
                    "Relleno / Contenido (ej: Nutella con Fresa, Chocolates)"
            );

            etTematica.setHint(
                    "Tema / Tamaño / Porciones"
            );

        } else if (categoria.equals("Desayunos")) {

            etSaborPan.setHint(
                    "Tipo de desayuno / platillo"
            );

            etRelleno.setHint(
                    "Complementos o contenido"
            );

            etTematica.setHint(
                    "Tema / Presentación"
            );

        } else if (categoria.equals("Regalos")) {

            etSaborPan.setHint(
                    "Tipo de regalo"
            );

            etRelleno.setHint(
                    "Contenido del regalo"
            );

            etTematica.setHint(
                    "Temática / Color / Estilo"
            );

        } else if (categoria.equals("Ramos")) {

            etSaborPan.setHint(
                    "Tipo de flores"
            );

            etRelleno.setHint(
                    "Cantidad / Combinación"
            );

            etTematica.setHint(
                    "Color / Estilo del ramo"
            );

        } else {

            etSaborPan.setHint(
                    "Sabor de Pan / Base"
            );

            etRelleno.setHint(
                    "Relleno / Contenido"
            );

            etTematica.setHint(
                    "Tema / Tamaño / Características"
            );
        }
    }

    // ============================================================
    // BOTÓN GUARDAR
    // ============================================================

    private void configurarBotonGuardar() {

        btnGuardarPedidoEspecial.setOnClickListener(
                v -> guardarPedido()
        );
    }

    // ============================================================
    // GUARDAR PEDIDO
    // ============================================================

    private void guardarPedido() {

        // --------------------------------------------------------
        // OBTENER DATOS
        // --------------------------------------------------------

        String cliente =
                etNombreClienteEspecial
                        .getText()
                        .toString()
                        .trim();

        String telefono =
                etTelefonoClienteEspecial
                        .getText()
                        .toString()
                        .trim();

        String direccion =
                etDireccionEntregaEspecial
                        .getText()
                        .toString()
                        .trim();

        String fecha =
                etFechaEntregaEspecial
                        .getText()
                        .toString()
                        .trim();

        String hora =
                etHoraEntregaEspecial
                        .getText()
                        .toString()
                        .trim();

        String categoria =
                spCategoriaEspecial
                        .getSelectedItem()
                        .toString();

        String sabor =
                etSaborPan
                        .getText()
                        .toString()
                        .trim();

        String relleno =
                etRelleno
                        .getText()
                        .toString()
                        .trim();

        String tematica =
                etTematica
                        .getText()
                        .toString()
                        .trim();

        String mensaje =
                etMensajeDedicatoria
                        .getText()
                        .toString()
                        .trim();

        String metodoPago =
                spMetodoPagoEspecial
                        .getSelectedItem()
                        .toString();

        double total =
                obtenerNumero(
                        etPrecioTotalEspecial
                );

        double anticipo =
                obtenerNumero(
                        etAnticipoEspecial
                );

        double saldo =
                total - anticipo;

        // --------------------------------------------------------
        // VALIDACIONES
        // --------------------------------------------------------

        if (cliente.isEmpty()) {

            etNombreClienteEspecial.setError(
                    "Ingrese el nombre del cliente"
            );

            etNombreClienteEspecial.requestFocus();

            return;
        }

        if (fecha.isEmpty()) {

            etFechaEntregaEspecial.setError(
                    "Seleccione una fecha"
            );

            etFechaEntregaEspecial.requestFocus();

            return;
        }

        if (hora.isEmpty()) {

            etHoraEntregaEspecial.setError(
                    "Seleccione una hora"
            );

            etHoraEntregaEspecial.requestFocus();

            return;
        }

        if (total <= 0) {

            etPrecioTotalEspecial.setError(
                    "Ingrese un precio válido"
            );

            etPrecioTotalEspecial.requestFocus();

            return;
        }

        if (anticipo < 0) {

            etAnticipoEspecial.setError(
                    "El anticipo no puede ser negativo"
            );

            etAnticipoEspecial.requestFocus();

            return;
        }

        if (anticipo > total) {

            etAnticipoEspecial.setError(
                    "El anticipo no puede superar el total"
            );

            etAnticipoEspecial.requestFocus();

            return;
        }

        // --------------------------------------------------------
        // INSERTAR EN SQLITE
        // --------------------------------------------------------

        SQLiteDatabase db =
                databaseHelper.getWritableDatabase();

        ContentValues values =
                new ContentValues();

        values.put(
                DatabaseHelper.COL_PED_CLIENTE,
                cliente
        );

        values.put(
                DatabaseHelper.COL_PED_TELEFONO,
                telefono
        );

        values.put(
                DatabaseHelper.COL_PED_DIRECCION,
                direccion
        );

        values.put(
                DatabaseHelper.COL_PED_FECHA,
                fecha
        );

        values.put(
                DatabaseHelper.COL_PED_HORA,
                hora
        );

        values.put(
                DatabaseHelper.COL_PED_CATEGORIA,
                categoria
        );

        values.put(
                DatabaseHelper.COL_PED_SABOR_PAN,
                sabor
        );

        values.put(
                DatabaseHelper.COL_PED_RELLENO,
                relleno
        );

        values.put(
                DatabaseHelper.COL_PED_TEMATICA,
                tematica
        );

        values.put(
                DatabaseHelper.COL_PED_MENSAJE,
                mensaje
        );

        values.put(
                DatabaseHelper.COL_PED_IMAGEN_REF,
                imagenReferenciaUri
        );

        values.put(
                DatabaseHelper.COL_PED_TOTAL,
                total
        );

        values.put(
                DatabaseHelper.COL_PED_ANTICIPO,
                anticipo
        );

        values.put(
                DatabaseHelper.COL_PED_SALDO,
                saldo
        );

        values.put(
                DatabaseHelper.COL_PED_METODO_PAGO,
                metodoPago
        );

        values.put(
                DatabaseHelper.COL_PED_ESTADO,
                "Activo"
        );

        long resultado =
                db.insert(
                        DatabaseHelper.TABLE_PEDIDOS,
                        null,
                        values
                );

        // --------------------------------------------------------
        // RESULTADO
        // --------------------------------------------------------

        if (resultado != -1) {

            Toast.makeText(
                    this,
                    "Pedido especial guardado correctamente",
                    Toast.LENGTH_LONG
            ).show();

            limpiarFormulario();

        } else {

            Toast.makeText(
                    this,
                    "Error al guardar el pedido",
                    Toast.LENGTH_LONG
            ).show();
        }

        db.close();
    }

    // ============================================================
    // LIMPIAR FORMULARIO
    // ============================================================

    private void limpiarFormulario() {

        etNombreClienteEspecial.setText("");
        etTelefonoClienteEspecial.setText("");
        etDireccionEntregaEspecial.setText("");
        etFechaEntregaEspecial.setText("");
        etHoraEntregaEspecial.setText("");

        etSaborPan.setText("");
        etRelleno.setText("");
        etTematica.setText("");
        etMensajeDedicatoria.setText("");

        etPrecioTotalEspecial.setText("");
        etAnticipoEspecial.setText("");

        ivFotoReferencia.setImageResource(
                android.R.drawable.ic_menu_camera
        );

        imagenReferenciaUri = "";

        tvSaldoRestanteEspecial.setText(
                "$0.00"
        );
    }
}