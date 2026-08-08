package com.example.learningplatform.repository;

import com.example.learningplatform.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {
	//加上這一行，後端才能動態用名字對齊老師！
    Teacher findByName(String name);
}
