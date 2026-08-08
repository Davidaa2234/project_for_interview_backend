package com.example.learningplatform.controller;

import com.example.learningplatform.annotation.MonitorCrud; // AOP
import com.example.learningplatform.dto.UserDTO; // 🚀 引入 DTO
import com.example.learningplatform.entity.User;
import com.example.learningplatform.mapper.UserMapper; // 🚀 引入 Mapper
import com.example.learningplatform.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
//@CrossOrigin(origins = "http://localhost:5173") // 🚀 修改為明確的 React 埠號
public class AdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper; // 🚀 注入 Mapper 轉換元件

    @GetMapping("/users")
    @MonitorCrud(module = "安全後台", action = "審查全系統用戶名冊") // 🌟 監控敏感資料讀取
    public ResponseEntity<List<UserDTO>> getAllUsers() { // 🚀 修改回傳型態為 List<UserDTO>
        List<User> users = userService.findAllUsers();
        
        // 🚀 使用 Stream 將清單內的每一筆 User Entity 轉成安全的 UserDTO，隱蔽密碼欄位
        List<UserDTO> dtoList = users.stream()
                .map(userMapper::toDto)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(dtoList);
    }

    @PutMapping("/users/{id}/status")
    @MonitorCrud(module = "安全後台", action = "變更用戶帳戶停權/啟用狀態") // 🌟 監控狀態變更
    public ResponseEntity<String> toggleUserStatus(@PathVariable Long id, @RequestParam boolean enabled) {
        userService.updateUserStatus(id, enabled);
        return ResponseEntity.ok("該用戶的啟用狀態已成功變更為: " + enabled);
    }

    @PutMapping("/users/{id}/payment")
    @MonitorCrud(module = "安全後台", action = "手動審核學生金流已付費狀態") // 🌟 監控金流變更
    public ResponseEntity<String> toggleUserPayment(@PathVariable Long id, @RequestParam boolean isPaid) {
        userService.updateUserPaymentStatus(id, isPaid);
        return ResponseEntity.ok("該學生的付費開通狀態已變更為: " + isPaid);
    }
    
    @PostMapping("/users")
    @MonitorCrud(module = "安全後台", action = "開拓全站全新人員憑證與特權矩矩阵")
    public ResponseEntity<String> createUser(@RequestBody java.util.Map<String, Object> payload) {
        
        System.out.println("🚀 [帝國中央控制台] 收到全新開拓人員資料: " + payload);
        
        try {
            String username = (String) payload.get("username");
            String password = (String) payload.get("password");
            String role = (String) payload.get("role");
            String email = (String) payload.get("email");
            String fullName = (String) payload.get("fullName"); // 🌟 提取前端傳過來的真實姓名
            
            if (userService.findByUsername(username).isPresent()) {
                return ResponseEntity.status(400).body("開拓失敗：該星際帳號已被佔用！");
            }
            
            // 封裝核心 User 物件
            User newUser = new User();
            newUser.setUsername(username);
            newUser.setPassword(password);
            newUser.setRole(role);
            newUser.setEmail(email);
            
            // 🎯 關鍵連動：建立一個 UserProfile 實體並把真實姓名塞進去
            com.example.learningplatform.entity.UserProfile profile = new com.example.learningplatform.entity.UserProfile();
            profile.setFullName(fullName);
            newUser.setUserProfile(profile); // 綁定給 User
            
            // ⚡ 直接調用升級後的 saveUser，會自動觸發 Student/Teacher 智慧分流！
            userService.saveUser(newUser); 
            
            return ResponseEntity.ok("全新原力憑證已成功寫入星系數據庫！");
        } catch (Exception e) {
            System.err.println("❌ 寫入 SQL 異常: " + e.getMessage());
            return ResponseEntity.status(500).body("寫入數據庫時發生崩潰: " + e.getMessage());
            }
        }
    
 // ==================== 🌟 核心新增：管理員強制覆寫會員全盤資料 ====================
    @PutMapping("/users/{id}")
    @MonitorCrud(module = "安全後台", action = "管理員全面修正用戶核心矩陣與 Profile") // 🚀 連動你的 AOP 監控
    public ResponseEntity<?> adminUpdateUser(@PathVariable Long id, @RequestBody User userDetails) {
        try {
            System.out.println("🔧 [帝國中央控制台] 收到管理員變更用戶 ID: " + id + " 的請求");
            
            // 🚀 直接調用你原本就寫好、功能超強大的 updateUser 方法！
            // 它會自動幫你處理基礎帳號屬性、密碼覆寫，以及聯動修改 Profile 和 Student 姓名！
            User updatedUser = userService.updateUser(id, userDetails);
            
            return ResponseEntity.ok(updatedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body("修改失敗：" + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("系統矩陣崩潰：" + e.getMessage());
        }
    }
    
}