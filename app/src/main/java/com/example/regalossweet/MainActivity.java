package com.example.regalossweet;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categorias);

        // -------------------------------------------------------------------------------------- //
        /*
        /////////////////////////////////////////////////////////////////////////////////
        ///// ESTO LO USE PARA VER QUE SI FUNCIONARA MI PARTE : DE GADDIEL EMMANUEL /////
        /////////////////////////////////////////////////////////////////////////////////

        // En MainActivity.java, dentro de onCreate:
        Button btnIrPedidoRapido = findViewById(R.id.btnIrPedidoRapido); // si no existe, crea uno
        btnIrPedidoRapido.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, Pedido_Rapido.class));
        });
        */
        // -------------------------------------------------------------------------------------- //

    }
}