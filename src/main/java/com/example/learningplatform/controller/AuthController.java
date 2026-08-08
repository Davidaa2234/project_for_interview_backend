package com.example.learningplatform.controller;

import com.example.learningplatform.annotation.MonitorCrud;
import com.example.learningplatform.dto.LoginRequestDTO;
import com.example.learningplatform.dto.LoginResponseDTO;
import com.example.learningplatform.dto.UserDTO;
import com.example.learningplatform.entity.User;
import com.example.learningplatform.mapper.UserMapper;
import com.example.learningplatform.repository.UserRepository;
import com.example.learningplatform.service.JwtService;
import com.example.learningplatform.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth") 
//@CrossOrigin(origins = "http://localhost:5173") // 🚀 修改為明確的 React 埠號，解決跨網域安全阻擋
public class AuthController {

    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtService jwtService;
    @Autowired private UserMapper userMapper; // 🚀 注入 Mapper 轉換元件

    @PostMapping("/register")
    @MonitorCrud(module = "認證關卡", action = "外部訪客自主申請註冊學生帳號")
    public ResponseEntity<?> register(@RequestBody User user) {
        // 🔒【安全第一防線】：這是公開註冊管道，若企圖填寫老師或管理員角色，立刻回傳 403 拒絕
        if (user.getRole() != null && 
           (user.getRole().equalsIgnoreCase("ROLE_ADMIN") || user.getRole().equalsIgnoreCase("ADMIN") || 
            user.getRole().equalsIgnoreCase("ROLE_TEACHER") || user.getRole().equalsIgnoreCase("TEACHER"))) {
            
            // ❌ 攔截非法升權：提示必須由管理員至後台建立
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("錯誤 ❌：您無權在此公開管道建立管理員或老師帳號！該操作必須由系統管理員於後台手動建立。");
        }
        
        // 確保此公開通道進來的只能是學生
        user.setRole("ROLE_STUDENT");
        user.setPaid(true); // 預設公開註冊的學生為已開通/已付費狀態
        User savedUser = userService.saveUser(user);
        
        // 🚀 深化架構：禁止回傳 Entity，透過 mapper 轉成乾淨安全的 UserDTO 後回傳
        return ResponseEntity.ok(userMapper.toDto(savedUser));
    }

    @PostMapping("/login")
    @MonitorCrud(module = "認證關卡", action = "使用者嘗試登入系統並核發護照")
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO loginRequest) { // 🚀 改用強型別的 LoginRequestDTO 接收
        String username = loginRequest.getUsername();
        String password = loginRequest.getPassword();

        // 比對資料庫帳密
        User user = userRepository.findAll().stream()
                .filter(u -> u.getUsername().equals(username) && u.getPassword().equals(password))
                .findFirst()
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(401).body("帳號或密碼錯誤，拒絕核發護照！");
        }
        if (!user.isEnabled()) {
            return ResponseEntity.status(403).body("登入失敗 ❌：您的帳號已被系統管理員停權凍結！");
        }

        // 登入成功，簽發 JWT Token 護照
        String token = jwtService.generateToken(user.getUsername(), user.getRole());

     // 🚀 【核心對齊修正】：把 user.getId() 真正灌入 DTO 的第一格參數中！
        LoginResponseDTO response = new LoginResponseDTO(user.getId(), token, user.getUsername(), user.getRole());
        return ResponseEntity.ok(response);
    }
}