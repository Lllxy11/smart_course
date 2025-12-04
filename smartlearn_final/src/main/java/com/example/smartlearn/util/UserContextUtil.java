package com.example.smartlearn.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户上下文工具类
 * 用于从请求中获取当前用户信息
 */
public class UserContextUtil {

    /**
     * 从请求头获取当前教师ID
     * 请求头名称：X-Teacher-Id
     * 
     * @return 教师ID，如果不存在则返回null
     */
    public static Long getCurrentTeacherId() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            System.out.println("DEBUG - UserContextUtil: 无法获取HttpServletRequest");
            return null;
        }
        
        String teacherIdStr = request.getHeader("X-Teacher-Id");
        if (teacherIdStr == null || teacherIdStr.trim().isEmpty()) {
            // 打印所有请求头，帮助调试
            System.out.println("DEBUG - UserContextUtil: 未找到请求头X-Teacher-Id");
            System.out.println("DEBUG - UserContextUtil: 所有请求头: " + getAllHeaders(request));
            return null;
        }
        
        try {
            Long teacherId = Long.parseLong(teacherIdStr.trim());
            System.out.println("DEBUG - UserContextUtil: 从请求头获取到teacherId: " + teacherId);
            return teacherId;
        } catch (NumberFormatException e) {
            System.out.println("ERROR - UserContextUtil: 请求头X-Teacher-Id格式错误: " + teacherIdStr);
            return null;
        }
    }
    
    /**
     * 获取所有请求头（用于调试）
     */
    private static String getAllHeaders(HttpServletRequest request) {
        StringBuilder headers = new StringBuilder();
        request.getHeaderNames().asIterator().forEachRemaining(headerName -> {
            headers.append(headerName).append(": ").append(request.getHeader(headerName)).append(", ");
        });
        return headers.toString();
    }

    /**
     * 从请求头获取当前用户ID
     * 请求头名称：X-User-Id
     * 
     * @return 用户ID，如果不存在则返回null
     */
    public static Long getCurrentUserId() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return null;
        }
        
        String userIdStr = request.getHeader("X-User-Id");
        if (userIdStr == null || userIdStr.trim().isEmpty()) {
            return null;
        }
        
        try {
            return Long.parseLong(userIdStr.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 从请求参数获取教师ID（向后兼容）
     * 优先使用请求头，如果没有则使用请求参数
     * 
     * @param requestParamTeacherId 请求参数中的teacherId
     * @return 教师ID
     */
    public static Long getTeacherId(Long requestParamTeacherId) {
        Long headerTeacherId = getCurrentTeacherId();
        if (headerTeacherId != null) {
            return headerTeacherId;
        }
        return requestParamTeacherId;
    }

    /**
     * 验证请求参数中的teacherId是否与当前用户匹配
     * 
     * @param requestParamTeacherId 请求参数中的teacherId
     * @return true如果匹配或无法验证，false如果不匹配
     */
    public static boolean validateTeacherId(Long requestParamTeacherId) {
        Long currentTeacherId = getCurrentTeacherId();
        if (currentTeacherId == null) {
            // 如果无法从请求头获取，则允许使用请求参数（向后兼容）
            return true;
        }
        return currentTeacherId.equals(requestParamTeacherId);
    }

    /**
     * 获取当前HTTP请求
     */
    private static HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        return attributes.getRequest();
    }
}


