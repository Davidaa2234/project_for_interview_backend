package com.example.learningplatform.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SelectionMonitorDTO {
    private Long courseId;
    private String courseTitle;
    private String teacherName;
    private int studentCount;          // 🎯 單門課程選課人數計數器
    private List<StudentInfo> students; // 🎯 選該門課的學生清單

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StudentInfo {
        private Long studentId;
        private String studentName;
    }
}