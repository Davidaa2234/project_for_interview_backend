package com.example.learningplatform.controller;

import com.example.learningplatform.annotation.MonitorCrud;
import com.example.learningplatform.dto.TeacherDTO;
import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    @Autowired
    private TeacherService teacherService;

    @GetMapping
    public ResponseEntity<List<TeacherDTO>> getAllTeachers() {
        // 返回扁平化、無循環序列化且帶有 Email 的 DTO 清單
        List<TeacherDTO> teachers = teacherService.findAllTeachers();
        return ResponseEntity.ok(teachers);
    }

    // 🎯 修正核心：只保留這一個 POST 路由，處理管理員新聘導師（一體化建檔）
    @PostMapping
    @MonitorCrud(module = "師資維護系統", action = "新聘講師資料建檔與帳號連動發行")
    public ResponseEntity<TeacherDTO> createTeacher(@RequestBody Map<String, String> payload) {
        TeacherDTO savedTeacher = teacherService.createTeacherWithAccount(payload);
        return ResponseEntity.ok(savedTeacher);
    }

    @PutMapping("/{id}")
    @MonitorCrud(module = "師資維護系統", action = "修改講師履歷背景")
    public ResponseEntity<TeacherDTO> updateTeacher(@PathVariable Long id, @RequestBody TeacherDTO teacherDetails) {
        TeacherDTO updatedTeacher = teacherService.updateTeacher(id, teacherDetails);
        if (updatedTeacher != null) {
            return ResponseEntity.ok(updatedTeacher);
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    @MonitorCrud(module = "師資維護系統", action = "解聘/刪除講師檔案")
    public ResponseEntity<String> deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
        return ResponseEntity.ok("Teacher deleted successfully with id: " + id);
    }
    
    @PostMapping("/{teacherId}/courses")
    @MonitorCrud(module = "課程發布中心", action = "講師開設並發布全新課程")
    public ResponseEntity<Course> createCourse(@PathVariable Long teacherId, @RequestBody Course course) {
        Course published = teacherService.publishCourse(teacherId, course);
        return ResponseEntity.ok(published);
    }

    @GetMapping("/{teacherId}/students")
    public ResponseEntity<List<Student>> getMyStudents(@PathVariable Long teacherId) {
        List<Student> students = teacherService.findStudentsByTeacher(teacherId);
        return ResponseEntity.ok(students);
    }
}