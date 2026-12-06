package com.example.libertieseventsandservices;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.libertieseventsandservices.model.Survey;
import com.example.libertieseventsandservices.model.SurveyQuestion;
import com.example.libertieseventsandservices.model.SurveyResponse;

// Admin screen that sums up all the survey answers for an event
public class SurveyResultsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String eventId;
    private TextView resultsText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_survey_results);
        Utils.fixEdgeToEdge(this, true);   // stops the top being hidden behind the status bar
        setTitle("Survey results");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        db = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra("eventId");

        TextView eventTitleText = findViewById(R.id.eventTitleText);
        eventTitleText.setText(getIntent().getStringExtra("eventTitle"));
        resultsText = findViewById(R.id.resultsText);

        loadResults();
    }

    // first get the survey, then all the responses for this event
    private void loadResults() {
        db.collection("surveys").document(eventId).get().addOnSuccessListener(surveyDoc -> {
            Survey survey = surveyDoc.toObject(Survey.class);
            if (survey == null) {
                resultsText.setText("No survey found for this event.");
                return;
            }
            db.collection("responses").whereEqualTo("eventId", eventId).get()
                    .addOnSuccessListener(snapshot -> {
                        List<SurveyResponse> responses = new ArrayList<>();
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            SurveyResponse response = doc.toObject(SurveyResponse.class);
                            if (response != null && response.answers != null) {
                                responses.add(response);
                            }
                        }
                        resultsText.setText(buildSummary(survey, responses));
                    })
                    .addOnFailureListener(e -> resultsText.setText("Could not load responses: " + e.getMessage()));
        });
    }

    // builds one big string with the results so it fits in a single TextView
    private String buildSummary(Survey survey, List<SurveyResponse> responses) {
        StringBuilder sb = new StringBuilder();
        sb.append(responses.size()).append(responses.size() == 1 ? " response\n\n" : " responses\n\n");

        for (int q = 0; q < survey.questions.size(); q++) {
            SurveyQuestion question = survey.questions.get(q);
            sb.append(q + 1).append(". ").append(question.text).append("\n");

            if (SurveyQuestion.TYPE_RATING.equals(question.type)) {
                int[] starCounts = new int[6];
                int total = 0, count = 0;
                for (SurveyResponse r : responses) {
                    if (q < r.answers.size()) {
                        try {
                            int stars = Integer.parseInt(r.answers.get(q));
                            if (stars >= 1 && stars <= 5) {
                                starCounts[stars]++;
                                total += stars;
                                count++;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                if (count == 0) {
                    sb.append("   No ratings yet\n");
                } else {
                    sb.append(String.format(Locale.getDefault(),
                            "   Average: %.1f / 5 from %d ratings\n", (double) total / count, count));
                    for (int stars = 5; stars >= 1; stars--) {
                        sb.append("   ").append(stars).append("★  ").append(starCounts[stars]).append("\n");
                    }
                }
            } else {
                int written = 0;
                for (SurveyResponse r : responses) {
                    if (q < r.answers.size() && !r.answers.get(q).isEmpty()) {
                        sb.append("   • ").append(r.answers.get(q)).append("\n");
                        written++;
                    }
                }
                if (written == 0) sb.append("   No written answers yet\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
