package com.example.learningplatform.repository;

import com.example.learningplatform.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long> {
    
    // 同時搜尋：課程名稱 包含 關鍵字 OR 講師名字 包含 關鍵字
    // IgnoreCase 可以讓搜尋時自動忽略英文字母的大小寫
    List<Course> findByTitleContainingIgnoreCaseOrTeacher_NameContainingIgnoreCase(String titleKeyword, String teacherNameKeyword);
}