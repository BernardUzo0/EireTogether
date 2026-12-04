package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    private EditText editEmail;
    private EditText editPassword;
    private EditText editConfirmPassword;

    private Button btnCreateAccount;
    private Button btnBackToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // initialise firebase authentication
        mAuth = FirebaseAuth.getInstance();

        // connect the xml elements
        editEmail = findViewById(R.id.editRegisterEmail);
        editPassword = findViewById(R.id.editRegisterPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);

        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);

        // create a new account
        btnCreateAccount.setOnClickListener(v -> registerUser());

        // return to the login screen
        btnBackToLogin.setOnClickListener(v -> finish());
    }

    private void registerUser() {

        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString();
        String confirmPassword =
                editConfirmPassword.getText().toString();

        // check the email
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("Enter a valid email address");
            editEmail.requestFocus();
            return;
        }

        // check the password length
        if (password.length() < 6) {
            editPassword.setError("Minimum 6 characters required");
            editPassword.requestFocus();
            return;
        }

        // check that both passwords match
        if (!password.equals(confirmPassword)) {
            editConfirmPassword.setError("Passwords do not match");
            editConfirmPassword.requestFocus();
            return;
        }

        btnCreateAccount.setEnabled(false);
        btnBackToLogin.setEnabled(false);

        // register the user with firebase
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    btnCreateAccount.setEnabled(true);
                    btnBackToLogin.setEnabled(true);

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Account created successfully",
                                Toast.LENGTH_SHORT
                        ).show();

                        // return to login to create the user profile
                        Intent intent = new Intent(
                                RegisterActivity.this,
                                LoginActivity.class
                        );

                        intent.setFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
                        );

                        startActivity(intent);
                        finish();

                    } else {

                        Toast.makeText(
                                this,
                                "Registration failed. "
                                        + "Please check your details.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
