package com.example.learningplatform.config;

import java.lang.annotation.*;

@Target(ElementType.METHOD)          // 規定只能貼在 Method 上
@Retention(RetentionPolicy.RUNTIME)  // 讓 AOP 在執行期能讀取到它
public @interface UserActionLog {
    String value() default "";       // 用來傳入操作說明，例如 "執行線上選課"
}