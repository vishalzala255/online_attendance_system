package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AttendanceAdapter adapter;
    private List<AttendanceRecord> attendanceList;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_history);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList);
        recyclerView.setAdapter(adapter);

        loadAttendanceHistory();
    }

    private void loadAttendanceHistory() {
        String userId = mAuth.getCurrentUser().getUid();
        mDatabase.child("Attendance").child(userId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                attendanceList.clear();
                for (DataSnapshot dateSnapshot : snapshot.getChildren()) {
                    String date = dateSnapshot.getKey();
                    String status = dateSnapshot.child("status").getValue(String.class);
                    Long timestamp = dateSnapshot.child("timestamp").getValue(Long.class);
                    Double latitude = dateSnapshot.child("latitude").getValue(Double.class);
                    Double longitude = dateSnapshot.child("longitude").getValue(Double.class);
                    String selfieUrl = dateSnapshot.child("selfieUrl").getValue(String.class);

                    if (timestamp != null) {
                        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(timestamp));
                        attendanceList.add(new AttendanceRecord(date, status, time, latitude, longitude, selfieUrl));
                    }
                }
                Collections.reverse(attendanceList);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle error
            }
        });
    }

    private class AttendanceAdapter extends RecyclerView.Adapter<AttendanceAdapter.ViewHolder> {

        private List<AttendanceRecord> records;

        public AttendanceAdapter(List<AttendanceRecord> records) {
            this.records = records;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attendance, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            AttendanceRecord record = records.get(position);
            holder.dateTextView.setText(record.getDate());
            holder.statusTextView.setText(record.getStatus());
            holder.timeTextView.setText(record.getTime());

            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if ("Present".equals(record.getStatus())) {
                        Intent intent = new Intent(AttendanceHistoryActivity.this, ImagePreviewActivity.class);
                        intent.putExtra("imageUrl", record.getSelfieUrl());
                        intent.putExtra("latitude", record.getLatitude());
                        intent.putExtra("longitude", record.getLongitude());
                        startActivity(intent);
                    }
                }
            });
        }

        @Override
        public int getItemCount() {
            return records.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView dateTextView, statusTextView, timeTextView;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                dateTextView = itemView.findViewById(R.id.dateTextView);
                statusTextView = itemView.findViewById(R.id.statusTextView);
                timeTextView = itemView.findViewById(R.id.timeTextView);
            }
        }
    }

    private static class AttendanceRecord {
        private String date;
        private String status;
        private String time;
        private Double latitude;
        private Double longitude;
        private String selfieUrl;

        public AttendanceRecord(String date, String status, String time, Double latitude, Double longitude, String selfieUrl) {
            this.date = date;
            this.status = status;
            this.time = time;
            this.latitude = latitude;
            this.longitude = longitude;
            this.selfieUrl = selfieUrl;
        }

        public String getDate() { return date; }
        public String getStatus() { return status; }
        public String getTime() { return time; }
        public Double getLatitude() { return latitude; }
        public Double getLongitude() { return longitude; }
        public String getSelfieUrl() { return selfieUrl; }
    }
}