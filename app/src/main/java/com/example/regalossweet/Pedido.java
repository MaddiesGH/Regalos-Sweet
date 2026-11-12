package com.example.regalossweet;

public class Pedido {
    private int idPedido;
    private String cliente;
    private String telefono;
    private String direccion;
    private String fecha;
    private String hora;
    private String categoria;

    // Atributos específicos para Pasteles / Personalizados guardados en la tabla Pedidos
    private String saborPan;
    private String relleno;
    private String tematica;
    private String mensajeDedicatoria;
    private String imagenReferenciaUri;

    // Campos financieros y de estado
    private double total;
    private double anticipo;
    private double saldo;
    private String metodoPago;
    private String estado;

    // Constructor completo (por si lo usas al crear el objeto desde el cursor de la BD)
    public Pedido(int idPedido, String cliente, String telefono, String direccion,
                  String fecha, String hora, String categoria, String saborPan,
                  String relleno, String tematica, String mensajeDedicatoria,
                  String imagenReferenciaUri, double total, double anticipo,
                  double saldo, String metodoPago, String estado) {
        this.idPedido = idPedido;
        this.cliente = cliente;
        this.telefono = telefono;
        this.direccion = direccion;
        this.fecha = fecha;
        this.hora = hora;
        this.categoria = categoria;
        this.saborPan = saborPan;
        this.relleno = relleno;
        this.tematica = tematica;
        this.mensajeDedicatoria = mensajeDedicatoria;
        this.imagenReferenciaUri = imagenReferenciaUri;
        this.total = total;
        this.anticipo = anticipo;
        this.saldo = saldo;
        this.metodoPago = metodoPago;
        this.estado = estado;
    }

    // Constructor alternativo (por si en tu DatabaseHelper usabas el constructor sin los campos de pastel)
    public Pedido(int idPedido, String cliente, String telefono, String direccion,
                  String fecha, String hora, String categoria, double total,
                  double anticipo, double saldo, String metodoPago, String estado) {
        this.idPedido = idPedido;
        this.cliente = cliente;
        this.telefono = telefono;
        this.direccion = direccion;
        this.fecha = fecha;
        this.hora = hora;
        this.categoria = categoria;
        this.total = total;
        this.anticipo = anticipo;
        this.saldo = saldo;
        this.metodoPago = metodoPago;
        this.estado = estado;
    }

    // --- GETTERS GENERALES ---
    public int getId() { return idPedido; }
    public String getCliente() { return cliente; }
    public String getTelefono() { return telefono; }
    public String getDireccion() { return direccion; }
    public String getFecha() { return fecha; }
    public String getHora() { return hora; }
    public String getCategoria() { return categoria; }

    // --- GETTERS ESPECÍFICOS DE PASTELES / PERSONALIZADOS ---
    public String getSaborPan() { return saborPan; }
    public String getRelleno() { return relleno; }
    public String getTematica() { return tematica; }
    public String getMensajeDedicatoria() { return mensajeDedicatoria; }
    public String getImagenReferenciaUri() { return imagenReferenciaUri; }

    // --- GETTERS FINANCIEROS Y DE ESTADO ---
    public double getTotal() { return total; }
    public double getAnticipo() { return anticipo; }
    public double getSaldo() { return saldo; }
    public String getMetodoPago() { return metodoPago; }
    public String getEstado() { return estado; }

    // --- SETTERS ---
    public void setEstado(String estado) { this.estado = estado; }
}