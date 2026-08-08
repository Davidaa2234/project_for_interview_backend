package com.example.learningplatform.service;

import com.example.learningplatform.annotation.MonitorCrud;
import com.example.learningplatform.dto.SelectionMonitorDTO;
import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.Teacher;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.repository.CourseRepository;
import com.example.learningplatform.repository.TeacherRepository;
import com.example.learningplatform.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TeacherRepository teacherRepository;
    
    @Autowired
    private UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<Course> findAllCourses() {
        return courseRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Course findCourseById(Long id) {
        return courseRepository.findById(id).orElse(null);
    }

    @Transactional
    public Course saveCourse(Long teacherId, Course course) {
        
        // ==================== 🌟 核心新增：方式 B 尚未指派安全通道 ====================
        // 如果 teacherId 為 null，代表前端明確選擇「尚未指派講師」，直接放空關聯並儲存，不往下走拋錯邏輯！
        if (teacherId == null) {
            course.setTeacher(null);
            System.out.println("💾 [SQL 核心] 偵測到 teacherId 為 null，此課程將以【尚未指派講師】狀態安全寫入庫！");
            return courseRepository.save(course);
        }
        // ========================================================================

        // 1. 🔍 原始邏輯：嘗試直接找老師表格（相容 teacherId 本身就對齊的狀況）
        Teacher teacher = teacherRepository.findById(teacherId).orElse(null);
        
        // 2. 🌟 智慧相容轉換：如果找不到，代表傳進來的是 users 表的 id（例如 5, 6, 7）
        if (teacher == null) {
            // 去 users 表撈出這個用戶
            User user = userRepository.findById(teacherId).orElse(null);
            
            if (user != null) {
                // 💡 策略 A：用使用者的帳號 (username) 去 teachers 表撈撈看
                teacher = teacherRepository.findByName(user.getUsername());
                
                // 💡 策略 B：如果用帳號找不到，且他有填寫個人檔案，用真實姓名 (fullName) 去撈撈看
                if (teacher == null && user.getUserProfile() != null) {
                    teacher = teacherRepository.findByName(user.getUserProfile().getFullName());
                }
            }
        }
        
        // 3. 確定找到老師實體後，進行綁定並儲存
        if (teacher != null) {
            course.setTeacher(teacher);
            return courseRepository.save(course);
        }
        
        // 如果翻箱倒櫃都找不到，才丟出錯誤
        throw new RuntimeException("Teacher not found with id or user_id: " + teacherId);
    }

    @Transactional
    public Course updateCourse(Long id, Course courseDetails) {
        Course course = courseRepository.findById(id).orElse(null);
        if (course != null) {
            course.setTitle(courseDetails.getTitle());
            course.setPrice(courseDetails.getPrice());
            if (courseDetails.getTeacher() != null && courseDetails.getTeacher().getId() != null) {
                Teacher newTeacher = teacherRepository.findById(courseDetails.getTeacher().getId()).orElse(null);
                if (newTeacher != null) {
                    course.setTeacher(newTeacher);
                }
            }
            return courseRepository.save(course);
        }
        return null;
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = courseRepository.findById(id).orElse(null);
        if (course != null) {
            for (Student student : course.getStudents()) {
                student.getCourses().remove(course);
            }
            course.getStudents().clear();
            courseRepository.save(course);
            courseRepository.delete(course);
        }
    }
    
 // 請將以下方法加入到你的 CourseService 實作類中
    public Map<String, Object> getAdminSelectionMonitor() {
        List<Course> allCourses = courseRepository.findAll();
        
        List<SelectionMonitorDTO> monitorData = allCourses.stream().map(course -> {
            List<SelectionMonitorDTO.StudentInfo> studentList = course.getStudents().stream()
                    .map(s -> new SelectionMonitorDTO.StudentInfo(s.getId(), s.getName()))
                    .collect(Collectors.toList());
            
            return new SelectionMonitorDTO(
                    course.getId(),
                    course.getTitle(),
                    course.getTeacher() != null ? course.getTeacher().getName() : "未分派特聘專家",
                    studentList.size(),
                    studentList
            );
        }).collect(Collectors.toList());

        int totalSelections = monitorData.stream().mapToInt(SelectionMonitorDTO::getStudentCount).sum();

        Map<String, Object> response = new HashMap<>();
        response.put("totalSelections", totalSelections);
        response.put("matrixData", monitorData);
        return response;
    }

    public Map<String, Object> getTeacherSelectionMonitor(Long teacherId) {
        // 1. 🔍 智慧相容轉換：先確認傳進來的是 teachers 的 ID 還是 users 的 ID
        Long actualTeacherId = teacherId;
        Teacher currentTeacher = teacherRepository.findById(teacherId).orElse(null);
        
        if (currentTeacher == null) {
            // 如果在 teachers 表找不到，代表傳進來的是 users 表的 id，啟動反查機制
            User user = userRepository.findById(teacherId).orElse(null);
            if (user != null) {
                // 優先用 username 查
                Teacher t = teacherRepository.findByName(user.getUsername());
                // 次之用 fullName 查
                if (t == null && user.getUserProfile() != null) {
                    t = teacherRepository.findByName(user.getUserProfile().getFullName());
                }
                if (t != null) {
                    actualTeacherId = t.getId(); // 🎯 成功校正為真實的 teacher_id！
                }
            }
        }

        // 2. 撈出全站課程進行篩選
        List<Course> allCourses = courseRepository.findAll();
        final Long finalTeacherId = actualTeacherId; // 供 lambda 內部使用
        
        List<SelectionMonitorDTO> monitorData = allCourses.stream()
                .filter(course -> course.getTeacher() != null && course.getTeacher().getId().equals(finalTeacherId))
                .map(course -> {
                    List<SelectionMonitorDTO.StudentInfo> studentList = course.getStudents().stream()
                            .map(s -> new SelectionMonitorDTO.StudentInfo(s.getId(), s.getName()))
                            .collect(Collectors.toList());
                    
                    return new SelectionMonitorDTO(
                            course.getId(),
                            course.getTitle(),
                            course.getTeacher().getName(),
                            studentList.size(),
                            studentList
                    );
                }).collect(Collectors.toList());

        int totalSelections = monitorData.stream().mapToInt(SelectionMonitorDTO::getStudentCount).sum();

        Map<String, Object> response = new HashMap<>();
        response.put("totalSelections", totalSelections);
        response.put("matrixData", monitorData);
        return response;
    }
}
