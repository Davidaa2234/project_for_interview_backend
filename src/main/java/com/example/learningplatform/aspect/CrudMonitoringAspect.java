package com.example.learningplatform.aspect;

import com.example.learningplatform.annotation.MonitorCrud;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.lang.reflect.Method;
import java.util.Arrays;

@Aspect
@Component
public class CrudMonitoringAspect {

    // 攔截所有標有 @MonitorCrud 註解的方法
    @Pointcut("@annotation(com.example.learningplatform.annotation.MonitorCrud)")
    public void annotatedMethods() {}

    @Around("annotatedMethods()")
    public Object monitorCrudOperations(ProceedingJoinPoint joinPoint) throws Throwable {
        // 獲取方法簽章與註解資訊
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        MonitorCrud monitorCrud = method.getAnnotation(MonitorCrud.class);

        String module = monitorCrud.module();
        String action = monitorCrud.action();
        String methodName = method.getName();
        String argsString = Arrays.toString(joinPoint.getArgs());

        // 🌟 核心優化：動態從 Spring Security 上下文撈取當前登入者名稱
        String currentUsername = "系統背景/未登入訪客";
        if (SecurityContextHolder.getContext().getAuthentication() != null && 
            SecurityContextHolder.getContext().getAuthentication().isAuthenticated()) {
            currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        }

        // 如果目前是匿名使用者 (anonymousUser)，將其美化為未登入訪客
        if ("anonymousUser".equals(currentUsername)) {
            currentUsername = "未登入訪客";
        }

        System.out.println("==========================================================================================");
        System.out.println("[AOP 監控啟動] 操作人員: 【" + currentUsername + "】 | 模組: 【" + module + "】 | 項目: [" + action + "]");
        System.out.println("[AOP 監控詳情] 執行方法: " + methodName + " | 接收參數: " + argsString);
        System.out.println("------------------------------------------------------------------------------------------");

        long startTime = System.currentTimeMillis();
        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Throwable throwable) {
            long duration = System.currentTimeMillis() - startTime;
            System.out.println("[AOP 監控結束] ❌ 執行異常! 耗時: " + duration + " 毫秒 | 異常訊息: " + throwable.getMessage());
            System.out.println("==========================================================================================");
            throw throwable;
        }
        
        long duration = System.currentTimeMillis() - startTime;
        System.out.println("[AOP 監控結束] 📋 使用者【" + currentUsername + "】操作成功! 總耗時: " + duration + " 毫秒");
        System.out.println("==========================================================================================");

        return result;
    }
}