package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnRegister = findViewById(R.id.btnRegister);

        // temporarily open the main activity
        btnLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    MainActivity.class
            );

            startActivity(intent);
        });

        // registration will be connected to firebase
        btnRegister.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Registration coming soon",
                        Toast.LENGTH_SHORT
                ).show());
    }
}
