package com.example.learningplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private Long id;
    private String username;
    private String email;
    private String role;
    private boolean enabled;
 // 🎯 核心關鍵：DTO 必須宣告這個欄位，否則轉成 JSON 時這筆資料會直接蒸發！
    private boolean isPaid; 
    
    // 如果你底下有其他關聯 DTO（例如 userProfile），請維持原樣
    private Object userProfile;
}