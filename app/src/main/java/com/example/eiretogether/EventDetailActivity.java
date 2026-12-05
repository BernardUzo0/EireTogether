package com.example.eiretogether;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class EventDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // check that the user is logged in
        if (FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            openLoginActivity();

            return;
        }

        // retrieve the selected event id
        String eventId = getIntent()
                .getStringExtra(MainActivity.EXTRA_EVENT_ID);

        // check where the event was opened from
        boolean fromSubscriptions = getIntent()
                .getBooleanExtra("from_subscriptions", false);

        boolean fromCalendar = getIntent()
                .getBooleanExtra("from_calendar", false);

        boolean fromMap = getIntent()
                .getBooleanExtra("from_map", false);

        boolean fromNearby = getIntent()
                .getBooleanExtra("from_nearby", false);

        // return to the main activity in landscape
        if (!fromSubscriptions
                && !fromCalendar
                && !fromMap
                && !fromNearby
                && getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE) {

            Intent intent = new Intent(
                    this,
                    MainActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            intent.putExtra(
                    MainActivity.EXTRA_EVENT_ID,
                    eventId
            );

            startActivity(intent);

            finish();

            return;
        }

        // load the event details screen
        setContentView(R.layout.activity_event_detail);

        if (savedInstanceState == null) {

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(
                            R.id.detailContainer,
                            EventDetailFragment.newInstance(eventId)
                    )
                    .commit();
        }
    }

    @Override
    protected void onStart() {

        super.onStart();

        if (!isFinishing()
                && FirebaseAuth.getInstance()
                .getCurrentUser() == null) {

            openLoginActivity();
        }
    }

    private void openLoginActivity() {

        Intent intent = new Intent(
                this,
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
