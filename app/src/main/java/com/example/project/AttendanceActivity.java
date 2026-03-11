package com.example.project;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AttendanceActivity extends AppCompatActivity {

    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final double OFFICE_LATITUDE = 37.4219983;
    private static final double OFFICE_LONGITUDE = -122.084;
    private static final float GEOFENCE_RADIUS = 200; // meters

    private Button captureButton, submitButton;
    private ImageView selfieImageView;
    private TextView locationTextView, statusTextView;
    private ProgressBar progressBar;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    private Bitmap imageBitmap;
    private Location currentLocation;
    private String deviceId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        captureButton = findViewById(R.id.captureButton);
        submitButton = findViewById(R.id.submitButton);
        selfieImageView = findViewById(R.id.selfieImageView);
        locationTextView = findViewById(R.id.locationTextView);
        statusTextView = findViewById(R.id.statusTextView);
        progressBar = findViewById(R.id.progressBar);

        deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        createLocationRequest();
        createLocationCallback();

        checkPermissions();

        captureButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Fetch fresh location right when clicking capture
                fetchLocationForCapture();
                dispatchTakePictureIntent();
            }
        });

        submitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitAttendance();
            }
        });
    }

    private void createLocationRequest() {
        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(1000)
                .build();
    }

    private void createLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        currentLocation = location;
                        updateLocationUI(location);
                        checkGeofence(location);
                    }
                }
            }
        };
    }

    private void updateLocationUI(Location location) {
        String latLong = "Lat: " + location.getLatitude() + ", Long: " + location.getLongitude();
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String addressText = address.getLocality() + ", " + address.getAdminArea();
                locationTextView.setText(latLong + "\n" + addressText);
            } else {
                locationTextView.setText(latLong);
            }

            locationTextView.setOnClickListener(v -> {
                Intent intent = new Intent(AttendanceActivity.this, MapLocationActivity.class);
                intent.putExtra("latitude", location.getLatitude());
                intent.putExtra("longitude", location.getLongitude());
                startActivity(intent);
            });
        } catch (Exception e) {
            locationTextView.setText(latLong);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startLocationUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationUpdates();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (fusedLocationClient != null && locationRequest != null && locationCallback != null) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());

            // Fallback: Get last known location immediately
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null && currentLocation == null) {
                    currentLocation = location;
                    updateLocationUI(location);
                    checkGeofence(location);
                }
            });
        }
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                ||
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[] {
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, PERMISSION_REQUEST_CODE);
            captureButton.setEnabled(false);
        } else {
            captureButton.setEnabled(true);
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            if (grantResults.length > 0) {
                for (int result : grantResults) {
                    if (result != PackageManager.PERMISSION_GRANTED) {
                        allGranted = false;
                        break;
                    }
                }
            } else {
                allGranted = false;
            }

            if (allGranted) {
                captureButton.setEnabled(true);
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Permissions Denied", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    private void getCurrentLocation() {
        // Redundant with live updates, but keeping for compatibility if needed.
        // It's better to rely on the locationCallback now.
    }

    private void checkGeofence(Location location) {
        float[] results = new float[1];
        Location.distanceBetween(location.getLatitude(), location.getLongitude(), OFFICE_LATITUDE, OFFICE_LONGITUDE,
                results);
        float distanceInMeters = results[0];

        if (distanceInMeters > GEOFENCE_RADIUS) {
            statusTextView.setText("You are outside campus (" + String.format("%.2f", distanceInMeters) + "m)");
            statusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            submitButton.setEnabled(false);
            Toast.makeText(this, "You are outside campus", Toast.LENGTH_LONG).show();
        } else {
            statusTextView.setText("You are inside campus");
            statusTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            if (imageBitmap != null) {
                submitButton.setEnabled(true);
            }
        }
    }

    private void fetchLocationForCapture() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        currentLocation = location;
                        updateLocationUI(location);
                        checkGeofence(location);
                    }
                });
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        } else {
            Toast.makeText(this, "No camera app found to handle this action", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            Bundle extras = data.getExtras();
            imageBitmap = (Bitmap) extras.get("data");
            selfieImageView.setImageBitmap(imageBitmap);
            if (currentLocation != null && statusTextView.getText().toString().contains("inside")) {
                submitButton.setEnabled(true);
            }
        }
    }

    private void submitAttendance() {
        if (imageBitmap == null || currentLocation == null) {
            Toast.makeText(this, "Image or Location missing", Toast.LENGTH_SHORT).show();
            return;
        }

        final String userId = mAuth.getCurrentUser().getUid();
        final String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        mDatabase.child("Attendance").child(userId).child(currentDate)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Toast.makeText(AttendanceActivity.this, "Attendance already marked for today",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            uploadImageAndMarkAttendance(userId, currentDate);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(AttendanceActivity.this, "Database Error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void uploadImageAndMarkAttendance(final String userId, final String currentDate) {
        progressBar.setVisibility(View.VISIBLE);
        submitButton.setEnabled(false);

        // Convert image to Base64 string
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        imageBitmap.compress(Bitmap.CompressFormat.JPEG, 50, baos); // Lower quality for database storage
        byte[] data = baos.toByteArray();
        String base64Image = Base64.encodeToString(data, Base64.DEFAULT);

        // Save directly to Database
        saveAttendanceData(userId, currentDate, base64Image);
    }

    private void saveAttendanceData(String userId, String currentDate, String imageUrl) {
        Map<String, Object> attendanceMap = new HashMap<>();
        attendanceMap.put("status", "Present");
        attendanceMap.put("timestamp", System.currentTimeMillis());
        attendanceMap.put("latitude", currentLocation.getLatitude());
        attendanceMap.put("longitude", currentLocation.getLongitude());
        attendanceMap.put("selfieUrl", imageUrl);
        attendanceMap.put("deviceId", deviceId);

        mDatabase.child("Attendance").child(userId).child(currentDate).setValue(attendanceMap)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        progressBar.setVisibility(View.GONE);
                        if (task.isSuccessful()) {
                            Toast.makeText(AttendanceActivity.this, "Attendance Marked Successfully", Toast.LENGTH_LONG)
                                    .show();
                            finish();
                        } else {
                            submitButton.setEnabled(true);
                            Toast.makeText(AttendanceActivity.this,
                                    "Failed to mark attendance: " + task.getException().getMessage(), Toast.LENGTH_LONG)
                                    .show();
                        }
                    }
                });
    }
}