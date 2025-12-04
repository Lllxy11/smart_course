package com.example.smartlearn.dto;

public class StudentDTO {
    private Long studentId;
    private String studentName;
    private String className; // ✅ 新增：班级名称
    // 可以添加其他需要的字段

    // Constructors, getters and setters
    public StudentDTO(Long studentId, String studentName) {
        this.studentId = studentId;
        this.studentName = studentName;
    }

    // ✅ 新增：包含className的构造函数
    public StudentDTO(Long studentId, String studentName, String className) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.className = className;
    }

    // Getters and setters
    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    // ✅ 新增：className的getter和setter
    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }
}
