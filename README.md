# Smart Course - 智能课程学习系统

一个基于 Spring Boot 和 Vue 3 的智能在线教育平台，支持课程管理、知识点图谱、智能组卷、作业批改、学习分析等功能。

## 📋 目录

- [项目简介](#项目简介)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [功能特性](#功能特性)
- [配置说明](#配置说明)
- [常见问题](#常见问题)
- [开发指南](#开发指南)

## 🎯 项目简介

Smart Course 是一个智能化的在线教育平台，为教师和学生提供完整的教学和学习解决方案。系统支持：

- **课程管理**：创建和管理课程、资源上传
- **知识点图谱**：AI 驱动的知识点关联关系分析
- **智能组卷**：手动选题和 AI 智能组卷
- **作业批改**：AI 自动批改和教师复核
- **学习分析**：基于课件观看和作业完成情况的学习状态分析
- **成绩分析**：多维度成绩统计和分析

## 🛠 技术栈

### 后端
- **框架**: Spring Boot 3.5.0
- **语言**: Java 17
- **数据库**: MySQL 5.7+
- **ORM**: Spring Data JPA / Hibernate
- **安全**: Spring Security
- **构建工具**: Maven
- **AI 集成**: Dify API, ChatAnywhere API

### 前端
- **框架**: Vue 3.5
- **构建工具**: Vite 6.2
- **UI 组件库**: Element Plus 2.10
- **状态管理**: Pinia 3.0
- **路由**: Vue Router 4.5
- **HTTP 客户端**: Axios 1.10
- **图表库**: ECharts 5.6, Chart.js 4.5
- **知识图谱可视化**: WebCola 3.4

## 📁 项目结构

```
smart_course/
├── smartlearn_final/          # 后端项目
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/          # Java 源代码
│   │   │   └── resources/     # 配置文件
│   │   └── test/              # 测试代码
│   ├── pom.xml                # Maven 配置
│   └── README.md
│
├── smartcourse_final/         # 前端项目
│   ├── src/
│   │   ├── api/               # API 接口定义
│   │   ├── components/        # Vue 组件
│   │   ├── services/          # 业务服务
│   │   ├── stores/           # Pinia 状态管理
│   │   ├── views/             # 页面视图
│   │   └── router/            # 路由配置
│   ├── package.json           # NPM 配置
│   └── vite.config.ts         # Vite 配置
│
├── uploads/                   # 文件上传目录
└── README.md                  # 项目说明文档
```

## 🚀 快速开始

### 环境要求

- **Java**: JDK 17 或更高版本
- **Maven**: 3.6+
- **Node.js**: 18+
- **MySQL**: 5.7+ 或 8.0+

### 1. 克隆项目

```bash
git clone <repository-url>
cd smart_course
```

### 2. 数据库配置

#### 创建数据库

```sql
CREATE DATABASE `smartlearn` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

#### 配置数据库连接

编辑 `smartlearn_final/src/main/resources/application.properties`：

```properties
# 数据库连接配置
spring.datasource.url=jdbc:mysql://localhost:3306/smartlearn?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root          # 修改为你的 MySQL 用户名
spring.datasource.password=your_password # 修改为你的 MySQL 密码
```

### 3. 文件上传目录配置

创建上传目录（或修改配置中的路径）：

```bash
mkdir -p uploads
```

编辑 `application.properties`：

```properties
file.upload-dir=./uploads
```

### 4. AI 功能配置（可选）

如果需要使用 AI 功能，配置 API Key：

```properties
# Dify API Configuration
dify.api-key=your-dify-api-key
dify.base-url=https://api.dify.ai/v1

# AI Model Configuration
ai.model.api-key=your-ai-api-key
ai.model.base-url=https://api.chatanywhere.tech
```

### 5. 启动后端

```bash
cd smartlearn_final
mvn clean install
mvn spring-boot:run
```

后端将运行在：`http://localhost:8081`

### 6. 启动前端

```bash
cd smartcourse_final
npm install
npm run dev
```

前端将运行在：`http://localhost:5173`

### 7. 访问应用

- **前端地址**: http://localhost:5173
- **后端 API**: http://localhost:8081/api

## ✨ 功能特性

### 教师端功能

1. **课程管理**
   - 创建和管理课程
   - 上传课程资源（视频、PDF、PPT、DOC）
   - 课程资源管理

2. **知识点管理**
   - 创建知识点
   - AI 自动分析知识点关联关系
   - 知识点图谱可视化
   - 知识点与资源关联

3. **题库管理**
   - 创建题目（单选、多选、填空、简答）
   - 题目搜索和筛选
   - 题目版本管理

4. **组卷功能**
   - 手动选题组卷
   - AI 智能组卷（根据难度、题型、知识点自动生成）
   - 试卷编辑和管理

5. **任务管理**
   - 创建作业任务
   - 创建测验任务
   - 创建报告任务
   - 任务发布和分发

6. **作业批改**
   - AI 自动批改
   - 教师复核
   - 成绩统计和分析

7. **成绩分析**
   - 学生成绩统计
   - 知识点掌握情况分析
   - 班级成绩分析
   - 成绩报告导出

### 学生端功能

1. **课程学习**
   - 查看课程列表
   - 观看课程视频
   - 下载课程资源

2. **知识点学习**
   - 查看知识点图谱
   - 基于课件观看和作业完成情况的学习状态分析
   - 知识点掌握程度可视化

3. **任务完成**
   - 查看任务列表
   - 提交作业
   - 完成测验
   - 查看成绩和反馈

4. **学习分析**
   - 个人学习进度
   - 知识点掌握情况
   - 成绩分析
   - 学习建议

## ⚙️ 配置说明

### 后端配置

主要配置文件：`smartlearn_final/src/main/resources/application.properties`

#### 数据库配置

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/smartlearn
spring.datasource.username=root
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
```

#### 服务器配置

```properties
server.port=8081
```

#### CORS 配置

已在 `SecurityConfig.java` 中配置，允许前端访问：

```java
configuration.setAllowedOrigins(Arrays.asList("http://localhost:5173", "http://127.0.0.1:5173"));
```

### 前端配置

#### API 地址配置

方式一：使用 Vite 代理（开发环境，推荐）

`vite.config.ts` 中已配置：

```typescript
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8081',
      changeOrigin: true,
    },
  },
}
```

方式二：使用环境变量（生产环境）

创建 `.env.local`：

```bash
VITE_API_BASE_URL=http://localhost:8081/api
```

## 🔧 常见问题

### 1. 数据库连接失败

**问题**: 无法连接到 MySQL 数据库

**解决方案**:
- 检查 MySQL 服务是否运行：`mysql -u root -p`
- 确认数据库名称、用户名、密码是否正确
- 检查 `application.properties` 中的数据库配置

### 2. 端口被占用

**问题**: 端口 8081 或 5173 已被占用

**解决方案**:

后端端口：
```bash
# 查找占用进程
lsof -i :8081
# 杀死进程
kill -9 <PID>
```

或修改 `application.properties`：
```properties
server.port=8082
```

前端端口：修改 `vite.config.ts` 中的端口号

### 3. CORS 错误

**问题**: 前端无法访问后端 API，出现 CORS 错误

**解决方案**:
- 确认后端 `SecurityConfig.java` 中的 CORS 配置正确
- 检查前端访问的地址是否在允许的源列表中
- 确认后端已启动并运行在正确端口

### 4. 文件上传失败

**问题**: 无法上传文件

**解决方案**:
- 检查上传目录是否存在：`mkdir -p uploads`
- 确认目录有写权限：`chmod 755 uploads`
- 检查 `application.properties` 中的 `file.upload-dir` 路径是否正确

### 5. 知识点关联关系未生成

**问题**: 创建知识点后没有生成关联关系

**解决方案**:
- 确认 AI API Key 已正确配置
- 检查后端日志，查看 AI 分析过程
- 确认课程有足够的资源用于分析
- 可以调用重新分析接口：`GET /api/teacher/knowledge-graph/courses/{courseId}/reanalyze-associations`

### 6. 学习状态显示不正确

**问题**: 知识点学习状态（已掌握/学习中/薄弱点）显示不正确

**解决方案**:
- 学习状态基于课件观看和作业完成情况计算
- 确保学生已观看视频（观看进度 ≥ 80%）
- 确保学生已提交相关作业
- 检查 `StudentKnowledgeGraphFacade.buildLearningStatus()` 方法

## 📖 开发指南

### 后端开发

#### 项目结构

```
src/main/java/com/example/smartlearn/
├── controller/        # 控制器层
├── service/           # 服务层
│   ├── teacher/       # 教师端服务
│   └── student/       # 学生端服务
├── repository/        # 数据访问层
├── model/             # 实体模型
├── dto/               # 数据传输对象
├── config/            # 配置类
└── util/              # 工具类
```

#### 运行测试

```bash
cd smartlearn_final
mvn test
```

### 前端开发

#### 项目结构

```
src/
├── api/               # API 接口定义
├── components/        # 可复用组件
├── views/             # 页面视图
├── services/          # 业务服务
├── stores/            # Pinia 状态管理
├── router/            # 路由配置
└── types/             # TypeScript 类型定义
```

#### 代码规范

- 使用 TypeScript 进行类型检查
- 遵循 Vue 3 Composition API 规范
- 使用 ESLint 和 Prettier 进行代码格式化

#### 运行测试

```bash
cd smartcourse_final
npm run test:unit
```

### API 文档

主要 API 端点：

- **认证**: `/api/auth/*`
- **课程管理**: `/api/teacher/courses/*`
- **知识点管理**: `/api/teacher/knowledge-graph/*`
- **题库管理**: `/api/teacher/question-bank/*`
- **组卷管理**: `/api/teacher/quiz/*`
- **任务管理**: `/api/teacher/tasks/*`
- **学生端**: `/api/student/*`

## 🔐 安全说明

- 所有 API 请求需要认证（JWT Token）
- 文件上传有大小限制和类型验证
- SQL 注入防护（使用 JPA）
- XSS 防护（前端输入验证）
- CORS 已正确配置

## 📝 许可证

本项目采用 MIT 许可证。

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📧 联系方式

如有问题，请提交 Issue 或联系项目维护者。

---

**注意**: 
- 首次运行前必须创建数据库
- 确保 MySQL 服务已启动
- 后端启动需要一些时间，请耐心等待
- 前端依赖后端 API，确保后端先启动

