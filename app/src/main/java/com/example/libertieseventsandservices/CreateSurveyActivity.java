package com.example.libertieseventsandservices;

import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

import com.example.libertieseventsandservices.model.Survey;
import com.example.libertieseventsandservices.model.SurveyQuestion;

// Admin screen for writing the feedback survey for an event.
// Each question is either a 1-5 star rating or a written answer.
// When the admin publishes it, it gets saved to firestore at surveys/{eventId}.
public class CreateSurveyActivity extends AppCompatActivity {

    private final List<SurveyQuestion> questions = new ArrayList<>();

    private String eventId, eventTitle;
    private TextInputEditText questionInput;
    private RadioGroup answerTypeGroup;
    private LinearLayout questionsContainer;
    private TextView noQuestionsText;
    private Button saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_survey);
        setTitle("Create survey");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // the event details screen sends these over in the intent
        eventId = getIntent().getStringExtra("eventId");
        eventTitle = getIntent().getStringExtra("eventTitle");

        TextView eventTitleText = findViewById(R.id.eventTitleText);
        eventTitleText.setText("Feedback survey for: " + eventTitle);

        questionInput = findViewById(R.id.questionInput);
        answerTypeGroup = findViewById(R.id.answerTypeGroup);
        questionsContainer = findViewById(R.id.questionsContainer);
        noQuestionsText = findViewById(R.id.noQuestionsText);
        saveButton = findViewById(R.id.saveSurveyButton);

        findViewById(R.id.addQuestionButton).setOnClickListener(v -> addTypedQuestion());
        findViewById(R.id.standardQuestionsButton).setOnClickListener(v -> addStandardQuestions());
        saveButton.setOnClickListener(v -> saveSurvey());
    }

    // adds whatever the admin typed in the box as a new question
    private void addTypedQuestion() {
        String text = String.valueOf(questionInput.getText()).trim();
        if (text.isEmpty()) {
            questionInput.setError("Type a question first");
            return;
        }
        String type = answerTypeGroup.getCheckedRadioButtonId() == R.id.answerWritten
                ? SurveyQuestion.TYPE_TEXT : SurveyQuestion.TYPE_RATING;
        questions.add(new SurveyQuestion(text, type));
        questionInput.setText("");   // clear the box for the next one
        showQuestions();
    }

    // quick starting point so the admin doesn't have to type everything out
    private void addStandardQuestions() {
        questions.add(new SurveyQuestion("How would you rate this event overall?", SurveyQuestion.TYPE_RATING));
        questions.add(new SurveyQuestion("How easy was it to find the venue?", SurveyQuestion.TYPE_RATING));
        questions.add(new SurveyQuestion("How likely are you to come again?", SurveyQuestion.TYPE_RATING));
        questions.add(new SurveyQuestion("What could we do better?", SurveyQuestion.TYPE_TEXT));
        showQuestions();
    }

    // redraws the question list every time it changes. long press a question to remove it
    private void showQuestions() {
        questionsContainer.removeAllViews();
        noQuestionsText.setVisibility(questions.isEmpty() ? TextView.VISIBLE : TextView.GONE);

        for (int i = 0; i < questions.size(); i++) {
            SurveyQuestion q = questions.get(i);
            String kind = SurveyQuestion.TYPE_RATING.equals(q.type) ? "1–5 stars" : "written answer";

            // making the TextView in code because the number of questions changes
            TextView row = new TextView(this);
            row.setText((i + 1) + ". " + q.text + "\n     (" + kind + ")");
            row.setTextSize(16);
            row.setPadding(0, 16, 0, 16);

            final int index = i;   // has to be final to use it inside the lambda
            row.setOnLongClickListener(v -> {
                questions.remove(index);
                showQuestions();
                Toast.makeText(this, "Question removed", Toast.LENGTH_SHORT).show();
                return true;
            });
            questionsContainer.addView(row);
        }
    }

    // saves the survey AND sets hasSurvey = true on the event, in one batch so both happen together.
    // the survey doc uses the event id as its id, so there's only ever one survey per event
    private void saveSurvey() {
        if (questions.isEmpty()) {
            Toast.makeText(this, "Add at least one question", Toast.LENGTH_SHORT).show();
            return;
        }
        saveButton.setEnabled(false);   // stops it being saved twice by double tapping

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Survey survey = new Survey(eventId, eventTitle, questions);

        WriteBatch batch = db.batch();
        batch.set(db.collection("surveys").document(eventId), survey);
        batch.update(db.collection("events").document(eventId), "hasSurvey", true);
        batch.commit()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Survey published", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    saveButton.setEnabled(true);
                    Toast.makeText(this, "Could not save survey: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // back arrow at the top
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
