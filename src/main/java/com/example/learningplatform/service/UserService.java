package com.example.learningplatform.service;

import com.example.learningplatform.entity.User;
import com.example.learningplatform.annotation.MonitorCrud;
import com.example.learningplatform.entity.Student;
import com.example.learningplatform.entity.Teacher;
import com.example.learningplatform.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.example.learningplatform.repository.StudentRepository;
import com.example.learningplatform.repository.TeacherRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class UserService {
	
    @PersistenceContext
    private EntityManager entityManager; // 🌟 注入實體管理器來執行 Native SQL

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;
    
    @Autowired
    private TeacherRepository teacherRepository;

    @Transactional
    public User saveUser(User user) {
        // 🚀【作業四核心調整】：預設狀態改為 true，免除金流卡關
        if ("ROLE_STUDENT".equalsIgnoreCase(user.getRole())) {
            user.setPaid(true); // 🌟 與前端及 AuthController 邏輯同步，預設為已付費
        } else {
            user.setPaid(true); // 管理員與老師預設為 true
        }
        user.setEnabled(true); // 預設帳號啟用

        // 🎯【核心修正】：幫新註冊的用戶自動初始化一個完美的 UserProfile 擺位資料
        if (user.getUserProfile() == null) {
            com.example.learningplatform.entity.UserProfile newProfile = new com.example.learningplatform.entity.UserProfile();
            // 1. 拿 username 當作預設真實姓名（避免畫面空白）
            newProfile.setFullName(user.getUsername());
            // 2. 預設其餘欄位，讓前端不會因為抓到 NULL 而顯示未連結
            newProfile.setBio("這名宇宙探險家非常神祕，尚未留下任何備忘錄...");
            newProfile.setPhoneNumber("尚未綁定聯絡電話");
            
            user.setUserProfile(newProfile);
        } else {
            // 如果前端有傳 profile 物件，但裡面的欄位是空的，也幫他做個預設保護
            if (user.getUserProfile().getFullName() == null || user.getUserProfile().getFullName().isEmpty()) {
                user.getUserProfile().setFullName(user.getUsername());
            }
            if (user.getUserProfile().getBio() == null || user.getUserProfile().getBio().isEmpty()) {
                user.getUserProfile().setBio("這名宇宙探險家非常神祕，尚未留下任何備忘錄...");
            }
            if (user.getUserProfile().getPhoneNumber() == null || user.getUserProfile().getPhoneNumber().isEmpty()) {
                user.getUserProfile().setPhoneNumber("尚未綁定聯絡電話");
            }
        }

        // 1. 先行將 User 核心帳據本體（連同 Cascade 進去的 UserProfile）寫入數據庫
        User savedUser = userRepository.save(user);

        // 🌟 核心修正：根據註冊的角色，智慧分流建立對應的實體
        if ("ROLE_STUDENT".equalsIgnoreCase(savedUser.getRole())) {
            
            // 2. 如果是學生，同步建立一個 Student 實體
            if (!studentRepository.existsById(savedUser.getId())) {
                entityManager.createNativeQuery("INSERT INTO students (id, name) VALUES (:id, :name)")
                        .setParameter("id", savedUser.getId())
                        .setParameter("name", savedUser.getUserProfile().getFullName()) // 🌟 改用 Profile 的姓名，同步更精準
                        .executeUpdate();
                System.out.println("🎓 [智慧分流] 偵測到學生身分，已透過 Native SQL 強制寫入 students 表格！");
            }
            
        } else if ("ROLE_TEACHER".equalsIgnoreCase(savedUser.getRole())) {
            
            if (!teacherRepository.existsById(savedUser.getId())) {
                
                String teacherName = savedUser.getUserProfile().getFullName();
                String expertise = "特聘全領域導師";
                
                // 1. 寫入 teachers 表格
                entityManager.createNativeQuery("INSERT INTO teachers (id, name, expertise) VALUES (:id, :name, :expertise)")
                        .setParameter("id", savedUser.getId())
                        .setParameter("name", teacherName)
                        .setParameter("expertise", expertise)
                        .executeUpdate();
                        
                System.out.println("⚔️ [智慧分流] 偵測到老師身分，已寫入 teachers 表格！");

                // 2. 回填更新 users 表格的 teacher_id 欄位
                entityManager.createNativeQuery("UPDATE users SET teacher_id = :teacherId WHERE id = :userId")
                        .setParameter("teacherId", savedUser.getId())
                        .setParameter("userId", savedUser.getId())
                        .executeUpdate();

                System.out.println("🔗 [聯動回填] 已成功將 users 表格中 ID=" + savedUser.getId() + " 的 teacher_id 欄位同步更新！");
                
                // 3. 建立一個 Teacher 擺位物件，並透過正確的 setTeacher 設回 User 實體中
                Teacher tempTeacher = new Teacher();
                tempTeacher.setId(savedUser.getId()); 
                
                savedUser.setTeacher(tempTeacher); 
            }
        }
        
        return savedUser;
    }

    @Transactional(readOnly = true)
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    @Transactional(readOnly = true)
    public User findUserById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Transactional
    public User updateUser(Long id, User userDetails) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        
        // 1. 同步基礎帳號屬性[cite: 6]
        user.setUsername(userDetails.getUsername());
        user.setEmail(userDetails.getEmail());
        user.setRole(userDetails.getRole());
        user.setEnabled(userDetails.isEnabled());
        user.setPaid(userDetails.isPaid());
        
        // 如果前台有帶新密碼，才進行覆寫[cite: 6]
        if (userDetails.getPassword() != null && !userDetails.getPassword().isEmpty()) {
            user.setPassword(userDetails.getPassword());
        }

        // 2. 🌟 深度融合聯動：檢查使否有更動 Profile 內的全名[cite: 6]
        if (userDetails.getUserProfile() != null) {
            if (user.getUserProfile() == null) {
                user.setUserProfile(userDetails.getUserProfile());
            } else {
                user.getUserProfile().setFullName(userDetails.getUserProfile().getFullName());
                user.getUserProfile().setPhoneNumber(userDetails.getUserProfile().getPhoneNumber());
                user.getUserProfile().setBio(userDetails.getUserProfile().getBio());
            }
            
            // 🚀 關鍵聯動 1：如果這名用戶是學生，當他改了 Profile 裡面的「全名」時，對應的 Students 表格 name 也要跟著改！[cite: 6]
            if ("ROLE_STUDENT".equalsIgnoreCase(user.getRole())) {
                Student student = studentRepository.findById(id).orElse(null);
                if (student != null) {
                    student.setName(userDetails.getUserProfile().getFullName());
                    studentRepository.save(student);
                }
            }
            
            // 🚀 關鍵聯動 2：如果這名用戶是老師，改了 Profile 的「全名」時，對應的 Teachers 表格 name 也要跟著變更！[cite: 6]
            if ("ROLE_TEACHER".equalsIgnoreCase(user.getRole())) {
                Teacher teacher = teacherRepository.findById(id).orElse(null);
                if (teacher != null) {
                    teacher.setName(userDetails.getUserProfile().getFullName());
                    teacherRepository.save(teacher);
                    System.out.println("⚔️ [連動改寫] 已同步變更老師名冊(teachers)中的姓名為: " + userDetails.getUserProfile().getFullName());
                }
            }
            
        } else {
            // 💡 額外保護：如果 userProfile 為空，但 Student 姓名需要同步維持[cite: 6]
            if (studentRepository.existsById(id)) {
                Student student = studentRepository.findById(id).orElse(null);
                if (student != null && !student.getName().equals(userDetails.getUsername())) {
                    student.setName(userDetails.getUsername());
                    studentRepository.save(student);
                }
            }
            
            // 💡 額外保護：如果解開關聯或為空時，老師名字維持與 username 一致[cite: 6]
            if (teacherRepository.existsById(id)) {
                Teacher teacher = teacherRepository.findById(id).orElse(null);
                if (teacher != null && !teacher.getName().equals(userDetails.getUsername())) {
                    teacher.setName(userDetails.getUsername());
                    teacherRepository.save(teacher);
                }
            }
        }
        
        // 3. 儲存並寫回資料庫[cite: 6]
        return userRepository.save(user);
    }
    
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username); 
    }
    
    // 🚨 ADMIN 專用功能 1：變更帳號啟用/停權狀態 (掛載 AOP 監控)[cite: 6]
    @Transactional
    public void updateUserStatus(Long id, boolean enabled) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("找不到該用戶"));
        user.setEnabled(enabled);
        userRepository.save(user);
    }
    
    // 🚨 ADMIN 專用功能 2：金流付款審核 (掛載 AOP 監控)[cite: 6]
    @Transactional
    public void updateUserPaymentStatus(Long id, boolean isPaid) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("找不到該用戶"));
        
        // 🎯 核心修正：直接呼叫 Java 變數或確實調用正確的變數[cite: 6]
        user.setPaid(isPaid); 
        
        // 💡 加強防護線：保險起見，同時在 updateUser 中也確保兩邊一致[cite: 6]
        userRepository.save(user);
    }
}