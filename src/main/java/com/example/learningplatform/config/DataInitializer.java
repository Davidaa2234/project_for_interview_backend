package com.example.learningplatform.config;

import com.example.learningplatform.entity.*;
import com.example.learningplatform.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import jakarta.transaction.Transactional;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired private UserRepository userRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private CourseRepository courseRepository;

    @Override
    @Transactional // 確保多對多與外鍵關聯在同一個事務中順利完成
    public void run(String... args) throws Exception {
        
        // 為了避免重複寫入，如果發現 Users 已經有資料，就直接跳過
        if (userRepository.count() > 0) {
            System.out.println("====== [DataInitializer] 資料庫已有資料，跳過初始化 ======");
            return;
        }

        System.out.println("====== [DataInitializer] 開始執行三位一體安全初始化 ======");

        // ==========================================
        // 1. 建立講師本體資料 (Teachers)
        // ==========================================
        Teacher vincent = new Teacher();
        vincent.setName("Vincent Tuan");
        vincent.setExpertise("JavaOCP 認證、JavaWeb開發、Java企業框架");

        Teacher eric = new Teacher();
        eric.setName("Eric Chen");
        eric.setExpertise("JavaWeb開發 、JavaWeb企業框架");

        Teacher alice = new Teacher();
        alice.setName("Alice Wang");
        alice.setExpertise("JavaOCP 認證、JavaOCP考題衝刺班");

        teacherRepository.saveAll(List.of(vincent, eric, alice));

        // ==========================================
        // 2. 建立使用者帳號 (Users) 並綁定對應的 Profile 與 Teacher
        // ==========================================
        
        // 🧑‍🎓 學生 A：Bob Lee
        User uBob = new User();
        uBob.setUsername("bob_lee");
        uBob.setEmail("bob@example.com");
        uBob.setPassword("123456");
        uBob.setRole("ROLE_STUDENT");
        uBob.setEnabled(true);
        uBob.setPaid(true);
        uBob.setUserProfile(new UserProfile("Bob Lee", "0922-111222", "熱血的 Java 絕地學徒 A"));

        // 🧑‍🎓 學生 B：David (名稱全面對齊 David，不再中英混雜)
        User uDavid = new User();
        uDavid.setUsername("David");
        uDavid.setEmail("david@example.com");
        uDavid.setPassword("123456");
        uDavid.setRole("ROLE_STUDENT");
        uDavid.setEnabled(true);
        uDavid.setPaid(true);
        uDavid.setUserProfile(new UserProfile("David Lin", "0912-345678", "專注於前端與後端融合的學徒 B"));

        // 🧑‍🎓 學生 C：Mary (未繳費)
        User uMary = new User();
        uMary.setUsername("Mary");
        uMary.setEmail("mary@example.com");
        uMary.setPassword("123456");
        uMary.setRole("ROLE_STUDENT");
        uMary.setEnabled(true);
        uMary.setPaid(false); // 測試未繳費擋修邏輯
        uMary.setUserProfile(new UserProfile("Mary Wang", "0911-345678", "原力覺醒中，目前餘額不足$$"));

        // 👑 系統管理員：admin (補上專屬 Profile，拒絕複製品)
        User uAdmin = new User();
        uAdmin.setUsername("admin");
        uAdmin.setEmail("admin@platform.com");
        uAdmin.setPassword("admin123");
        uAdmin.setRole("ROLE_ADMIN");
        uAdmin.setEnabled(true);
        uAdmin.setPaid(true);
        uAdmin.setUserProfile(new UserProfile("最高管理員", "0900-000000", "掌控中央核心數據庫的終端領主"));

        // ⚔️ 老師 1：Vincent
        User uTeacher1 = new User();
        uTeacher1.setUsername("vincent_tuan");
        uTeacher1.setEmail("vincent@platform.com");
        uTeacher1.setPassword("teacher123");
        uTeacher1.setRole("ROLE_TEACHER");
        uTeacher1.setEnabled(true);
        uTeacher1.setPaid(true);
        uTeacher1.setTeacher(vincent);
        uTeacher1.setUserProfile(new UserProfile("Vincent Tuan", "0900-111111", "資深 Java 核心講師"));

        // ⚔️ 老師 2：Eric
        User uTeacher2 = new User();
        uTeacher2.setUsername("eric_chen");
        uTeacher2.setEmail("eric@platform.com");
        uTeacher2.setPassword("teacher123");
        uTeacher2.setRole("ROLE_TEACHER");
        uTeacher2.setEnabled(true);
        uTeacher2.setPaid(true);
        uTeacher2.setTeacher(eric);
        uTeacher2.setUserProfile(new UserProfile("Eric Chen", "0900-222222", "企業級框架實戰專家"));

        // ⚔️ 老師 3：Alice
        User uTeacher3 = new User();
        uTeacher3.setUsername("alice_wang");
        uTeacher3.setEmail("alice@platform.com");
        uTeacher3.setPassword("teacher123");
        uTeacher3.setRole("ROLE_TEACHER");
        uTeacher3.setEnabled(true);
        uTeacher3.setPaid(true);
        uTeacher3.setTeacher(alice);
        uTeacher3.setUserProfile(new UserProfile("Alice Wang", "0900-333333", "JavaOCP 金牌認證教練"));

        // 🚀 核心保存：因為 User 對 UserProfile 設定了 CascadeType.ALL，這裡儲存時會自動生成完全一致的 ID！
        userRepository.saveAll(List.of(uBob, uDavid, uMary, uAdmin, uTeacher1, uTeacher2, uTeacher3));

        // ==========================================
        // 3. 透過動態生成的安全 ID 建立學員關聯表 (Students)
        // ==========================================
        Student studentBob = new Student(uBob.getId(), uBob.getUserProfile().getFullName());
        Student studentDavid = new Student(uDavid.getId(), uDavid.getUserProfile().getFullName());
        Student studentMary = new Student(uMary.getId(), uMary.getUserProfile().getFullName());

        studentRepository.saveAll(List.of(studentBob, studentDavid, studentMary));

        // ==========================================
        // 4. 建立課程 (Courses) 並指派給學員
        // ==========================================
        Course c1 = new Course(); c1.setTitle("JavaOCP基礎班"); c1.setPrice(30000.0); c1.setTeacher(vincent);
        Course c2 = new Course(); c2.setTitle("JavaWeb實戰"); c2.setPrice(40000.0); c2.setTeacher(vincent);
        Course c3 = new Course(); c3.setTitle("Java企業框架"); c3.setPrice(60000.0); c3.setTeacher(vincent);
        Course c4 = new Course(); c4.setTitle("JavaOCP考題衝刺班"); c4.setPrice(15000.0); c4.setTeacher(alice);
        Course c5 = new Course(); c5.setTitle("Java進階設計模式"); c5.setPrice(30000.0); c5.setTeacher(alice);
        Course c6 = new Course(); c6.setTitle("Spring Boot微服務"); c6.setPrice(30000.0); c6.setTeacher(eric);

        courseRepository.saveAll(List.of(c1, c2, c3, c4, c5, c6));

        // 🧑‍🎓 建立多對多選課映射
        studentBob.getCourses().add(c1);
        studentBob.getCourses().add(c2);
        studentBob.getCourses().add(c3);

        studentDavid.getCourses().add(c4);
        studentDavid.getCourses().add(c6);

        // 儲存學員選課最終狀態
        studentRepository.saveAll(List.of(studentBob, studentDavid));
        
        System.out.println("====== [DataInitializer] 三位一體安全配對成功，複製人防護盾已開啟！ ======");
    }
}