package com.example.learningplatform.mapper;

import com.example.learningplatform.entity.User;
import com.example.learningplatform.dto.UserDTO;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    /**
     * 將 User Entity 轉換為乾淨、安全的 UserDTO
     */
    public UserDTO toDto(User user) {
        if (user == null) {
            return null;
        }
        
        UserDTO userDTO = new UserDTO();
        userDTO.setId(user.getId());
        userDTO.setUsername(user.getUsername());
        userDTO.setEmail(user.getEmail());
        userDTO.setRole(user.getRole());
        userDTO.setEnabled(user.isEnabled());
        userDTO.setPaid(user.isPaid());
        
     // 🚀【全線對齊修正】：將 User 的 userProfile 實體成功灌入 DTO 傳向前端！
        userDTO.setUserProfile(user.getUserProfile());
        
        return userDTO;
    }
}