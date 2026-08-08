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
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String password;
    private String username;
    private String email;
    private String role;
    private boolean enabled;
    private boolean isPaid;
    @OneToOne
    @JoinColumn(name = "teacher_id", referencedColumnName = "id")
    private Teacher teacher;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "user_profile_id", referencedColumnName = "id")
    private UserProfile userProfile;

  
    public User(Long id,String username, String email, UserProfile userProfile
    		,String password,String role,boolean enabled,boolean isPaid) {
        this.id = id;
    		this.username = username;
        this.email = email;
        this.userProfile = userProfile;
        this.password = password;
        this.role = role;
        this.enabled = enabled;
        this.isPaid = isPaid;
    }

}
