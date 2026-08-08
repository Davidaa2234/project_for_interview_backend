package com.example.learningplatform.controller;

import com.example.learningplatform.annotation.MonitorCrud; // AOP
import com.example.learningplatform.entity.Course; 
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.repository.CourseRepository;   
import com.example.learningplatform.repository.StudentRepository;  
import com.example.learningplatform.repository.UserRepository;
import com.example.learningplatform.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
//@CrossOrigin(origins = "http://localhost:5173") // 🚀 修改為明確的 React 埠號
public class StudentController {

    @Autowired private StudentService studentService;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository; 
    @Autowired private CourseRepository courseRepository;   

    @GetMapping
    @MonitorCrud(module = "學生選課中心", action = "讀取全體學生選修快照")
    public ResponseEntity<List<Student>> getAllStudents() {
        List<Student> students = studentService.findAllStudents();
        return ResponseEntity.ok(students);
    }

    @PostMapping("/{studentId}/courses/{courseId}")
    @MonitorCrud(module = "學生選課中心", action = "執行線上即時選課加選項目")
    public ResponseEntity<?> enrollCourse(@PathVariable Long studentId, @PathVariable Long courseId) {
        // 1. 🔍 根據 studentId 去 users 資料庫查詢該學生的帳號主體狀態
        User studentUser = userRepository.findById(studentId).orElse(null);
        
        // 2. 🚨【核心付費防線：未繳費擋修機制】
        if (studentUser != null && !studentUser.isPaid()) {
            // ❌ 學生未付費開通，直接狠心阻擋，並回傳 400 Bad Request 搭配指定文字 "未繳費"
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("未繳費");
        }

        try {
            // 3. 通過付費檢查，准予呼叫 Service 執行選課多對多關聯綁定
            studentService.enrollCourse(studentId, courseId);
            return ResponseEntity.ok("Successfully enrolled in course: " + courseId);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{studentId}/courses/{courseId}")
    @MonitorCrud(module = "學生選課中心", action = "執行選課清單退選移除作業")
    public ResponseEntity<?> dropCourse(@PathVariable Long studentId, @PathVariable Long courseId) {
        // 1. 🔍 獲取當前登入者的安全上下文，防範惡意越權退選
        org.springframework.security.core.Authentication authentication = 
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        String currentLoginUsername = authentication.getName(); 

        User currentUser = userRepository.findAll().stream()
                .filter(u -> u.getUsername().equals(currentLoginUsername))
                .findFirst()
                .orElse(null);

        if (currentUser == null) {
            return ResponseEntity.status(401).body("❌ 操作失敗：您尚未登入系統！");
        }

        // 🔒 權限核心檢查：判斷是否為管理員
        boolean isAdmin = currentUser.getRole().equals("ROLE_ADMIN") || currentUser.getRole().equals("ADMIN");
        
        // 先撈取目前要被退選的學生實體
        Student targetStudent = studentRepository.findById(studentId).orElse(null);
        if (targetStudent == null) {
            return ResponseEntity.badRequest().body("❌ 錯誤：找不到該指定的學生實體！");
        }

        // 判定是不是「本人操作」
        boolean isSelf = currentUser.getId().equals(studentId) || currentUser.getUsername().equalsIgnoreCase(targetStudent.getName()); 

        if (!isAdmin && !isSelf) {
            return ResponseEntity.status(403).body("❌ 安全拒絕：您無權刪除、退選其他學生的課程！");
        }

        // 3. 執行退選業務邏輯（從多對多 Set 中移除關聯）
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("找不到該課程"));

        if (targetStudent.getCourses().contains(course)) {
            targetStudent.getCourses().remove(course); 
            studentRepository.save(targetStudent); // 儲存異動
            return ResponseEntity.ok("Successfully dropped course: " + courseId);
        } else {
            return ResponseEntity.badRequest().body("該學生根本就沒有選修這門課！");
        }
    }
}