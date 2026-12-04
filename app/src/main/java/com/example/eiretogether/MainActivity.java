package com.example.eiretogether;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity
        implements EventListFragment.OnEventSelectedListener {

    private FirebaseAuth mAuth;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // initialise firebase authentication
        mAuth = FirebaseAuth.getInstance();

        btnLogout = findViewById(R.id.btnLogout);

        // display the event list fragment
        if (savedInstanceState == null) {

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.listContainer,
                            new EventListFragment()
                    )
                    .commit();
        }

        // log the user out
        btnLogout.setOnClickListener(v -> {

            mAuth.signOut();

            Toast.makeText(
                    this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            openLoginActivity();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();

        // check that the user is logged in
        if (mAuth.getCurrentUser() == null) {
            openLoginActivity();
        }
    }

    @Override
    public void onEventSelected(Event event) {

        // display the selected event temporarily
        Toast.makeText(
                this,
                event.title,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void openLoginActivity() {

        // return to the login screen
        Intent intent = new Intent(
                MainActivity.this,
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
