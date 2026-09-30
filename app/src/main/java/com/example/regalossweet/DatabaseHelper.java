package com.example.regalossweet;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "negocio_pedidos.db";
    private static final int DATABASE_VERSION = 1;

    // TABLA PRODUCTOS
    public static final String TABLE_PRODUCTOS = "Productos";
    public static final String COL_PROD_ID = "id_producto";
    public static final String COL_PROD_NOMBRE = "nombre";
    public static final String COL_PROD_CATEGORIA = "categoria";
    public static final String COL_PROD_PRECIO = "precio_estandar";
    public static final String COL_PROD_IMAGEN = "imagen_uri";

    // TABLA INSUMOS
    public static final String TABLE_INSUMOS = "Insumos";
    public static final String COL_INS_ID = "id_insumo";
    public static final String COL_INS_NOMBRE = "nombre";
    public static final String COL_INS_TIPO = "tipo";
    public static final String COL_INS_UNIDAD = "unidad_medida";
    public static final String COL_INS_STOCK_ACTUAL = "stock_actual";
    public static final String COL_INS_STOCK_MINIMO = "stock_minimo";

    // TABLA RECETA_INSUMOS
    public static final String TABLE_RECETA_INSUMOS = "Receta_Insumos";
    public static final String COL_REC_ID = "id_receta";
    public static final String COL_REC_PROD_ID = "id_producto";
    public static final String COL_REC_INS_ID = "id_insumo";
    public static final String COL_REC_CANTIDAD = "cantidad_requerida";

    // TABLA PEDIDOS
    public static final String TABLE_PEDIDOS = "Pedidos";
    public static final String COL_PED_ID = "id_pedido";
    public static final String COL_PED_CLIENTE = "cliente_nombre";
    public static final String COL_PED_TELEFONO = "cliente_telefono";
    public static final String COL_PED_DIRECCION = "direccion_entrega";
    public static final String COL_PED_FECHA = "fecha_entrega";
    public static final String COL_PED_HORA = "hora_entrega";
    public static final String COL_PED_CATEGORIA = "categoria_pedido";
    public static final String COL_PED_SABOR_PAN = "sabor_pan";
    public static final String COL_PED_RELLENO = "relleno";
    public static final String COL_PED_TEMATICA = "tematica";
    public static final String COL_PED_MENSAJE = "mensaje_dedicatoria";
    public static final String COL_PED_IMAGEN_REF = "imagen_referencia_uri";
    public static final String COL_PED_TOTAL = "total";
    public static final String COL_PED_ANTICIPO = "anticipo";
    public static final String COL_PED_SALDO = "saldo_pendiente";
    public static final String COL_PED_METODO_PAGO = "metodo_pago";
    public static final String COL_PED_ESTADO = "estado";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Habilitar el soporte de claves foráneas en SQLite
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // CREACIÓN DE TABLA PRODUCTOS
        String CREATE_TABLE_PRODUCTOS = "CREATE TABLE " + TABLE_PRODUCTOS + " ("
                + COL_PROD_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PROD_NOMBRE + " TEXT NOT NULL, "
                + COL_PROD_CATEGORIA + " TEXT NOT NULL, "
                + COL_PROD_PRECIO + " REAL NOT NULL, "
                + COL_PROD_IMAGEN + " TEXT);";

        // CREACIÓN DE TABLA INSUMOS
        String CREATE_TABLE_INSUMOS = "CREATE TABLE " + TABLE_INSUMOS + " ("
                + COL_INS_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_INS_NOMBRE + " TEXT NOT NULL, "
                + COL_INS_TIPO + " TEXT NOT NULL, "
                + COL_INS_UNIDAD + " TEXT NOT NULL, "
                + COL_INS_STOCK_ACTUAL + " REAL NOT NULL DEFAULT 0.0, "
                + COL_INS_STOCK_MINIMO + " REAL NOT NULL DEFAULT 0.0);";

        // CREACIÓN DE TABLA RECETA_INSUMOS
        String CREATE_TABLE_RECETA = "CREATE TABLE " + TABLE_RECETA_INSUMOS + " ("
                + COL_REC_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_REC_PROD_ID + " INTEGER NOT NULL, "
                + COL_REC_INS_ID + " INTEGER NOT NULL, "
                + COL_REC_CANTIDAD + " REAL NOT NULL, "
                + "FOREIGN KEY (" + COL_REC_PROD_ID + ") REFERENCES " + TABLE_PRODUCTOS + "(" + COL_PROD_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY (" + COL_REC_INS_ID + ") REFERENCES " + TABLE_INSUMOS + "(" + COL_INS_ID + ") ON DELETE CASCADE);";

        // CREACIÓN DE TABLA PEDIDOS
        String CREATE_TABLE_PEDIDOS = "CREATE TABLE " + TABLE_PEDIDOS + " ("
                + COL_PED_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PED_CLIENTE + " TEXT NOT NULL, "
                + COL_PED_TELEFONO + " TEXT, "
                + COL_PED_DIRECCION + " TEXT, "
                + COL_PED_FECHA + " TEXT NOT NULL, "
                + COL_PED_HORA + " TEXT NOT NULL, "
                + COL_PED_CATEGORIA + " TEXT NOT NULL, "
                + COL_PED_SABOR_PAN + " TEXT, "
                + COL_PED_RELLENO + " TEXT, "
                + COL_PED_TEMATICA + " TEXT, "
                + COL_PED_MENSAJE + " TEXT, "
                + COL_PED_IMAGEN_REF + " TEXT, "
                + COL_PED_TOTAL + " REAL NOT NULL, "
                + COL_PED_ANTICIPO + " REAL NOT NULL DEFAULT 0.0, "
                + COL_PED_SALDO + " REAL NOT NULL, "
                + COL_PED_METODO_PAGO + " TEXT NOT NULL, "
                + COL_PED_ESTADO + " TEXT NOT NULL DEFAULT 'Activo');";

        // EJECUTAR DDL
        db.execSQL(CREATE_TABLE_PRODUCTOS);
        db.execSQL(CREATE_TABLE_INSUMOS);
        db.execSQL(CREATE_TABLE_RECETA);
        db.execSQL(CREATE_TABLE_PEDIDOS);

        // PRECARGA INICIAL DE DATOS
        precargarDatosBase(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_RECETA_INSUMOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PEDIDOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_INSUMOS);
        onCreate(db);
    }

    // PRECARGA DE CATEGORÍAS E INSUMOS BASE [BD-02]
    private void precargarDatosBase(SQLiteDatabase db) {
        // 1. Precargar Insumos iniciales de ejemplo
        insertarInsumoBase(db, "Harina de Trigo", "Ingrediente", "kg", 10.0, 3.0);
        insertarInsumoBase(db, "Azúcar Glass", "Ingrediente", "kg", 5.0, 1.5);
        insertarInsumoBase(db, "Cacao en Polvo", "Ingrediente", "kg", 2.0, 0.5);
        insertarInsumoBase(db, "Caja de Pastel 30x30", "Empaque", "piezas", 25.0, 5.0);
        insertarInsumoBase(db, "Vaso para Frappé 16oz", "Empaque", "piezas", 50.0, 10.0);

        // 2. Precargar Productos de ejemplo para las 7 categorías
        insertarProductoBase(db, "Hamburguesa Clásica", "Comida rápida", 85.0);
        insertarProductoBase(db, "Frappé de Oreo", "Postres", 55.0);
        insertarProductoBase(db, "Pastel de Chocolate", "Pasteles", 350.0);
        insertarProductoBase(db, "Desayuno Sorpresa Waffles", "Desayunos", 280.0);
        insertarProductoBase(db, "Caja Sorpresa Peluche", "Regalos", 200.0);
        insertarProductoBase(db, "Ramo de 12 Rosas", "Ramos", 320.0);
        insertarProductoBase(db, "Charola de Bocadillos (20 pzas)", "Bocadillos", 250.0);
    }

    private void insertarInsumoBase(SQLiteDatabase db, String nombre, String tipo, String unidad, double actual, double minimo) {
        ContentValues values = new ContentValues();
        values.put(COL_INS_NOMBRE, nombre);
        values.put(COL_INS_TIPO, tipo);
        values.put(COL_INS_UNIDAD, unidad);
        values.put(COL_INS_STOCK_ACTUAL, actual);
        values.put(COL_INS_STOCK_MINIMO, minimo);
        db.insert(TABLE_INSUMOS, null, values);
    }

    private void insertarProductoBase(SQLiteDatabase db, String nombre, String categoria, double precio) {
        ContentValues values = new ContentValues();
        values.put(COL_PROD_NOMBRE, nombre);
        values.put(COL_PROD_CATEGORIA, categoria);
        values.put(COL_PROD_PRECIO, precio);
        values.put(COL_PROD_IMAGEN, "");
        db.insert(TABLE_PRODUCTOS, null, values);
    }
}