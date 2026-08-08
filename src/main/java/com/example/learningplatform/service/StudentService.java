package com.example.learningplatform.service;

import com.example.learningplatform.annotation.MonitorCrud;
import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.repository.CourseRepository;
import com.example.learningplatform.repository.StudentRepository;
import com.example.learningplatform.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class StudentService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<Student> findAllStudents() {
        return studentRepository.findAll();
    }

    @Transactional
    public Student enrollCourse(Long studentId, Long courseId) {
        
        // 🚨【作業四核心：金流防禦校驗】
        User user = userRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("系統查無此學生的登錄使用者資料！"));
        
        if (!user.isPaid()) {
            // 🚀 關鍵修改：將拋出的錯誤訊息改為簡明扼要的 "未繳費"，以利 Controller / ExceptionHandler 識別並傳給 React 前端
            throw new IllegalArgumentException("未繳費");
        }

        // 原選課商務邏輯
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("找不到該學生，ID: " + studentId));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("找不到該課程，ID: " + courseId));

        student.getCourses().add(course);
        return studentRepository.save(student);
    }
}