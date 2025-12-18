package com.example.bai08;

public class Video {
    private String videoUrl;
    private String userEmail;

    public Video() {
        // empty constructor needed for Firestore
    }

    public Video(String videoUrl, String userEmail) {
        this.videoUrl = videoUrl;
        this.userEmail = userEmail;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public String getUserEmail() {
        return userEmail;
    }
}
