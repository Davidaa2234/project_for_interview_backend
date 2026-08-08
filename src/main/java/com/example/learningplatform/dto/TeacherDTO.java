package com.example.learningplatform.dto;

public class TeacherDTO {
    private Long id;
    private String name;
    private String expertise;
    private String email; // 🎯 關鍵：要把關聯的 User Email 扁平化放進來

    // 建立無參數建構子
    public TeacherDTO() {}

    // 建立全參數建構子（方便 Service 快速轉換）
    public TeacherDTO(Long id, String name, String expertise, String email) {
        this.id = id;
        this.name = name;
        this.expertise = expertise;
        this.email = email;
    }

    // --- Getters and Setters ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getExpertise() { return expertise; }
    public void setExpertise(String expertise) { this.expertise = expertise; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}