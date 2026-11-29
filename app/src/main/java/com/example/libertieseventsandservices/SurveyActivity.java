package com.example.libertieseventsandservices;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

import com.example.libertieseventsandservices.model.Survey;
import com.example.libertieseventsandservices.model.SurveyQuestion;
import com.example.libertieseventsandservices.model.SurveyResponse;

// Users fill in the feedback survey for an event here.
// The questions come from firestore so I can't put them in the xml -
// the form gets built in code: a RatingBar for star questions and an EditText for written ones.
public class SurveyActivity extends AppCompatActivity {

    // keeps the answer boxes in the same order as the questions
    private final List<View> answerViews = new ArrayList<>();

    private FirebaseFirestore db;
    private String eventId, uid;
    private Survey survey;

    private LinearLayout formContainer;
    private TextView messageText;
    private Button submitButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_survey);
        setTitle("Give feedback");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();
        eventId = getIntent().getStringExtra("eventId");

        TextView eventTitleText = findViewById(R.id.eventTitleText);
        eventTitleText.setText(getIntent().getStringExtra("eventTitle"));
        formContainer = findViewById(R.id.formContainer);
        messageText = findViewById(R.id.messageText);
        submitButton = findViewById(R.id.submitButton);
        submitButton.setOnClickListener(v -> submit());

        checkIfAlreadyAnswered();
    }

    // the response doc id is eventId_userId so each person only has one answer per survey
    private String responseId() {
        return eventId + "_" + uid;
    }

    // if their response doc already exists they've answered before, so just say thanks
    // instead of showing the form again (the security rules wouldn't let them change it anyway)
    private void checkIfAlreadyAnswered() {
        db.collection("responses").document(responseId()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        messageText.setText("You've already given feedback for this event. Thank you!");
                        messageText.setVisibility(View.VISIBLE);
                        submitButton.setVisibility(View.GONE);
                    } else {
                        loadSurvey();
                    }
                })
                // if the check fails for some reason just show the survey anyway
                .addOnFailureListener(e -> loadSurvey());
    }

    private void loadSurvey() {
        db.collection("surveys").document(eventId).get().addOnSuccessListener(doc -> {
            survey = doc.toObject(Survey.class);
            if (survey == null || survey.questions == null || survey.questions.isEmpty()) {
                messageText.setText("There is no survey for this event yet.");
                messageText.setVisibility(View.VISIBLE);
                submitButton.setVisibility(View.GONE);
                return;
            }
            buildForm();
        });
    }

    // one label + one answer box for each question
    private void buildForm() {
        formContainer.removeAllViews();
        answerViews.clear();

        for (int i = 0; i < survey.questions.size(); i++) {
            SurveyQuestion question = survey.questions.get(i);

            TextView label = new TextView(this);
            label.setText((i + 1) + ". " + question.text);
            label.setTextSize(17);
            label.setPadding(0, 32, 0, 8);
            formContainer.addView(label);

            View answerView;
            if (SurveyQuestion.TYPE_RATING.equals(question.type)) {
                RatingBar ratingBar = new RatingBar(this);
                ratingBar.setNumStars(5);
                ratingBar.setStepSize(1);   // whole stars only
                ratingBar.setContentDescription("Rating from 1 to 5 stars");
                // RatingBar has to be wrap_content or it shows more than 5 stars
                ratingBar.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                answerView = ratingBar;
            } else {
                EditText editText = new EditText(this);
                editText.setHint("Type your answer (optional)");
                editText.setMinLines(2);
                answerView = editText;
            }
            formContainer.addView(answerView);
            answerViews.add(answerView);
        }
        submitButton.setVisibility(View.VISIBLE);
    }

    // reads every answer box in order and saves them as a list of strings
    // (star answers are saved as "1" to "5")
    private void submit() {
        List<String> answers = new ArrayList<>();
        for (int i = 0; i < answerViews.size(); i++) {
            View view = answerViews.get(i);
            if (view instanceof RatingBar) {
                int stars = (int) ((RatingBar) view).getRating();
                if (stars == 0) {
                    // star questions are required, written ones aren't
                    Toast.makeText(this, "Please rate question " + (i + 1), Toast.LENGTH_SHORT).show();
                    return;
                }
                answers.add(String.valueOf(stars));
            } else {
                answers.add(((EditText) view).getText().toString().trim());
            }
        }

        submitButton.setEnabled(false);
        SurveyResponse response = new SurveyResponse(eventId, uid, CurrentUser.name, answers);
        db.collection("responses").document(responseId()).set(response)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Thanks for your feedback!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    submitButton.setEnabled(true);
                    Toast.makeText(this, "Could not send: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // back arrow at the top
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
