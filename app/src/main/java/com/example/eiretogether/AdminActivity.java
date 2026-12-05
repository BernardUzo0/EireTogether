package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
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

public class AdminActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private DatabaseReference database;

    private TextView txtAdminEmail;
    private Button btnViewEvents;
    private Button btnAdminLogout;
    private Button btnAddEvent;
    private Button btnManageSurveys;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        // initialise firebase
        mAuth = FirebaseAuth.getInstance();

        database = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference();

        // connect the xml elements
        txtAdminEmail = findViewById(R.id.txtAdminEmail);
        btnViewEvents = findViewById(R.id.btnViewEvents);
        btnAdminLogout = findViewById(R.id.btnAdminLogout);
        btnAddEvent = findViewById(R.id.btnAddEvent);
        btnManageSurveys = findViewById(R.id.btnManageSurveys);

        // disable buttons until the role is verified
        btnAddEvent.setEnabled(false);
        btnViewEvents.setEnabled(false);
        btnManageSurveys.setEnabled(false);

        // open the add event screen
        btnAddEvent.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AdminActivity.this,
                    AddEventActivity.class
            );

            startActivity(intent);
        });

        // open the community events screen
        btnViewEvents.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AdminActivity.this,
                    MainActivity.class
            );

            startActivity(intent);
        });

        // open the administrator survey screen
        btnManageSurveys.setOnClickListener(v -> {

            Intent intent = new Intent(
                    AdminActivity.this,
                    SurveyActivity.class
            );

            intent.putExtra("admin_mode", true);

            startActivity(intent);
        });

        // log the administrator out
        btnAdminLogout.setOnClickListener(v -> logout());
    }

    @Override
    protected void onStart() {
        super.onStart();

        checkAdmin();
    }

    private void checkAdmin() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        btnViewEvents.setEnabled(false);

        btnAddEvent.setEnabled(false);

        btnManageSurveys.setEnabled(false);

        // check that the user is logged in
        if (currentUser == null) {

            logout();

            return;
        }

        // retrieve the user's role
        database.child("users")
                .child(currentUser.getUid())
                .child("role")
                .addListenerForSingleValueEvent(
                        new ValueEventListener() {

                            @Override
                            public void onDataChange(
                                    @NonNull DataSnapshot snapshot) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                String role =
                                        snapshot.getValue(String.class);

                                // check administrator permissions
                                if ("admin".equals(role)) {

                                    txtAdminEmail.setText(
                                            "Welcome, "
                                                    + currentUser.getEmail()
                                    );

                                    btnViewEvents.setEnabled(true);

                                    btnAddEvent.setEnabled(true);

                                    btnManageSurveys.setEnabled(true);

                                } else {

                                    Toast.makeText(
                                            AdminActivity.this,
                                            "Access denied",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    logout();
                                }
                            }

                            @Override
                            public void onCancelled(
                                    @NonNull DatabaseError error) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                Toast.makeText(
                                        AdminActivity.this,
                                        "Unable to verify administrator",
                                        Toast.LENGTH_LONG
                                ).show();

                                logout();
                            }
                        });
    }

    private void logout() {

        // end the firebase session
        mAuth.signOut();

        Intent intent = new Intent(
                AdminActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }
}
