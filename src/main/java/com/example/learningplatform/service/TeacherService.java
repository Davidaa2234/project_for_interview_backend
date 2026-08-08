package com.example.learningplatform.service;

import com.example.learningplatform.dto.TeacherDTO;
import com.example.learningplatform.entity.Course;
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.entity.Teacher;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.repository.CourseRepository;
import com.example.learningplatform.repository.TeacherRepository;
import com.example.learningplatform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TeacherService {

	// 🎯 記得在類別上方注入密碼加密器（Spring Security 提供）
	@Autowired
	private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
	
    @Autowired
    private TeacherRepository teacherRepository;
    
    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository; // 🎯 注入帳號庫以利串接 Email

    @Transactional(readOnly = true)
    public List<TeacherDTO> findAllTeachers() {
        List<Teacher> teachers = teacherRepository.findAll();
        
        // 🎯 將所有 Teacher 實體加上關聯的 User 資訊，包裝成 DTO 清單
        return teachers.stream().map(teacher -> {
            TeacherDTO dto = new TeacherDTO();
            dto.setId(teacher.getId());
            dto.setName(teacher.getName());
            dto.setExpertise(teacher.getExpertise());
            
            // 去 user 表找尋 teacher_id 等於目前老師 id 的那筆紀錄，把 email 塞進去
            userRepository.findByTeacherId(teacher.getId())
                    .ifPresent(user -> dto.setEmail(user.getEmail()));
            
            return dto;
        }).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Teacher findTeacherById(Long id) {
        return teacherRepository.findById(id).orElse(null);
    }

    @Transactional
    public Teacher saveTeacher(Teacher teacher) {
        return teacherRepository.save(teacher);
    }

    @Transactional
    public TeacherDTO updateTeacher(Long id, TeacherDTO teacherDetails) {
        Teacher teacher = teacherRepository.findById(id).orElse(null);
        if (teacher != null) {
            // 1. 更新 Teacher 本身表層的專業與姓名
            teacher.setName(teacherDetails.getName());
            teacher.setExpertise(teacherDetails.getExpertise());
            Teacher savedTeacher = teacherRepository.save(teacher);

            // 2. 🪐 同步更新反向關聯的 User 表中的 Email
            userRepository.findByTeacherId(id).ifPresent(user -> {
                user.setEmail(teacherDetails.getEmail());
                userRepository.save(user);
            });

            // 3. 組裝最新的 DTO 回傳
            return new TeacherDTO(savedTeacher.getId(), savedTeacher.getName(), savedTeacher.getExpertise(), teacherDetails.getEmail());
        }
        return null;
    }

    @Transactional
    public void deleteTeacher(Long id) {
        teacherRepository.deleteById(id);
    }

    @Transactional
    public Course publishCourse(Long teacherId, Course course) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("系統查無此講師 ID: " + teacherId));
        course.setTeacher(teacher);
        return courseRepository.save(course);
    }

    @Transactional(readOnly = true)
    public List<Student> findStudentsByTeacher(Long teacherId) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("系統查無此講師 ID: " + teacherId));
        
        List<Student> students = new ArrayList<>();
        for (Course course : teacher.getCourses()) {
            students.addAll(course.getStudents());
        }
        return students;
    }
    
    @Transactional
    public TeacherDTO createTeacherWithAccount(java.util.Map<String, String> payload) {
        // 1. 提取前端傳過來的參數
        String username = payload.get("username");
        String password = payload.get("password");
        String email = payload.get("email");
        String name = payload.get("name");
        String expertise = payload.get("expertise");

        // 檢查必填項目
        if (username == null || password == null || email == null || name == null) {
            throw new RuntimeException("缺少必填的講師建立特徵參數！");
        }

        // 2. 先建立並儲存 Teacher 實體（拿到產生的 teacher_id）
        Teacher teacher = new Teacher();
        teacher.setName(name);
        teacher.setExpertise(expertise != null ? expertise : "尚未指派核心專業特徵");
        Teacher savedTeacher = teacherRepository.save(teacher);

        // 3. 建立對應的 User 帳號
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password)); // 🚀 密碼必須加密！
        user.setEmail(email);
        user.setRole("ROLE_TEACHER"); // 🎯 鐵律：強制指派為講師角色
        user.setTeacher(savedTeacher); // 🔗 綁定剛建立好的老師外鍵

        // 4. 儲存 User 帳號
        userRepository.save(user);

        // 5. 組裝乾淨的 DTO 回傳給前端
        return new TeacherDTO(savedTeacher.getId(), savedTeacher.getName(), savedTeacher.getExpertise(), user.getEmail());
    }
}