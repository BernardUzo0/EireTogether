package com.example.eiretogether;

import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.function.Consumer;

public class SurveyActivity extends AppCompatActivity {

    private DatabaseReference database;

    private String userId;
    private String eventId;

    private boolean adminMode;
    private boolean adminVerified = false;

    private int requestNumber = 0;

    private Spinner spinnerEvents;

    private TextView txtHeading;
    private TextView txtInstructions;
    private TextView txtStatus;
    private TextView txtResponses;

    private LinearLayout surveyForm;

    private Button btnSave;

    private final TextView[] questionLabels =
            new TextView[3];

    private final EditText[] inputFields =
            new EditText[3];

    private final ArrayList<String> eventIds =
            new ArrayList<>();

    private final ArrayList<String> eventTitles =
            new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_survey);

        // check that the user is logged in
        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        userId = user.getUid();

        // connect to firebase
        database = FirebaseDatabase.getInstance(
                getString(R.string.database_url)
        ).getReference();

        // retrieve the activity mode and event id
        adminMode = getIntent()
                .getBooleanExtra("admin_mode", false);

        eventId = getIntent()
                .getStringExtra(MainActivity.EXTRA_EVENT_ID);

        // connect the layout components
        spinnerEvents = findViewById(R.id.spinnerSurveyEvents);

        txtHeading = findViewById(R.id.txtSurveyHeading);

        txtInstructions = findViewById(
                R.id.txtSurveyInstructions
        );

        txtStatus = findViewById(R.id.txtSurveyStatus);

        txtResponses = findViewById(R.id.txtSurveyResponses);

        surveyForm = findViewById(R.id.surveyForm);

        btnSave = findViewById(R.id.btnSaveSurvey);

        Button btnRefresh = findViewById(
                R.id.btnRefreshSurvey
        );

        Button btnBack = findViewById(
                R.id.btnSurveyBack
        );

        // create the three survey input fields
        createForm();

        btnSave.setOnClickListener(v -> saveSurvey());

        btnBack.setOnClickListener(v -> finish());

        btnRefresh.setOnClickListener(v -> {

            if (adminMode && !adminVerified) {
                checkAdmin();
            } else if (adminMode && eventId == null) {
                loadEvents();
            } else {
                loadSurvey();
            }
        });

        // display the correct perspective
        if (adminMode) {

            txtHeading.setText("Manage Surveys");

            txtInstructions.setText(
                    "Select an event and create a feedback survey"
            );

            btnSave.setText("Publish Survey");

            checkAdmin();

        } else {

            txtHeading.setText("Event Feedback");

            txtInstructions.setText(
                    "Answer the questions below to provide feedback"
            );

            btnSave.setText("Submit Feedback");

            loadSurvey();
        }
    }

    private void createForm() {

        // create three labels and input fields
        for (int i = 0; i < 3; i++) {

            TextView label = new TextView(this);

            label.setTextSize(16);

            label.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.text_colour
                    )
            );

            label.setText("Question " + (i + 1));

            surveyForm.addView(label);

            EditText input = new EditText(this);

            input.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    )
            );

            input.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.text_colour
                    )
            );

            input.setInputType(
                    InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                            | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            );

            input.setMinLines(2);

            input.setFilters(
                    new InputFilter[]{
                            new InputFilter.LengthFilter(
                                    adminMode ? 200 : 500
                            )
                    }
            );

            input.setHint(
                    adminMode
                            ? "Enter survey question"
                            : "Enter your answer"
            );

            surveyForm.addView(input);

            questionLabels[i] = label;

            inputFields[i] = input;
        }
    }

    private boolean isActiveUser() {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        return !isFinishing()
                && !isDestroyed()
                && user != null
                && userId.equals(user.getUid());
    }

    @Override
    protected void onStart() {

        super.onStart();

        if (userId != null && !isActiveUser()) {
            finish();
        }
    }

    // retrieve firebase data using a single value listener
    private void readData(
            DatabaseReference reference,
            int request,
            Consumer<DataSnapshot> callback) {

        reference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        if (isActiveUser()
                                && request == requestNumber) {

                            callback.accept(snapshot);
                        }
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        if (isActiveUser()
                                && request == requestNumber) {

                            txtStatus.setText(
                                    "Unable to load data: "
                                            + error.getMessage()
                            );

                            btnSave.setEnabled(false);
                        }
                    }
                }
        );
    }

    private void checkAdmin() {

        int request = ++requestNumber;

        btnSave.setEnabled(false);

        // verify the administrator role
        readData(
                database.child("users")
                        .child(userId)
                        .child("role"),

                request,

                snapshot -> {

                    String role =
                            snapshot.getValue(String.class);

                    if (!"admin".equals(role)) {

                        Toast.makeText(
                                this,
                                "Administrator access required",
                                Toast.LENGTH_SHORT
                        ).show();

                        finish();

                        return;
                    }

                    adminVerified = true;

                    spinnerEvents.setVisibility(View.VISIBLE);

                    loadEvents();
                }
        );
    }

    private void loadEvents() {

        int request = ++requestNumber;

        txtStatus.setText("Loading events...");

        btnSave.setEnabled(false);

        surveyForm.setVisibility(View.GONE);

        // retrieve all available events
        readData(
                database.child("events"),

                request,

                snapshot -> {

                    eventIds.clear();
                    eventTitles.clear();

                    for (DataSnapshot event :
                            snapshot.getChildren()) {

                        String id = event.getKey();

                        String title = event.child("title")
                                .getValue(String.class);

                        if (id != null && title != null) {

                            eventIds.add(id);

                            eventTitles.add(title);
                        }
                    }

                    if (eventIds.isEmpty()) {

                        eventId = null;

                        txtStatus.setText(
                                "No events available"
                        );

                        return;
                    }

                    ArrayAdapter<String> adapter =
                            new ArrayAdapter<>(
                                    this,
                                    android.R.layout.simple_spinner_item,
                                    eventTitles
                            );

                    adapter.setDropDownViewResource(
                            android.R.layout.simple_spinner_dropdown_item
                    );

                    spinnerEvents.setAdapter(adapter);

                    // load the survey for the selected event
                    spinnerEvents.setOnItemSelectedListener(
                            new AdapterView.OnItemSelectedListener() {

                                @Override
                                public void onItemSelected(
                                        AdapterView<?> parent,
                                        View view,
                                        int position,
                                        long id) {

                                    if (position >= 0
                                            && position < eventIds.size()) {

                                        eventId =
                                                eventIds.get(position);

                                        loadSurvey();
                                    }
                                }

                                @Override
                                public void onNothingSelected(
                                        AdapterView<?> parent) {
                                }
                            }
                    );
                }
        );
    }

    private void loadSurvey() {

        int request = ++requestNumber;

        btnSave.setEnabled(false);

        surveyForm.setVisibility(View.GONE);

        txtResponses.setVisibility(View.GONE);

        txtResponses.setText("");

        if (eventId == null) {

            txtStatus.setText("Select an event");

            return;
        }

        if (adminMode && !adminVerified) {
            return;
        }

        String selectedEvent = eventId;

        txtStatus.setText("Loading survey...");

        // retrieve the survey for the selected event
        readData(
                database.child("surveys")
                        .child(selectedEvent),

                request,

                snapshot -> {

                    if (adminMode) {

                        displayAdminSurvey(
                                snapshot,
                                selectedEvent,
                                request
                        );

                    } else {

                        displayUserSurvey(
                                snapshot,
                                selectedEvent,
                                request
                        );
                    }
                }
        );
    }

    private void displayAdminSurvey(
            DataSnapshot snapshot,
            String selectedEvent,
            int request) {

        surveyForm.setVisibility(View.VISIBLE);

        boolean surveyExists = snapshot.exists();

        // display existing questions or empty fields
        for (int i = 0; i < 3; i++) {

            questionLabels[i].setText(
                    "Question " + (i + 1)
            );

            String question = snapshot
                    .child("question" + (i + 1))
                    .getValue(String.class);

            inputFields[i].setText(
                    question == null ? "" : question
            );

            inputFields[i].setEnabled(!surveyExists);
        }

        if (surveyExists) {

            txtStatus.setText("Survey already published");

            btnSave.setEnabled(false);

            loadResponses(selectedEvent, request);

        } else {

            txtStatus.setText(
                    "Create three questions for this event"
            );

            btnSave.setEnabled(true);
        }
    }

    private void displayUserSurvey(
            DataSnapshot snapshot,
            String selectedEvent,
            int request) {

        // check whether a survey exists
        if (!snapshot.exists()) {

            txtStatus.setText(
                    "No survey is available for this event yet"
            );

            return;
        }

        for (int i = 0; i < 3; i++) {

            String question = snapshot
                    .child("question" + (i + 1))
                    .getValue(String.class);

            if (question == null) {

                txtStatus.setText("Survey is incomplete");

                return;
            }

            questionLabels[i].setText(question);

            inputFields[i].setText("");

            inputFields[i].setEnabled(true);
        }

        // check if the user has already responded
        readData(
                database.child("survey_responses")
                        .child(selectedEvent)
                        .child(userId),

                request,

                response -> {

                    if (response.exists()) {

                        txtStatus.setText(
                                "You have already completed this survey"
                        );

                        surveyForm.setVisibility(View.VISIBLE);

                        for (int i = 0; i < 3; i++) {

                            inputFields[i].setText(
                                    response.child(
                                            "answer" + (i + 1)
                                    ).getValue(String.class)
                            );

                            inputFields[i].setEnabled(false);
                        }

                        return;
                    }

                    // check the user's subscription
                    readData(
                            database.child("subscriptions")
                                    .child(userId)
                                    .child(selectedEvent),

                            request,

                            subscription -> {

                                Boolean subscribed =
                                        subscription.getValue(
                                                Boolean.class
                                        );

                                if (!Boolean.TRUE.equals(subscribed)) {

                                    txtStatus.setText(
                                            "Subscribe to this event first"
                                    );

                                    return;
                                }

                                surveyForm.setVisibility(
                                        View.VISIBLE
                                );

                                txtStatus.setText(
                                        "Please answer all three questions"
                                );

                                btnSave.setEnabled(true);
                            }
                    );
                }
        );
    }

    private void saveSurvey() {

        if (!isActiveUser()
                || eventId == null
                || !btnSave.isEnabled()
                || (adminMode && !adminVerified)) {

            return;
        }

        HashMap<String, Object> values =
                new HashMap<>();

        // validate all three input fields
        for (int i = 0; i < 3; i++) {

            String value = inputFields[i]
                    .getText()
                    .toString()
                    .trim();

            if (value.isEmpty()) {

                inputFields[i].setError(
                        "This field is required"
                );

                return;
            }

            String key = adminMode
                    ? "question" + (i + 1)
                    : "answer" + (i + 1);

            values.put(key, value);
        }

        String selectedEvent = eventId;

        int request = requestNumber;

        DatabaseReference reference;

        // select the correct database location
        if (adminMode) {

            reference = database.child("surveys")
                    .child(selectedEvent);

        } else {

            reference = database.child("survey_responses")
                    .child(selectedEvent)
                    .child(userId);
        }

        btnSave.setEnabled(false);

        // save the survey or response to firebase
        reference.setValue(values)
                .addOnSuccessListener(unused -> {

                    if (!isActiveUser()
                            || request != requestNumber) {

                        return;
                    }

                    Toast.makeText(
                            this,
                            adminMode
                                    ? "Survey published successfully"
                                    : "Feedback submitted successfully",
                            Toast.LENGTH_SHORT
                    ).show();

                    loadSurvey();
                })
                .addOnFailureListener(error -> {

                    if (!isActiveUser()
                            || request != requestNumber) {

                        return;
                    }

                    Toast.makeText(
                            this,
                            "Unable to save: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    btnSave.setEnabled(true);
                });
    }

    private void loadResponses(
            String selectedEvent,
            int request) {

        // retrieve the responses for this event
        readData(
                database.child("survey_responses")
                        .child(selectedEvent),

                request,

                snapshot -> {

                    StringBuilder results =
                            new StringBuilder();

                    results.append("Survey Responses: ")
                            .append(snapshot.getChildrenCount())
                            .append("\n\n");

                    int responseNumber = 1;

                    for (DataSnapshot response :
                            snapshot.getChildren()) {

                        results.append("Response ")
                                .append(responseNumber++)
                                .append("\n");

                        for (int i = 1; i <= 3; i++) {

                            String answer = response
                                    .child("answer" + i)
                                    .getValue(String.class);

                            results.append("Q")
                                    .append(i)
                                    .append(": ")
                                    .append(
                                            answer == null
                                                    ? ""
                                                    : answer
                                    )
                                    .append("\n");
                        }

                        results.append("\n");
                    }

                    if (!snapshot.exists()) {

                        results.append(
                                "No responses submitted yet"
                        );
                    }

                    txtResponses.setText(
                            results.toString()
                    );

                    txtResponses.setVisibility(
                            View.VISIBLE
                    );
                }
        );
    }
}
