package com.example.learningplatform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "courses") // 🚀 關鍵：排除關聯欄位，防止循環呼叫
@EqualsAndHashCode(exclude = "courses") // 🚀 關鍵：排除關聯欄位
@Entity
@Table(name = "students")
public class Student {
    @Id
    private Long id; 

    private String name;

    @ManyToMany
    @JoinTable(
        name = "student_course",
        joinColumns = @JoinColumn(name = "student_id"), 
        inverseJoinColumns = @JoinColumn(name = "course_id")
        
    )
    @JsonIgnoreProperties("students")
    private Set<Course> courses = new HashSet<>();

    public Student(Long id, String name) {
        this.id = id;
        this.name = name;
    }
}