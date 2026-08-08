package com.example.learningplatform.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseDTO {
	// 🎯 核心新增：讓這個 DTO 能夠承接並傳遞用戶的真正 ID 給 React 前端
    private Long id;
    private String token;
    private String username;
    private String role;
    
    
}