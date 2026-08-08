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
@ToString(exclude = {"students", "teacher"}) // 🚀 關鍵：排除關聯欄位
@EqualsAndHashCode(exclude = {"students", "teacher"}) // 🚀 關鍵：排除關聯欄位
@Entity
@Table(name = "courses")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private Double price;

    @ManyToOne
    @JoinColumn(name = "teacher_id", nullable = true)
    @JsonIgnoreProperties("courses")
    private Teacher teacher;

    @ManyToMany(mappedBy = "courses")
    @JsonIgnoreProperties("courses")
    private Set<Student> students = new HashSet<>();

    public Course(Long id,String title, Double price,Teacher teacher) {
    		this.id=id;
        this.title = title;
        this.price = price;
    }
}