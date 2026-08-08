package com.example.learningplatform.entity;

import java.util.Set;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_profiles")
public class UserProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;
    private String phoneNumber;
    private String bio;


    public UserProfile(String fullName, String phoneNumber, String bio) {
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.bio = bio;
    }


}
