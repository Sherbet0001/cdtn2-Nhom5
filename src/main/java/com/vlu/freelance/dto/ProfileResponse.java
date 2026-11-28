package com.vlu.freelance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.vlu.freelance.entity.Profile;

import java.time.LocalDateTime;

public class ProfileResponse {
    private Long id;
    private Long userId;
    private String email;
    private String role;
    private String fullName;
    private String phone;
    private Long locationId;
    private String location;
    private String bio;
    private String school;
    private String major;
    private String cvContent;
    private String companyName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    public static ProfileResponse fromEntity(Profile p) {
        ProfileResponse res = new ProfileResponse();
        res.setId(p.getId());
        res.setUserId(p.getUserId());
        res.setFullName(p.getFullName());
        res.setPhone(p.getPhone());
        res.setLocationId(p.getLocationId());
        res.setBio(p.getBio());
        res.setSchool(p.getSchool());
        res.setMajor(p.getMajor());
        res.setCvContent(p.getCvContent());
        res.setCompanyName(p.getCompanyName());
        res.setUpdatedAt(p.getUpdatedAt());
        return res;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Long getLocationId() { return locationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getSchool() { return school; }
    public void setSchool(String school) { this.school = school; }
    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }
    public String getCvContent() { return cvContent; }
    public void setCvContent(String cvContent) { this.cvContent = cvContent; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
