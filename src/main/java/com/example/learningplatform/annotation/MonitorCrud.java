package com.example.learningplatform.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MonitorCrud {
    String module() default ""; // 模組名稱：如 "用戶管理", "智能選課中心"
    String action() default ""; // 操作類型：如 "新增", "修改", "刪除", "查詢"
}