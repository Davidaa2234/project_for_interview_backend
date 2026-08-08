package com.example.learningplatform.controller;

import com.example.learningplatform.annotation.MonitorCrud; // AOP
import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.Teacher;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.repository.TeacherRepository;
import com.example.learningplatform.service.CourseService;
import com.example.learningplatform.service.TeacherService;
import com.example.learningplatform.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/courses")
//@CrossOrigin(origins = "http://localhost:5173") // 🚀 修改為明確的 React 埠號
public class CourseController {

    @Autowired
    private CourseService courseService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private TeacherService teacherService;

    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {
        List<Course> courses = courseService.findAllCourses();
        return ResponseEntity.ok(courses);
    }

    @PostMapping
    @MonitorCrud(module = "全局課程維護", action = "後台強制建立課程")
    // 🌟 核心修正：將 required 設為 false，這樣即使前端不傳 teacherId 或是傳 null，後端也能順利接收，不會卡死！
    public ResponseEntity<?> createCourse(
            @RequestParam(required = false) Long teacherId, 
            @RequestBody Course course) {
        try {
            // 🚀 印出測試，確認當前傳進來的 teacherId 是不是為 null
            System.out.println("📥 [後台建課中心] 接收到建課請求，指派講師 ID: " + teacherId);
            
            // 調用服務層
            Course savedCourse = courseService.saveCourse(teacherId, course);
            return ResponseEntity.ok(savedCourse);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @MonitorCrud(module = "全局課程維護", action = "下架/註銷現存課程")
    public ResponseEntity<?> deleteCourse(@PathVariable Long id) {
        // 1. 🔍 撈出當前正在操作網頁、發送刪除請求的「當事人帳號」
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentLoginUsername = authentication.getName(); // 拿到當前登入者的 username

        // 2. 先去資料庫把「準備要被刪除的這門課」撈出來，看看它原本是屬於哪位老師的
        Course existingCourse = courseService.findCourseById(id); 
        if (existingCourse == null) {
            return ResponseEntity.notFound().build();
        }

        // 3. 檢查當事人是不是最高權限的管理員 (ROLE_ADMIN)
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN") || r.getAuthority().equals("ADMIN"));

        // 4. 🚨 【核心防越權判斷】：如果操作者「不是管理員」
        if (!isAdmin) {
            // 檢查這門課有沒有綁定老師，以及綁定的老師名字是否與當前登入者完全一致
            if (existingCourse.getTeacher() == null || !existingCourse.getTeacher().getName().equals(currentLoginUsername)) {
                // 💡 如果名字對不上有落差，代表 老師A 想刪除 老師B 的課，立刻狠心拒絕
                return ResponseEntity.status(403).body("❌ 安全拒絕：您並非本課程的授課講師，亦非系統管理員，無權刪除此課程！");
            }
        }

        // 5. 驗證通過（要嘛是管理員、要嘛是課程的主人老師），准予執行刪除
        courseService.deleteCourse(id);
        return ResponseEntity.ok("Course deleted successfully with id: " + id);
    }
    
    /**
     * 🛰️ 視角一：系統管理員（ADMIN）- 獲取全站選課監控狀況
     */
    @GetMapping("/monitor/admin")
    public ResponseEntity<?> getAdminSelectionMonitor() {
        // 🎯 遵守架構：將工作交給 courseService 處理
        Map<String, Object> response = courseService.getAdminSelectionMonitor();
        return ResponseEntity.ok(response);
    }

    /**
     * 🛰️ 視角二：特聘講師（TEACHER）- 僅獲取該講師名下的選課狀況
     */
    @GetMapping("/monitor/teacher/{teacherId}")
    public ResponseEntity<?> getTeacherSelectionMonitor(@PathVariable Long teacherId) {
        // 🎯 遵守架構：將工作交給 courseService 處理
        Map<String, Object> response = courseService.getTeacherSelectionMonitor(teacherId);
        return ResponseEntity.ok(response);
    }
}