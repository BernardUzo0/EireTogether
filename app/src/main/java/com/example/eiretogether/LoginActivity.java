package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference database;

    private EditText editEmail;
    private EditText editPassword;

    private Button btnLogin;
    private Button btnRegister;

    private boolean checkingRole = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // initialise firebase
        mAuth = FirebaseAuth.getInstance();

        database = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference();

        // connect the xml elements
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);

        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        // log in using firebase
        btnLogin.setOnClickListener(v -> loginUser());

        // open the registration activity
        btnRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onStart() {
        super.onStart();

        // check for an existing session
        if (mAuth.getCurrentUser() != null) {
            checkUserRole();
        }
    }

    private void loginUser() {

        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString();

        // validate the email
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("Enter a valid email address");
            editEmail.requestFocus();
            return;
        }

        // validate the password
        if (password.isEmpty()) {
            editPassword.setError("Enter your password");
            editPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);
        btnRegister.setEnabled(false);

        // authenticate the user
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        checkUserRole();

                    } else {

                        btnLogin.setEnabled(true);
                        btnRegister.setEnabled(true);

                        Toast.makeText(
                                this,
                                "Login failed. Check your details.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void checkUserRole() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null || checkingRole) {
            return;
        }

        checkingRole = true;

        btnLogin.setEnabled(false);
        btnRegister.setEnabled(false);

        String uid = currentUser.getUid();

        // locate the user's database profile
        DatabaseReference userReference =
                database.child("users").child(uid);

        userReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        // create a profile for a new user
                        if (!snapshot.exists()) {

                            User user = new User(
                                    currentUser.getEmail(),
                                    "user"
                            );

                            userReference.setValue(user)
                                    .addOnCompleteListener(
                                            LoginActivity.this, task -> {

                                                if (task.isSuccessful()) {

                                                    openDashboard("user");

                                                } else {

                                                    loginError(
                                                            "Unable to create user profile"
                                                    );
                                                }
                                            });

                        } else {

                            // retrieve the existing role
                            String role = snapshot.child("role")
                                    .getValue(String.class);

                            openDashboard(role);
                        }
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        loginError("Database error: " + error.getMessage());
                    }
                });
    }

    private void openDashboard(String role) {

        Intent intent;

        // select the correct dashboard
        if ("admin".equals(role)) {

            intent = new Intent(
                    LoginActivity.this,
                    AdminActivity.class
            );

        } else if ("user".equals(role)) {

            intent = new Intent(
                    LoginActivity.this,
                    MainActivity.class
            );

        } else {

            loginError("Invalid user role");
            return;
        }

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void loginError(String message) {

        // reset the login session
        mAuth.signOut();

        checkingRole = false;

        btnLogin.setEnabled(true);
        btnRegister.setEnabled(true);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
