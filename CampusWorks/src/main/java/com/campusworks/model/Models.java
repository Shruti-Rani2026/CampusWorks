package com.campusworks.model;

public final class Models {
    private Models() {}
    public record User(int id, String name, String email, String phone, String role, String resume) {}
    public record Job(int id, String title, String description, double pay, int hours, String location,
                      String status, int postedBy, int applicants, String createdAt) {}
    public record AppRow(int id, int jobId, int studentId, String status, String jobTitle,
                         String studentName, String studentEmail, String resume, String appliedAt) {}
    public record Notice(int id, String message, boolean read, String createdAt) {}
    public record Att(String date, String status) {}
    public record Fb(int rating, String comment, String createdAt) {}
}
