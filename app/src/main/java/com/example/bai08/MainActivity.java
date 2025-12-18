package com.example.bai08;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_VIDEO_REQUEST = 1;
    private ViewPager2 viewPagerVideos;
    private FloatingActionButton fabUpload;
    private VideoAdapter videoAdapter;
    private List<Video> videoList = new ArrayList<>();
    private FirebaseAuth mAuth;
    private FirebaseStorage storage;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        db = FirebaseFirestore.getInstance();

        viewPagerVideos = findViewById(R.id.viewPagerVideos);
        fabUpload = findViewById(R.id.fabUpload);

        videoAdapter = new VideoAdapter(videoList);
        viewPagerVideos.setAdapter(videoAdapter);

        loadVideosFromFirestore();

        fabUpload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectVideo();
            }
        });
    }

    private void loadVideosFromFirestore() {
        db.collection("videos")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        videoList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Video video = document.toObject(Video.class);
                            videoList.add(video);
                        }
                        videoAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(MainActivity.this, "Error getting videos.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void selectVideo() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            Intent intent = new Intent();
            intent.setType("video/*");
            intent.setAction(Intent.ACTION_GET_CONTENT);
            startActivityForResult(Intent.createChooser(intent, "Select Video"), PICK_VIDEO_REQUEST);
        } else {
            // If user is not logged in, you can redirect them to the LoginActivity
            startActivity(new Intent(this, LoginActivity.class));
            Toast.makeText(MainActivity.this, "Please login to upload videos", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_VIDEO_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri videoUri = data.getData();
            uploadVideoToFirebase(videoUri);
        }
    }

    private void uploadVideoToFirebase(Uri videoUri) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        Toast.makeText(this, "Uploading video...", Toast.LENGTH_SHORT).show();

        StorageReference storageRef = storage.getReference();
        StorageReference videoRef = storageRef.child("videos/" + currentUser.getUid() + "/" + System.currentTimeMillis());
        UploadTask uploadTask = videoRef.putFile(videoUri);

        uploadTask.continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException();
            }
            return videoRef.getDownloadUrl();
        }).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Uri downloadUri = task.getResult();
                saveVideoInfoToFirestore(downloadUri.toString(), currentUser.getEmail());
            } else {
                Toast.makeText(MainActivity.this, "Upload failed.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveVideoInfoToFirestore(String videoUrl, String userEmail) {
        Map<String, Object> video = new HashMap<>();
        video.put("videoUrl", videoUrl);
        video.put("userEmail", userEmail);

        db.collection("videos")
                .add(video)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(MainActivity.this, "Video uploaded successfully!", Toast.LENGTH_SHORT).show();
                    // Add the new video to the top of the list for immediate display
                    videoList.add(0, new Video(videoUrl, userEmail));
                    videoAdapter.notifyItemInserted(0);
                    viewPagerVideos.setCurrentItem(0, true); // Scroll to the new video
                })
                .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Error saving video info", Toast.LENGTH_SHORT).show());
    }
}
