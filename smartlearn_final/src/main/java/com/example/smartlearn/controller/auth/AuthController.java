package com.example.smartlearn.controller.auth;

import com.example.smartlearn.dto.request.LoginRequest;
import com.example.smartlearn.dto.request.UserRegistrationRequest;
import com.example.smartlearn.dto.response.LoginResponse;
import com.example.smartlearn.exception.AccountAlreadyExistsException;
import com.example.smartlearn.exception.InvalidRoleException;
import com.example.smartlearn.service.auth.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.authenticate(request));
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody UserRegistrationRequest registrationRequest) {
        String requestId = java.util.UUID.randomUUID().toString();
        try {
            // 添加请求参数验证日志
            System.out.println("========== 注册请求开始 [RequestId: " + requestId + "] ==========");
            System.out.println("注册请求参数: account=" + registrationRequest.getAccount() + 
                    ", role=" + registrationRequest.getRole() + 
                    ", studentId=" + registrationRequest.getStudentId() + 
                    ", name=" + registrationRequest.getName() +
                    ", className=" + registrationRequest.getClassName() +
                    ", password=" + (registrationRequest.getPassword() != null ? "***" : "null"));
            
            // 检查请求对象是否为null
            if (registrationRequest == null) {
                System.out.println("========== 错误: 请求对象为null ==========");
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "请求数据不能为空",
                        "errorCode", "NULL_REQUEST"
                ));
            }
            
            // 检查关键字段
            if (registrationRequest.getAccount() == null) {
                System.out.println("========== 错误: account为null ==========");
            }
            if (registrationRequest.getRole() == null) {
                System.out.println("========== 错误: role为null ==========");
            }
            if (registrationRequest.getStudentId() == null && "student".equals(registrationRequest.getRole())) {
                System.out.println("========== 错误: studentId为null（学生注册） ==========");
            }
            if (registrationRequest.getName() == null) {
                System.out.println("========== 错误: name为null ==========");
            }
            
            authService.register(registrationRequest);
            
            System.out.println("========== 注册成功 [RequestId: " + requestId + "] ==========");
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("message", "注册成功");
            response.put("requestId", requestId);
            System.out.println("返回响应: " + response);
            System.out.println("响应状态码: 200 OK [RequestId: " + requestId + "]");
            return ResponseEntity.ok()
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .header("X-Request-Id", requestId)
                    .body(response);
        } catch (AccountAlreadyExistsException e) {
            System.out.println("========== 注册失败: 账号已存在 [RequestId: " + requestId + "] ==========");
            System.out.println("错误信息: " + e.getMessage());
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("errorCode", "ACCOUNT_EXISTS");
            errorResponse.put("requestId", requestId);
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .header("X-Request-Id", requestId)
                    .body(errorResponse);
        } catch (InvalidRoleException e) {
            System.out.println("========== 注册失败: 无效角色 ==========");
            System.out.println("错误信息: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage(),
                    "errorCode", "INVALID_ROLE"
            ));
        } catch (IllegalArgumentException e) {
            System.out.println("========== 注册失败: 参数错误 ==========");
            System.out.println("错误信息: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage(),
                    "errorCode", "INVALID_PARAMETER"
            ));
        } catch (Exception e) {
            System.out.println("========== 注册失败: 未知错误 ==========");
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "注册失败：" + e.getMessage(),
                    "errorCode", "INTERNAL_ERROR"
            ));
        }
    }
}