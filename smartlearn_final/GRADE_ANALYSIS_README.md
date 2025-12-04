# SmartLearn平台功能综合说明文档

## 1. 概述

增加了个人学习分析、AI学习建议和报告导出等功能。

## 2. 个人学习分析功能

### 2.1 功能概述

个人学习分析功能为学生提供了一个直观的界面，通过雷达图展示学生在各学科的表现，帮助学生了解自己的学科优势和薄弱环节，并提供AI生成的学习建议。

### 2.2 技术实现

#### 后端组件

1. **PersonalAnalysisResponse DTO** - 数据传输对象，包含：
   - 学生基本信息
   - 各学科表现数据（用于雷达图）
   - 文字分析说明
   - AI学习建议
   - 综合评价

2. **KnowledgePointRadarResponse DTO** - 知识点雷达图数据传输对象，包含：
   - 学生基本信息
   - 各知识点掌握程度数据（用于雷达图）
   - 薄弱知识点列表及AI建议

3. **ClassGradeDistributionResponse DTO** - 班级成绩分布数据传输对象，包含：
   - 课程基本信息
   - 平均分、中位数、最高分、最低分、标准差等统计信息
   - 成绩分布数据（用于直方图）
   - 成绩等级分布（用于饼图）

4. **ClassGradeTrendResponse DTO** - 班级成绩趋势数据传输对象，包含：
   - 课程基本信息
   - 按时间维度的成绩趋势数据（平均分、最高分、最低分、中位数等）

5. **KnowledgePointHeatmapResponse DTO** - 班级知识点掌握热力图数据传输对象，包含：
   - 课程基本信息
   - 知识点掌握热力图数据（平均掌握度、最高掌握度、最低掌握度等）
   - 错误率、错误人数和典型题型信息

6. **StudentProfileResponse DTO** - 学生核心画像数据传输对象，包含：
   - 学生基本信息
   - 基本统计信息（平均分、最高分、最低分等）
   - 核心画像标签（优势、薄弱点、进步趋势）
   - 学科表现数据
   - 知识点掌握情况

7. **PersonalAnalysisService** - 核心业务逻辑：
   - 获取学生所有课程的成绩数据
   - 计算各学科得分并转换为等级
   - 生成文字分析报告
   - 生成AI个性化学习建议
   - 提供综合评价
   - 获取学生知识点掌握情况用于雷达图展示
   - 分析薄弱知识点并生成AI学习建议

8. **GradeAnalysisService** - 成绩分析业务逻辑：
   - 获取学生成绩分析
   - 获取课程成绩报表
   - 获取班级成绩分布数据
   - 获取班级成绩趋势数据
   - 获取班级知识点掌握热力图数据（包含错误率排序、错误人数和典型题型）
   - 生成学生核心画像（包含优势、薄弱点、进步趋势等标签）
   - 计算各种统计指标

9. **PersonalAnalysisController** - REST API接口：
   - `GET /api/student/analysis/personal?studentId={id}` - 获取学生个人分析数据
   - `GET /api/student/analysis/knowledge-point-radar?studentId={id}` - 获取学生知识点雷达图数据

10. **GradeAnalysisController** - 成绩分析API接口：
    - `GET /api/grade-analysis/student/{studentId}/course/{courseId}` - 获取学生成绩分析
    - `GET /api/grade-analysis/student/{studentId}/profile` - 生成学生核心画像
    - `GET /api/grade-analysis/course/{courseId}/report` - 获取课程成绩报表
    - `GET /api/grade-analysis/course/{courseId}/class-distribution` - 获取班级成绩分布数据
    - `GET /api/grade-analysis/course/{courseId}/class-trend` - 获取班级成绩趋势数据
    - `GET /api/grade-analysis/course/{courseId}/knowledge-point-heatmap` - 获取班级知识点掌握热力图数据
    - `GET /api/grade-analysis/course/{courseId}/export` - 导出课程成绩报表


### 2.3 API接口说明

#### 获取个人分析数据

```
GET /api/student/analysis/personal?studentId={studentId}
```

**请求参数：**
- `studentId` (Long, 必填) - 学生ID

**响应示例：**
```json
{
  "studentId": 1,
  "studentName": "张三",
  "subjectPerformances": [
    {
      "courseId": 101,
      "courseName": "数学",
      "score": 95.0,
      "level": "优秀"
    },
    {
      "courseId": 102,
      "courseName": "英语",
      "score": 87.5,
      "level": "良好"
    }
  ],
  "analysisText": [
    "您的优势学科是《数学》，得分为95.0分，等级为优秀。",
    "您的学科平均分为91.2分。"
  ],
  "aiSuggestions": [
    "《数学》成绩优秀，请继续保持并深入学习。",
    "总体学习情况优秀，建议继续保持并探索更多课外知识。"
  ],
  "overallEvaluation": "学习能力突出，各科发展均衡，继续保持优异表现。"
}
```

#### 生成学生核心画像

```
GET /api/grade-analysis/student/{studentId}/profile
```

**请求参数：**
- `studentId` (Long, 必填) - 学生ID

**响应示例：**
```json
{
  "studentId": 1,
  "studentName": "张三",
  "studentNumber": "1",
  "averageScore": 85.5,
  "highestScore": 95.0,
  "lowestScore": 75.0,
  "totalTasks": 10,
  "completedTasks": 10,
  "completionRate": 100.0,
  "strengths": [
    "学科优势: 数学",
    "知识点优势: 代数",
    "全面发展"
  ],
  "weaknesses": [
    "学科薄弱: 英语",
    "知识点薄弱: 语法"
  ],
  "improvementTrends": [
    "整体进步明显",
    "表现稳定"
  ],
  "subjectPerformances": [
    {
      "courseId": 101,
      "courseName": "数学",
      "score": 95.0,
      "level": "优秀",
      "improvementRate": 15.2
    },
    {
      "courseId": 102,
      "courseName": "英语",
      "score": 75.0,
      "level": "中等",
      "improvementRate": -5.3
    }
  ],
  "knowledgePointMasteries": [
    {
      "knowledgePointId": 1,
      "knowledgePointName": "代数",
      "masteryLevel": 95.0,
      "status": "excellent"
    },
    {
      "knowledgePointId": 2,
      "knowledgePointName": "语法",
      "masteryLevel": 65.0,
      "status": "average"
    }
  ]
}
```

#### 获取班级成绩分布数据

```
GET /api/grade-analysis/course/{courseId}/class-distribution
```

**请求参数：**
- `courseId` (Long, 必填) - 课程ID

**响应示例：**
```json
{
  "courseId": 1,
  "courseName": "数学",
  "teacherId": 1,
  "teacherName": "教师",
  "averageScore": 85.5,
  "medianScore": 87.0,
  "highestScore": 98.0,
  "lowestScore": 45.0,
  "standardDeviation": 12.3,
  "totalStudents": 30,
  "gradeRanges": [
    {
      "range": "0-9",
      "count": 0,
      "percentage": 0.0
    },
    {
      "range": "10-19",
      "count": 0,
      "percentage": 0.0
    },
    // ... 其他区间
    {
      "range": "90-100",
      "count": 8,
      "percentage": 26.67
    }
  ],
  "gradeDistribution": {
    "优秀(90-100)": 8,
    "良好(80-89)": 12,
    "中等(70-79)": 6,
    "及格(60-69)": 3,
    "不及格(0-59)": 1
  }
}
```

#### 获取班级成绩趋势数据

```
GET /api/grade-analysis/course/{courseId}/class-trend
```

**请求参数：**
- `courseId` (Long, 必填) - 课程ID

**响应示例：**
```json
{
  "courseId": 1,
  "courseName": "数学",
  "teacherId": 1,
  "teacherName": "教师",
  "totalStudents": 30,
  "gradeTrends": [
    {
      "date": "2025-10-15T00:00:00",
      "taskTitle": "第一次月考",
      "taskType": "QUIZ",
      "averageScore": 78.5,
      "highestScore": 95.0,
      "lowestScore": 45.0,
      "medianScore": 82.0,
      "completedStudents": 28,
      "totalStudents": 30,
      "completionRate": 93.33
    },
    {
      "date": "2025-11-01T00:00:00",
      "taskTitle": "期中考试",
      "taskType": "QUIZ",
      "averageScore": 85.5,
      "highestScore": 98.0,
      "lowestScore": 52.0,
      "medianScore": 87.0,
      "completedStudents": 30,
      "totalStudents": 30,
      "completionRate": 100.0
    }
  ]
}
```

#### 获取班级知识点掌握热力图数据

```
GET /api/grade-analysis/course/{courseId}/knowledge-point-heatmap
```

**请求参数：**
- `courseId` (Long, 必填) - 课程ID

**响应示例：**
```json
{
  "courseId": 1,
  "courseName": "数学",
  "teacherId": 1,
  "teacherName": "教师",
  "totalStudents": 30,
  "knowledgePointMasteryData": [
    {
      "knowledgePointId": 1,
      "knowledgePointName": "代数",
      "averageMasteryLevel": 85.5,
      "highestMasteryLevel": 95.0,
      "lowestMasteryLevel": 45.0,
      "masteredStudents": 25,
      "totalStudents": 30,
      "masteryRate": 83.33,
      "errorRate": 16.67,
      "errorCount": 5,
      "typicalQuestionTypes": "单选题",
      "positionX": 20.0,
      "positionY": 30.0
    },
    {
      "knowledgePointId": 2,
      "knowledgePointName": "几何",
      "averageMasteryLevel": 78.5,
      "highestMasteryLevel": 92.0,
      "lowestMasteryLevel": 52.0,
      "masteredStudents": 22,
      "totalStudents": 30,
      "masteryRate": 73.33,
      "errorRate": 26.67,
      "errorCount": 8,
      "typicalQuestionTypes": "多选题",
      "positionX": 50.0,
      "positionY": 60.0
    }
  ]
}
```


### 2.4 功能特点

1. **可视化展示** - 通过雷达图、直方图、饼图、折线图、热力图等多种图表直观展示数据
2. **个性化分析** - 根据学生具体成绩生成定制化分析
3. **AI建议** - 提供针对性的学习建议和改进方向
4. **薄弱点识别** - 自动识别学生掌握程度较低的知识点
5. **统计分析** - 提供平均分、中位数、标准差等详细统计信息
6. **趋势分析** - 提供时间维度的成绩变化趋势分析
7. **知识图谱可视化** - 提供基于知识图谱的知识点掌握热力图
8. **错误率分析** - 按错误率降序排列知识点，突出学习难点
9. **题型分析** - 识别各知识点的典型题型，帮助教师针对性教学
10. **学生画像** - 生成包含优势、薄弱点、进步趋势等标签的学生核心画像
11. **响应式设计** - 适配不同屏幕尺寸的设备

## 3. AI学习建议功能

### 3.1 概述

通过集成外部AI模型API，平台能够为学生和教师提供更加智能化、个性化的学习和教学建议。

### 3.2 集成的AI服务

#### 服务提供商
- **API URL**: https://free.v36.cm
- **API KEY**: sk-qw66IyfS05ajRIexA8C8BfB3C5084fB09f9aD3906f26C6Ae

#### 支持的模型
当前配置使用 `gpt-3.5-turbo` 模型，但API可能支持其他模型。

### 3.3 配置说明

#### application.properties配置

在 [application.properties](file:///D:/smartlearn1/smartlearn/src/main/resources/application.properties) 文件中，已配置以下AI模型相关参数：

```properties
# AI Model Configuration
ai.model.api-key=sk-qw66IyfS05ajRIexA8C8BfB3C5084fB09f9aD3906f26C6Ae
ai.model.base-url=https://free.v36.cm
ai.model.name=gpt-3.5-turbo
```

#### 配置项说明

- `ai.model.api-key`: 用于认证AI服务的API密钥
- `ai.model.base-url`: AI服务的基础URL
- `ai.model.name`: 使用的AI模型名称

### 3.4 核心实现类

#### EnhancedAiRecommendationService

该服务类负责与AI模型API进行通信，主要功能包括：

1. **generateTeachingSuggestion**: 生成教学建议
2. **callAiModelWithRetry**: 调用AI模型API（带重试机制）
3. **callAiModel**: 调用AI模型API
4. **generateMultipleSuggestions**: 批量生成多个建议

##### 关键修改点

为了适配API要求，对原始实现进行了以下修改：

1. **认证方式**: 同时使用 `Authorization: Bearer` 和 `api-key` 头部进行认证
2. **URL路径**: 使用 `/v1/chat/completions` 作为API端点路径
3. **错误处理**: 增强了异常处理机制
4. **重试机制**: 添加了带递增延迟的重试机制

```java
// 认证头部设置
headers.set("Authorization", "Bearer " + apiKey);
headers.set("api-key", apiKey);
```

##### 重试机制

为了提高系统的稳定性，我们实现了重试机制：

- **最大重试次数**: 3次
- **重试延迟**: 递增延迟（1秒, 2秒, 3秒）
- **重试条件**: 服务器错误(5xx)和请求过多(429)

### 3.5 使用的API端点

#### 1. 生成教学建议
```
POST /api/ai-enhanced/teaching-suggestion
```

**请求体**:
```json
{
  "systemPrompt": "你是一位经验丰富的教育专家...",
  "userPrompt": "班级整体平均分为75.5分。请基于这个数据提供详细的教学建议..."
}
```

**响应**:
```json
{
  "suggestion": "基于班级平均分75.5分的分析，我建议..."
}
```

#### 2. 批量生成教学建议
```
POST /api/ai-enhanced/multiple-teaching-suggestions
```

**请求体**:
```json
{
  "systemPrompt": "你是一位经验丰富的教育专家...",
  "userPrompts": [
    "班级整体平均分为75.5分...",
    "薄弱知识点包括微积分(45%掌握度)..."
  ]
}
```

**响应**:
```json
{
  "suggestions": [
    "基于班级平均分75.5分的分析...",
    "对于掌握度仅为45%的微积分知识点..."
  ]
}
```

### 3.6 集成的服务

AI学习建议功能已集成到以下服务中：

1. **AITeachingAdvisorService**: 为教师提供基于班级表现的AI教学建议
2. **PersonalAnalysisService**: 为学生提供个性化的学习分析和建议

#### AITeachingAdvisorService

该服务使用AI生成以下类型的建议：
- 基于班级整体表现的教学建议
- 针对薄弱知识点的教学建议
- 基于学生分层的教学建议
- 基于任务完成情况的管理建议

#### PersonalAnalysisService

该服务使用AI生成以下类型的建议：
- 学生学科表现分析
- 薄弱知识点学习建议
- 综合学习评价报告

## 4. 报告导出功能

### 4.1 功能概述

本功能为SmartLearn平台增加了灵活的报告导出能力，允许学生和教师将重要的学习和教学数据导出为多种格式（Excel、Word、PDF）。该功能包括：

1. 学生可以自定义导出"个人学情报告"
2. 教师可以自定义导出"班级知识点掌握报告"
3. 教师可以自定义导出"教学复盘表"

### 4.2 技术实现

#### 核心组件

##### 1. ReportExportService
位于 `com.example.smartlearn.service.report.ReportExportService`，负责生成各种格式的报告：
- 支持Excel格式（使用Apache POI）
- 支持Word格式（使用Apache POI）
- 支持PDF格式（预留接口，当前返回Excel格式）

##### 2. ReportExportController
位于 `com.example.smartlearn.controller.report.ReportExportController`，提供REST API接口：
- `GET /api/reports/personal-analysis/{studentId}/export` - 导出个人学情报告
- `GET /api/reports/knowledge-point/{courseId}/export` - 导出班级知识点掌握报告
- `GET /api/reports/teaching-review/{courseId}/export` - 导出教学复盘表

##### 3. 现有控制器更新
- `PersonalAnalysisController` - 添加了导出个人学情报告的接口
- `GradeAnalysisController` - 添加了导出自定义格式教学复盘表和知识点掌握报告的接口

#### 依赖库

项目已包含以下必要的依赖库：
- Apache POI 3.16 (用于Excel和Word处理)
- Apache POI-OOXML 3.16 (用于Excel和Word处理)

### 4.3 API接口说明

#### 1. 导出个人学情报告

```
GET /api/reports/personal-analysis/{studentId}/export?format={format}
```

**路径参数：**
- `studentId` (Long, 必填) - 学生ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出的文件
- 失败：返回500错误

#### 2. 导出班级知识点掌握报告

```
GET /api/reports/knowledge-point/{courseId}/export?format={format}
```

**路径参数：**
- `courseId` (Long, 必填) - 课程ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出的文件
- 失败：返回500错误

#### 3. 导出教学复盘表

```
GET /api/reports/teaching-review/{courseId}/export?format={format}
```

**路径参数：**
- `courseId` (Long, 必填) - 课程ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出的文件
- 失败：返回500错误

#### 4. 获取个人学情报告导出链接

```
GET /api/student/analysis/personal/{studentId}/export?format={format}
```

**路径参数：**
- `studentId` (Long, 必填) - 学生ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出链接
- 失败：返回500错误

#### 5. 获取教学复盘表导出链接（自定义格式）

```
GET /api/grade-analysis/course/{courseId}/teaching-review/export-custom?format={format}
```

**路径参数：**
- `courseId` (Long, 必填) - 课程ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出链接
- 失败：返回500错误

#### 6. 获取班级知识点掌握报告导出链接

```
GET /api/grade-analysis/course/{courseId}/knowledge-point-heatmap/export?format={format}
```

**路径参数：**
- `courseId` (Long, 必填) - 课程ID

**请求参数：**
- `format` (String, 可选, 默认值: excel) - 导出格式，支持: excel, word, pdf

**响应：**
- 成功：返回导出链接
- 失败：返回500错误

### 4.5 报告内容说明

#### 1. 个人学情报告
包含以下内容：
- 学生基本信息
- 各学科表现数据
- 文字分析说明
- AI学习建议
- 综合评价

#### 2. 班级知识点掌握报告
包含以下内容：
- 课程基本信息
- 知识点掌握情况数据
- 薄弱知识点分析
- 错误率统计

#### 3. 教学复盘表
包含以下内容：
- 课程基本信息
- 班级整体表现数据
- 薄弱知识点列表
- 学生分层情况
- 教学建议

