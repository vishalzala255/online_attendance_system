package com.example.project;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class LeaveApplicationActivity extends AppCompatActivity {

    private EditText fromDateEditText, toDateEditText, reasonEditText;
    private Spinner leaveTypeSpinner;
    private Button submitButton;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leave_application);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        fromDateEditText = findViewById(R.id.fromDate);
        toDateEditText = findViewById(R.id.toDate);
        reasonEditText = findViewById(R.id.reason);
        leaveTypeSpinner = findViewById(R.id.leaveTypeSpinner);
        submitButton = findViewById(R.id.submitButton);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.leave_types, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        leaveTypeSpinner.setAdapter(adapter);

        fromDateEditText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker(fromDateEditText);
            }
        });

        toDateEditText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker(toDateEditText);
            }
        });

        submitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitLeaveApplication();
            }
        });
    }

    private void showDatePicker(final EditText targetField) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int monthOfYear, int dayOfMonth) {
                        targetField.setText(year + "-" + (monthOfYear + 1) + "-" + dayOfMonth);
                    }
                }, year, month, day);
        datePickerDialog.show();
    }

    private void submitLeaveApplication() {
        String fromDate = fromDateEditText.getText().toString();
        String toDate = toDateEditText.getText().toString();
        String reason = reasonEditText.getText().toString();
        String type = leaveTypeSpinner.getSelectedItem().toString();

        if (TextUtils.isEmpty(fromDate)) {
            fromDateEditText.setError("Start date is required");
            return;
        }

        if (TextUtils.isEmpty(toDate)) {
            toDateEditText.setError("End date is required");
            return;
        }

        if (TextUtils.isEmpty(reason)) {
            reasonEditText.setError("Reason is required");
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String timestamp = String.valueOf(System.currentTimeMillis());

        Map<String, Object> leaveMap = new HashMap<>();
        leaveMap.put("fromDate", fromDate);
        leaveMap.put("toDate", toDate);
        leaveMap.put("type", type);
        leaveMap.put("reason", reason);
        leaveMap.put("status", "Pending");
        leaveMap.put("timestamp", System.currentTimeMillis());

        mDatabase.child("LeaveApplications").child(userId).child(timestamp).setValue(leaveMap)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        if (task.isSuccessful()) {
                            Toast.makeText(LeaveApplicationActivity.this, "Leave Applied Successfully",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(LeaveApplicationActivity.this,
                                    "Failed to apply leave: " + task.getException().getMessage(), Toast.LENGTH_LONG)
                                    .show();
                        }
                    }
                });
    }
}