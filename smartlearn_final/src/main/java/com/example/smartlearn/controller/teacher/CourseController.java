package com.example.smartlearn.controller.teacher;


import com.example.smartlearn.model.Course;
import com.example.smartlearn.repository.CourseRepository;
import com.example.smartlearn.service.teacher.CourseService;
import com.example.smartlearn.util.UserContextUtil;
import com.example.smartlearn.repository.KnowledgePointRepository;
import com.example.smartlearn.repository.KnowledgePointResourceRepository;
import com.example.smartlearn.repository.TaskRepository;
import com.example.smartlearn.repository.Task_ResourceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final CourseService courseService;
    private final CourseRepository courseRepository;
    private final KnowledgePointRepository knowledgePointRepository;
    private final KnowledgePointResourceRepository knowledgePointResourceRepository;
    private final TaskRepository taskRepository;
    private final Task_ResourceRepository task_ResourceRepository;
    @Autowired
    public CourseController(CourseService courseService, CourseRepository courseRepository,
                            KnowledgePointRepository knowledgePointRepository,
                            KnowledgePointResourceRepository knowledgePointResourceRepository,
                            TaskRepository taskRepository,
                            Task_ResourceRepository task_ResourceRepository) {
        this.courseService = courseService;
        this.courseRepository = courseRepository;
        this.knowledgePointRepository = knowledgePointRepository;
        this.knowledgePointResourceRepository = knowledgePointResourceRepository;
        this.taskRepository = taskRepository;
        this.task_ResourceRepository = task_ResourceRepository;
    }

    @PostMapping
    public ResponseEntity<Course> createCourse(
            @RequestBody Course course,
            @RequestParam(required = false) Long teacherId) {
        // 详细日志
        System.out.println("=== 创建课程 ===");
        System.out.println("DEBUG - 请求参数中的teacherId: " + teacherId);
        System.out.println("DEBUG - 请求头X-Teacher-Id: " + UserContextUtil.getCurrentTeacherId());
        System.out.println("DEBUG - 课程对象中的teacherId: " + course.getTeacherId());
        
        // 优先级：请求头 > 请求参数 > 课程对象中的teacherId
        Long currentTeacherId = null;
        
        // 1. 优先从请求头获取
        Long headerTeacherId = UserContextUtil.getCurrentTeacherId();
        if (headerTeacherId != null) {
            currentTeacherId = headerTeacherId;
            System.out.println("INFO - 使用请求头X-Teacher-Id中的teacherId: " + currentTeacherId);
        }
        // 2. 如果没有请求头，使用请求参数
        else if (teacherId != null) {
            currentTeacherId = teacherId;
            System.out.println("INFO - 使用请求参数中的teacherId: " + currentTeacherId);
        }
        // 3. 如果都没有，尝试使用课程对象中的teacherId（向后兼容，但不推荐）
        else if (course.getTeacherId() != null) {
            currentTeacherId = course.getTeacherId();
            System.out.println("WARN - 使用课程对象中的teacherId（建议使用请求头或请求参数）: " + currentTeacherId);
        }
        
        // 如果所有方式都无法获取teacherId，返回错误
        if (currentTeacherId == null) {
            System.out.println("ERROR - 无法获取teacherId：请求头、请求参数和课程对象中都不存在");
            return ResponseEntity.status(400)
                    .body(null); // 返回400，但可以添加错误信息
        }
        
        // 如果请求参数和请求头都存在但不匹配，使用请求头（更安全）
        if (teacherId != null && headerTeacherId != null && !headerTeacherId.equals(teacherId)) {
            System.out.println("WARN - 请求参数中的teacherId(" + teacherId + 
                ")与请求头中的teacherId(" + headerTeacherId + ")不匹配，使用请求头中的值");
            currentTeacherId = headerTeacherId;
        }
        
        // 确保使用正确的teacherId
        course.setTeacherId(currentTeacherId);
        System.out.println("DEBUG - 最终使用的教师ID: " + currentTeacherId);
        System.out.println("===================");
        
        return ResponseEntity.ok(courseService.createCourse(course));
    }

    @GetMapping
    public ResponseEntity<List<Course>> getAllCourses() {
        return ResponseEntity.ok(courseService.getAllCourses());
    }
//@GetMapping("/{teacherId}")
//public ResponseEntity<List<Course>> getByTeacherCourse(@PathVariable Long teacherId) {
//        return ResponseEntity.ok(courseService.getCoursesByTeacher(teacherId));
//}
    @GetMapping("/{courseId}")
    public ResponseEntity<Course> getCourseById(@PathVariable Long courseId) {
        return courseService.getCourseById(courseId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/teacher/{teacherId}")
    public ResponseEntity<List<Course>> getCoursesByTeacher(@PathVariable Long teacherId) {
        return ResponseEntity.ok(courseService.getCoursesByTeacher(teacherId));
    }

    @PutMapping("/{courseId}")
    public ResponseEntity<Course> updateCourse(
            @PathVariable Long courseId,
            @RequestBody Course updatedCourse) {
        return ResponseEntity.ok(courseService.updateCourse(courseId, updatedCourse));
    }

    @DeleteMapping("/{courseId}")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long courseId) {
        try {
            knowledgePointResourceRepository.deleteAllByCourseId(courseId);
            task_ResourceRepository.deleteByCourseId(courseId);
            taskRepository.deleteByCourseId(courseId);

            knowledgePointRepository.deleteAllByCourseId(courseId);  // 确保此方法有@Transactional和@Modifying
            System.out.println("删除知识点成功");

            courseService.deleteCourse(courseId);  // 确保删除课程的实现正确

            System.out.println("删除课程成功");
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    // 在CourseController.java中添加

    @GetMapping("/teacher/{teacherId}/paged")
    public ResponseEntity<Map<String, Object>> getTeacherCoursesPaged(
            @PathVariable Long teacherId,
            @RequestParam(defaultValue = "0") String pageStr,
            @RequestParam(defaultValue = "10") String sizeStr) {

        // 处理无效参数
        int requestedPage;
        try {
            requestedPage = Math.max(0, Integer.parseInt(pageStr));
        } catch (NumberFormatException e) {
            requestedPage = 0;
        }
        int page = requestedPage > 0 ? requestedPage - 1 : 0;

        int size;
        try {
            size = Math.min(100, Math.max(1, Integer.parseInt(sizeStr)));
        } catch (NumberFormatException e) {
            size = 10;
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Course> courses = courseRepository.findByTeacherId(teacherId, pageable);

        // 分页边界检查（本地版本功能）
        if (page >= courses.getTotalPages() && courses.getTotalPages() > 0) {
            int lastPageIndex = courses.getTotalPages() - 1;
            pageable = PageRequest.of(lastPageIndex, size);
            courses = courseRepository.findByTeacherId(teacherId, pageable);
        }

        // 使用增强的分页响应（包含空结果处理）
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildPagedResponse(courses, requestedPage == 0 ? 1 : requestedPage, size));
    }

    /**
     * 搜索教师课程（带分页）
     */
    @GetMapping("/teacher/{teacherId}/search")
    public ResponseEntity<Map<String, Object>> searchTeacherCourses(
            @PathVariable Long teacherId,
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        int requestedPage = Math.max(0, page);
        PageRequest pageable = PageRequest.of(Math.max(0, requestedPage > 0 ? requestedPage - 1 : 0), size);

        // 自定义查询方法
        Page<Course> coursePage = courseRepository.findByTeacherIdAndKeyword(
                teacherId,
                query.toLowerCase(),
                pageable
        );

        // 分页边界检查（本地版本功能）
        if (page >= coursePage.getTotalPages() && coursePage.getTotalPages() > 0) {
            int lastPageIndex = coursePage.getTotalPages() - 1;
            pageable = PageRequest.of(lastPageIndex, size);
            coursePage = courseRepository.findByTeacherIdAndKeyword(
                    teacherId,
                    query.toLowerCase(),
                    pageable
            );
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildPagedResponse(coursePage, requestedPage == 0 ? 1 : requestedPage, size));
    }

    private Map<String, Object> buildPagedResponse(Page<Course> pageData, int currentPageOneBased, int size) {
        Map<String, Object> body = new HashMap<>();
        List<Course> content = pageData.getContent();

        body.put("content", content);
        body.put("records", content); // 兼容 Ant Design Table 期望字段
        body.put("list", content); // 兼容部分前端命名
        body.put("data", content);
        body.put("page", currentPageOneBased);
        body.put("current", currentPageOneBased);
        body.put("size", size);
        body.put("pageSize", size);
        body.put("pageNum", currentPageOneBased);
        body.put("pageIndex", currentPageOneBased - 1);
        body.put("totalElements", pageData.getTotalElements());
        body.put("total", pageData.getTotalElements());
        body.put("totalPages", pageData.getTotalPages());
        body.put("pages", pageData.getTotalPages());
        body.put("hasNext", pageData.hasNext());
        body.put("hasPrevious", pageData.hasPrevious());
        body.put("empty", pageData.isEmpty());
        body.put("timestamp", LocalDateTime.now());
        return body;
    }
}