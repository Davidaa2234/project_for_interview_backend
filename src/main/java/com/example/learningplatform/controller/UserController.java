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
@RequestMapping("/api/users")
//@CrossOrigin(origins = "http://localhost:5173") // 🚀 修改為明確的 React 埠號
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper; // 🚀 注入 Mapper 轉換元件

    @PostMapping
    @MonitorCrud(module = "用戶中心", action = "後台管理員強制建立帳戶")
    public ResponseEntity<UserDTO> createUser(@RequestBody User user) {
        User savedUser = userService.saveUser(user);
        // 🚀 禁止直接回傳 Entity，透過 mapper 轉成安全的 UserDTO 後回傳
        return ResponseEntity.ok(userMapper.toDto(savedUser));
    }

    @DeleteMapping("/{id}")
    @MonitorCrud(module = "用戶中心", action = "註銷/刪除系統用戶帳號")
    public ResponseEntity<String> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok("User deleted successfully with id: " + id);
    }

    @GetMapping
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        List<User> users = userService.findAllUsers();
        // 🚀 使用 Stream 將清單內的每一筆 Entity 轉成 DTO，全面防漏密碼
        List<UserDTO> dtoList = users.stream()
                .map(userMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtoList);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long id) {
        User user = userService.findUserById(id);
        if (user != null) {
            // 🚀 轉成安全的 UserDTO
            return ResponseEntity.ok(userMapper.toDto(user));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{id}")
    @MonitorCrud(module = "用戶中心", action = "修改用戶基本資料或通行密碼")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long id, @RequestBody User userDetails) {
        try {
            User updatedUser = userService.updateUser(id, userDetails);
            // 🚀 轉成安全的 UserDTO
            return ResponseEntity.ok(userMapper.toDto(updatedUser));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    
}