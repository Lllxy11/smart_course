# Dify 工作流问题分析与修正方案

## 🚀 快速导航

### 📌 常用链接

1. **如果您看到 "批量下载为文本" HTTP 请求节点配置界面**：
   - 👉 **这是节点2：文件加载节点**
   - 👉 **直接跳转到：📖 节点2详细配置指南（看图操作）** 这一节

2. **如果您需要查看所有节点的输出变量**：
   - 👉 **直接跳转到：📋 所有节点输出变量总览表** 这一节
   - 👉 那里有完整的输出变量清单和引用方法

3. **如果您不知道某个节点的输出变量是什么**：
   - 👉 找到对应的节点配置章节
   - 👉 每个节点都有 **"输出变量说明"** 部分

4. **如果您需要了解作业上传和标准答案设置的流程**：
   - 👉 **直接跳转到：📤 作业上传与标准答案设置流程** 这一节
   - 👉 那里有完整的前端API说明和流程说明

5. **如果您想知道在工作流中如何获取学生回答和标准答案**：
   - 👉 **直接跳转到：📥 学生回答和标准答案的获取方式** 这一节
   - 👉 那里详细说明了数据在各个节点中的流转过程

6. **如果您要使用 Dify 云端部署**：
   - 👉 **直接跳转到：☁️ Dify 云端部署注意事项** 这一节
   - 👉 那里有云端部署的完整配置指南和注意事项

---

## 🔴 核心问题

### 问题1：工作流入口节点设计错误

**当前配置**：节点1是 HTTP 请求节点，接收 `form-data` 格式的文件上传

**问题**：
- Dify 工作流本身是通过 API 被调用的，不应该在工作流内部发起 HTTP 请求
- 文件应该先通过 `/files/upload` 上传，获取 `upload_file_id`，然后在工作流的 `inputs` 中传递
- 代码期望接收 JSON 格式的 `inputs`，而不是 `form-data`

**正确方式**：
- 工作流应该直接接收 `inputs` 参数（由 Dify 平台自动注入）
- 文件通过 `inputs.document.upload_file_id` 传递

---

### 问题2：工作流输入参数不匹配

**代码期望的输入**（`ReportAiScoreService.analyzeDocumentQuestions`）：
```json
{
  "inputs": {
    "document": {
      "transfer_method": "local_file",
      "upload_file_id": "xxx",
      "type": "document"
    },
    "questions_info": [...],
    "scoring_points": [...],
    "default_max_score": 10.0
  }
}
```

**当前工作流配置**：通过 HTTP 请求节点接收文件，无法匹配代码的调用方式

---

### 问题3：工作流输出格式不匹配

**代码期望的输出**（`callDocQuestionWorkflow` 第536行）：
```json
{
  "data": {
    "outputs": {
      "structured_output": {
        "summary": "...",
        "totalScore": 85.0,
        "questions": [
          {
            "questionId": 1,
            "questionNumber": "1",
            "questionText": "...",
            "studentAnswer": "...",
            "maxScore": 10.0,
            "score": 8.5,
            "isCorrect": true,
            "feedback": "...",
            "pointScores": [...]
          }
        ]
      }
    }
  }
}
```

**当前工作流输出**：返回的是自定义格式，不包含 `structured_output` 包装

---

## ✅ 修正后的工作流配置

## 📥 学生回答和标准答案的获取方式

### 🔍 工作流设计说明

**您的设计**：
- **节点1**：输入学生作业（文件加载）
- **节点2**：输入标准答案（文本数据处理）

**关键区别**：
- **学生作业**：是一个**文件**（PDF、Word、图片等），通过 `document.upload_file_id` 传入，需要从 Dify 服务器下载
- **标准答案**：是**文本数据**（不是文件），通过 `questions_info` 数组传入，直接使用

**数据来源**：
- **学生作业文件**：学生通过提交API上传，保存在服务器，然后上传到 Dify，获取 `upload_file_id`
- **标准答案**：教师创建题目时设置，存储在数据库的 `Question.standard_answer` 字段中，通过 `questions_info` 数组传递

---

### 🎯 节点1：学生作业文件加载

**节点作用**：从 Dify 服务器下载学生提交的作业文件内容

**获取路径**：
1. **工作流开始节点**：接收 `document.upload_file_id`（学生作业文件的ID）
2. **节点1（文件加载节点）**：从 Dify 服务器下载文件内容
   - 输入：`{{document.upload_file_id}}`
   - 输出：`student_file_content`（学生答案文件的完整文本内容）
3. **后续节点**：使用 `{{节点1.student_file_content}}` 获取学生答案文本

**在后续节点中使用学生答案**：
- 使用 `{{节点1.student_file_content}}` 获取学生答案文件的原始文本内容
- 在节点3（输入解析节点）中进一步处理

---

### 🎯 节点2：标准答案处理

**节点作用**：处理标准答案数据，构建标准答案映射表

**获取路径**：
1. **工作流开始节点**：接收 `questions_info` 数组（包含所有题目的标准答案）
   - 每个元素包含：`questionId`、`questionText`、`standardAnswer`、`maxScore`
2. **节点2（标准答案处理节点）**：处理标准答案数据
   - 输入：`{{inputs.questions_info}}`
   - 处理：从 `questions_info` 中提取标准答案，构建映射表
   - 输出：`standard_answers_map`（标准答案映射，key是题目ID）

**标准答案映射的结构**：
```json
{
  "1": {
    "questionId": 1,
    "questionText": "题目内容",
    "standardAnswer": "标准答案内容",
    "maxScore": 10.0
  },
  "2": {
    "questionId": 2,
    "questionText": "另一道题目",
    "standardAnswer": "另一道题的标准答案",
    "maxScore": 10.0
  }
}
```

**在后续节点中使用标准答案**：
- 使用 `{{节点2.standard_answers_map}}` 获取完整的标准答案映射
- 在代码节点中，可以通过题目ID访问：`standard_answers_map.get('1').get('standardAnswer')`
- 在题目匹配与解析节点中，标准答案会通过提示词传递给LLM

---

### 📋 数据获取总结表（按您的设计）

| 数据类型 | 获取节点 | 输入变量 | 输出变量 | 后续节点如何使用 |
|---------|---------|---------|----------|----------------|
| **学生答案文件ID** | 开始节点 | `{{inputs.document.upload_file_id}}` | - | 传递给节点1 |
| **学生答案文件内容** | **节点1** | `{{document.upload_file_id}}` | `student_file_content` | `{{节点1.student_file_content}}` |
| **标准答案数组** | 开始节点 | `{{inputs.questions_info}}` | - | 传递给节点2 |
| **标准答案映射** | **节点2** | `{{inputs.questions_info}}` | `standard_answers_map` | `{{节点2.standard_answers_map}}` |

---

### 节点0：工作流开始节点（触发器）

**节点类型**：开始节点（Dify 自动提供）

**输入变量**（由 Dify 从 `inputs` 自动注入）：
- `document`: 文件信息对象
  - `upload_file_id`: 文件ID（学生作业文件）
  - `transfer_method`: "local_file"
  - `type`: "document"
- `questions_info`: 题目信息数组（标准答案数据）
- `scoring_points`: 评分维度数组（可选）
- `default_max_score`: 默认满分（可选）

**字段类型如何选择？（对应您截图中的“字段类型”下拉框）**

| 变量名 | 选择的字段类型 | 说明 | 推荐默认值 |
|--------|----------------|------|-----------|
| `document` | `文件列表 (array[file])` | 因为要上传学生作业文件（可能是多个），选择“文件列表”最保险；如果只能上传一个文件，也可以选“单文件” | 为空即可 |
| `questions_info` | `段落 (string)` | 需要粘贴或传入一段 JSON 文本，段落类型可以输入多行文字，最适合放题目信息 | 可以在“默认值”填一个示例 JSON，方便复制 |
| `scoring_points` | `段落 (string)` | 同样是一段 JSON（评分维度数组），用段落类型最方便 | 可选，建议提供示例 JSON |
| `default_max_score` | `数字 (number)` | 直接输入数字即可，比如 10 | 默认填 `10` |
| `documents`（如果需要额外上传） | `文件列表 (array[file])` | 备用字段，可不填 | 为空即可 |

> 奶奶提示：字段类型就像表格里的“这一列写文字还是写数字”，按照上面的表格，一个个选好就行啦。

**配置**：
- 在 Dify 工作流编辑器中，这些变量会自动出现在变量列表中
- 选择字段类型后记得按“保存”
- 无需手动创建 HTTP 请求节点

---

### 节点1：学生作业文件加载节点

**节点类型**：HTTP 请求节点（如果 Dify 没有内置文件加载节点，则使用此方式）

**节点名称**：学生作业加载（或"文件加载"）

**节点作用**：
- 从 Dify 服务器下载学生提交的作业文件
- 将文件内容转换为文本格式，供后续节点使用

**配置步骤**（一步一步来）：

#### 第一步：配置 HTTP 请求方法
1. 找到 **"HTTP 请求方法"** 这一项（带红色星号*，表示必填）
2. 点击 **"GET"** 按钮（选择 GET 方法）
3. 这样就能从服务器获取文件内容了

#### 第二步：配置请求 URL
1. 找到 **"URL"** 或 **"请求地址"** 这一项
2. 在输入框中填写：
   ```
   https://api.dify.ai/v1/files/{{document.upload_file_id}}/download
   ```
   或者（根据你的 Dify 版本）：
   ```
   {{#file.download_url}}{{document.upload_file_id}}{{/file.download_url}}
   ```
3. 如果 Dify 有内置变量，也可以直接使用：`{{document.upload_file_id}}`

#### 第三步：配置请求超时时间
1. 找到 **"请求超时时间"** 这一项（带红色星号*）
2. 在输入框中填写：`30`（表示30秒，如果文件很大可以改成60）
3. 单位是秒

#### 第四步：配置 SSL 证书验证
1. 找到 **"是否启用SSL证书验证"** 这一项（带红色星号*）
2. 点击 **"是"** 按钮（如果是在正式环境）
3. 如果是测试环境，可以选择 **"否"**

#### 第五步：配置请求头（如果需要）
1. 找到 **"请求头"** 或 **"Headers"** 这一项
2. 添加以下请求头：
   - **名称**：`Authorization`
   - **值**：`Bearer {{#env.API_KEY}}{{/env.API_KEY}}`
   - 或者直接填写你的 API Key：`Bearer YOUR_API_KEY`

#### 第六步：配置响应格式（重要！）
1. 找到 **"响应格式"** 或 **"Response Format"** 这一项
2. **必须选择 "Text" 或 "Raw"**，不要选择 "JSON"
3. 因为文件下载返回的是文件内容（文本），不是 JSON 格式
4. 如果选择 JSON，会导致 "invalid json" 错误

#### 第七步：配置输出变量
1. 找到 **"输出变量"** 这一项（在页面底部，可能被折叠了）
2. 点击展开
3. 点击 **"+"** 号添加输出变量
4. **变量名**：`student_file_content`（推荐）或 `file_content`
5. **类型**：选择 `String`（因为返回的是文本内容）
6. 这样后面的节点就可以使用 `{{节点1.student_file_content}}` 来获取学生作业文件内容了

**完整配置示例**：
```
节点名称：学生作业加载
HTTP 请求方法：GET
URL：https://api.dify.ai/v1/files/{{document.upload_file_id}}/download
请求超时时间：30
SSL证书验证：是
响应格式：Text 或 Raw（重要！不要选 JSON）
输出变量名：student_file_content
输出变量类型：String
```

**说明**：
- 这个节点的作用是从 Dify 服务器下载学生作业文件内容
- 使用 `{{document.upload_file_id}}` 来获取文件ID（这是从工作流输入参数中来的）
- 下载的文件内容会保存在 `student_file_content` 变量中，供后续节点使用
- **HTTP请求节点返回的是字符串格式**，后续节点的代码会自动处理

**输出格式说明**：
- HTTP请求节点下载文件后，返回的是**文本字符串**
- 后续节点（如输入解析节点）的代码已经兼容这种格式
- **不需要修改后续节点的代码**，它会自动识别字符串格式

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 在HTTP请求节点的"输出变量"部分，点击"+"号添加输出变量
2. **变量名**：`student_file_content`（推荐，更清晰）或 `file_content`
3. **类型**：选择 `String`（因为HTTP请求返回的是文本字符串）

**如果 Dify 有内置的文件加载节点**：
- 直接使用内置节点更简单
- 只需要设置文件ID变量：`{{document.upload_file_id}}`
- 输出变量名：`student_file_content`

---

## 📖 节点1详细配置指南（看图操作 - 奶奶版）

根据您提供的图片，这是 **节点1：学生作业文件加载节点**，需要使用 **HTTP 请求节点** 来实现。

### 🎯 这个节点的作用（简单说）
从 Dify 服务器下载学生提交的作业文件，把文件内容读取出来，供后面的节点使用。

---

### 📝 按照界面逐项填写（一步一步来）

#### 1️⃣ API 部分（最上面）

**第一步：选择请求方法**
- 找到 **"API"** 这一行
- 在 **"HTTP 请求方法"** 下拉菜单中，选择 **"GET"** ✅
- 您已经选择了 GET，这是正确的！

**第二步：填写 URL 地址**
- 在 **"URL"** 输入框中，填写：
  ```
  https://api.dify.ai/v1/files/{{document.upload_file_id}}/download
  ```
- ✅ 您已经填写了，完全正确！

**第三步：鉴权设置**
- 看到 **"鉴权 无"** 这一项了吗？
- 我们不用在这里设置，因为我们要在 HEADERS 中手动添加
- 保持 **"无"** 即可 ✅

---

#### 2️⃣ HEADERS 部分（请求头）

**为什么要填这个？**
- 就像进银行要出示身份证一样，访问 Dify 的文件也需要"身份证"（API Key）

**怎么填写？**
1. 找到 **"HEADERS"** 这一部分
2. 您会看到两列：**"键"** 和 **"值"**
3. 在 **"键"** 这一列，输入：`Authorization`
4. 在 **"值"** 这一列，输入：`Bearer app-Xf6MBAxfTCSASxkX16sDLOV6`
   - ⚠️ **注意**：把 `app-Xf6MBAxfTCSASxkX16sDLOV6` 替换成您自己的 API Key
   - 如果您的 API Key 不同，请替换

**填写示例**：
```
键（Key）: Authorization
值（Value）: Bearer app-Xf6MBAxfTCSASxkX16sDLOV6
```

**小提示**：
- 如果输入框提示"键入 '/' 键快速插入变量"，这是正常的，直接输入文字即可
- `Bearer` 后面有一个空格，然后是您的 API Key

---

#### 3️⃣ PARAMS 部分（参数）

**说明**：
- 这一部分**不用填写**，留空即可 ✅
- 因为我们的参数都在 URL 里了（`{{document.upload_file_id}}`）

---

#### 4️⃣ BODY 部分（请求体）

**说明**：
- 找到 **"BODY"** 这一部分
- 选择 **"none"**（无）✅
- 因为 GET 请求不需要请求体

---

#### 5️⃣ 验证 SSL 证书

**说明**：
- 找到 **"验证 SSL 证书"** 这一项
- 您看到右边有一个**蓝色开关**了吗？
- ✅ **保持开启状态**（蓝色表示开启）
- 这样更安全！

---

#### 6️⃣ 超时设置（重要！）

**说明**：
- 找到 **"超时设置"** 这一部分
- 点击展开（如果折叠了的话）

**需要填写三个超时时间**：

1. **连接超时**（Connection Timeout）
   - 输入框提示："输入连接超时 (以秒为单位)"
   - 填写：`10` ✅
   - 意思是：如果 10 秒内连不上服务器，就放弃

2. **读取超时**（Read Timeout）
   - 输入框提示："输入读取超时 (以秒为单位)"
   - 填写：`30` ✅
   - 意思是：如果 30 秒内读不完文件内容，就放弃
   - ⚠️ **如果文件很大，可以改成 `60` 或更大**

3. **写入超时**（Write Timeout）
   - 输入框提示："输入写入超时 (以秒为单位)"
   - 填写：`30` ✅
   - 对于 GET 请求，这个一般用不到，但填上也没关系

**您已经填写的**：✅ 完全正确！

---

#### 7️⃣ 输出变量（最重要！）⚠️

**说明**：
- 找到 **"输出变量"** 这一部分
- 点击展开（如果折叠了的话）

**您会看到几个输出变量选项**：

1. **`body` (string)** - ✅ **选择这个！**
   - 描述：响应内容
   - 这就是文件内容的文本形式
   - **后续节点使用**：`{{节点1.body}}`

2. **`status_code` (number)** - ❌ 不选
   - 描述：响应状态码
   - 我们不需要这个

3. **`headers` (object)** - ❌ 不选
   - 描述：响应头列表 JSON
   - 我们不需要这个

4. **`files` (Array[File])** - ❌ 不选
   - 描述：文件列表
   - 这是文件对象数组，不适合我们的场景

**配置步骤**：
1. 在输出变量列表中，找到 `body` 变量
2. ✅ 确保它被选中或启用
3. 如果没有 `body` 变量，可能需要添加（但通常 Dify 会自动提供）

**后续节点如何使用**：
- 节点3（输入解析节点）应该使用：`{{节点1.body}}`
- 或者如果节点名称是"学生作业加载"，使用：`{{学生作业加载.body}}`

---

#### 9️⃣ 失败时重试（可选）

**说明**：
- 如果下载失败，是否自动重试
- 建议设置为 `1-3` 次
- 如果留空，失败后不会重试

---

#### 🔟 异常处理（可选）

**当前选择**：**"无"**

**说明**：
- 如果选择"无"，错误会直接抛出，工作流会停止
- 如果需要容错，可以选择"忽略"或"使用默认值"
- 对于文件下载，建议保持"无"，这样可以看到具体错误信息

---

### ✅ 完整配置清单（对照检查 - 奶奶版）

根据您的界面，以下是完整的配置清单，您可以一项一项对照检查：

| 配置项 | 填写内容 | 在哪里找 | 状态 |
|--------|---------|---------|------|
| **API → HTTP方法** | `GET` | 最上面的下拉菜单 | ✅ 已选择 |
| **API → URL地址** | `https://api.dify.ai/v1/files/{{document.upload_file_id}}/download` | URL输入框 | ✅ 已填写 |
| **API → 鉴权** | `无` | 鉴权下拉菜单 | ✅ 正确 |
| **HEADERS → 键** | `Authorization` | HEADERS部分的"键"列 | ⚠️ 需要填写 |
| **HEADERS → 值** | `Bearer app-Xf6MBAxfTCSASxkX16sDLOV6` | HEADERS部分的"值"列 | ⚠️ 需要填写（替换成您的API Key） |
| **PARAMS** | （留空） | PARAMS部分 | ✅ 正确 |
| **BODY** | `none` | BODY部分的单选按钮 | ✅ 正确 |
| **验证SSL证书** | `开启`（蓝色开关） | SSL证书验证开关 | ✅ 已开启 |
| **超时设置 → 连接超时** | `10` | 超时设置部分的第一个输入框 | ✅ 已填写 |
| **超时设置 → 读取超时** | `30` | 超时设置部分的第二个输入框 | ✅ 已填写 |
| **超时设置 → 写入超时** | `30` | 超时设置部分的第三个输入框 | ✅ 已填写 |
| **输出变量** | `body` (string) | 输出变量列表 | ✅ 已存在 |

---

### 🔧 需要填写的地方（只有2项）

#### 1. HEADERS 部分（最重要！）⚠️

**在哪里找**：
- 找到 **"HEADERS"** 这一部分
- 您会看到两列：**"键"** 和 **"值"**

**怎么填写**：
1. 在 **"键"** 这一列，输入：`Authorization`
2. 在 **"值"** 这一列，输入：`Bearer app-Xf6MBAxfTCSASxkX16sDLOV6`
   - ⚠️ **重要**：把 `app-Xf6MBAxfTCSASxkX16sDLOV6` 替换成您自己的 API Key
   - 如果您的 API Key 不同，请替换

**填写示例**（就像填表格一样）：
```
键（Key）列：    Authorization
值（Value）列：  Bearer app-Xf6MBAxfTCSASxkX16sDLOV6
```

**小提示**：
- `Bearer` 后面有一个空格，然后是您的 API Key
- 如果输入框提示"键入 '/' 键快速插入变量"，直接输入文字即可

#### 2. 输出变量确认

**在哪里找**：
- 找到 **"输出变量"** 这一部分
- 点击展开（如果折叠了的话）

**需要确认**：
1. 找到 `body` 变量（类型是 `string`）
2. ✅ 确保它被选中或启用
3. 如果没有 `body` 变量，可能需要添加（但通常 Dify 会自动提供）

**后续节点如何使用**：
- 节点3（输入解析节点）应该使用：`{{节点1.body}}`
- 或者如果节点名称是"学生作业加载"，使用：`{{学生作业加载.body}}`

---

### 📝 配置后的验证

配置完成后，按以下步骤验证：

1. **保存配置**
   - 点击"保存"或"确定"按钮

2. **测试运行**
   - 点击"运行"或"测试"按钮
   - 查看"上次运行"标签页

3. **检查输出**
   - 在"上次运行"中，查看 `text` 变量的值
   - 应该能看到文件内容的文本

4. **检查错误**
   - 如果出现 "invalid json" 错误，说明响应格式设置有问题
   - 如果出现 "401" 或 "403" 错误，说明 API Key 不正确
   - 如果出现 "404" 错误，说明文件ID不正确

---

### 🔗 后续节点配置（节点3怎么用节点1的结果）

配置好节点1后，节点3（输入解析节点）需要这样配置：

**节点3的输入变量**：
- `file_content`: `{{节点1.body}}`
  - 或者如果节点名称是"学生作业加载"，使用：`{{学生作业加载.body}}`
  - ⚠️ **注意**：输出变量名是 `body`，不是 `student_file_content` 或 `file_content`

**为什么是 `body`？**
- 因为 Dify 的 HTTP 请求节点默认输出变量名是 `body`
- `body` 就是响应内容，也就是文件内容的文本

**注意**：
- 节点名称是"节点1"或"学生作业加载"，所以引用时用 `{{节点1.body}}`
- 如果节点名称不同，请相应修改

---

### ✅ 检查清单（奶奶版 - 一项一项打勾）

配置完成后，检查以下几点（就像检查购物清单一样）：

**API 部分**：
- [ ] HTTP 请求方法选择了 **GET**（不是 POST）
- [ ] URL 填写了：`https://api.dify.ai/v1/files/{{document.upload_file_id}}/download`
- [ ] 鉴权选择了 **"无"**

**HEADERS 部分**（最重要！）：
- [ ] 在"键"列填写了：`Authorization`
- [ ] 在"值"列填写了：`Bearer app-您的API Key`（替换成您自己的）
- [ ] `Bearer` 后面有一个空格

**PARAMS 部分**：
- [ ] 留空（不用填）

**BODY 部分**：
- [ ] 选择了 **"none"**（无）

**SSL 证书验证**：
- [ ] 开关是**蓝色**（开启状态）✅

**超时设置**：
- [ ] 连接超时填写了：`10`
- [ ] 读取超时填写了：`30`（如果文件很大，可以改成 `60`）
- [ ] 写入超时填写了：`30`

**输出变量**：
- [ ] 找到了 `body` 变量（类型是 `string`）
- [ ] 确保 `body` 变量被选中或启用

---

### 💡 小提示（奶奶版）

1. **如果配置后测试失败**：
   - 检查一下 URL 是否正确
   - 检查 HEADERS 中的 API Key 是否正确
   - 确保 `{{document.upload_file_id}}` 这个变量在工作流的输入参数中已经定义

2. **如何测试**：
   - 点击右上角的**播放按钮**（▶️）运行一次
   - 切换到 **"上次运行"** 标签页
   - 查看 `body` 变量的值，应该能看到文件内容的文本

3. **如果出现错误**：
   - 如果出现 "401" 或 "403" 错误，说明 API Key 不正确
   - 如果出现 "404" 错误，说明文件ID不正确
   - 如果出现 "invalid json" 错误，说明响应格式有问题（但我们已经选择了正确的输出变量）

---

### ✅ 节点1配置完成后的检查（最后确认）

配置完节点1后，请确认：
- [ ] 所有配置项都已填写完成
- [ ] HEADERS 中的 API Key 是正确的
- [ ] 输出变量 `body` 已启用
- [ ] 节点名称设置为 **"学生作业加载"** 或 **"节点1"**（方便后续节点引用）
- [ ] 测试运行一次，确认能成功获取文件内容
- [ ] 检查后续节点的输入变量引用是否正确：`{{节点1.body}}`

---

### 节点2：标准答案处理节点

**节点类型**：代码执行节点

**节点名称**：标准答案处理（或"标准答案加载"）

**节点作用**：
- 接收 `questions_info` 数组（包含所有题目的标准答案）
- 构建标准答案映射表，方便后续节点通过题目ID快速查找标准答案

**输入变量**：
- `questions_info`: `{{inputs.questions_info}}`
  - 这是从工作流开始节点传入的题目信息数组
  - 每个元素包含：`questionId`、`questionText`、`standardAnswer`、`maxScore`

**代码内容**：
```python
def process_standard_answers(questions_info):
    try:
        import json
        
        # 验证输入
        if not questions_info:
            return {
                "processing_result": {
                    "status": "warning",
                    "message": "未提供标准答案信息"
                },
                "standard_answers_map": {},
                "questions_info": []
            }
        
        # 构建标准答案映射（key是题目ID，value是题目信息）
        standard_answers_map = {}
        validated_questions = []
        
        for q_info in questions_info:
            q_id = q_info.get('questionId')
            if q_id is None:
                continue  # 跳过没有ID的题目
            
            standard_answer = q_info.get('standardAnswer', '')
            question_text = q_info.get('questionText', '')
            max_score = q_info.get('maxScore', 10.0)
            
            # 构建映射表（使用字符串形式的ID作为key）
            standard_answers_map[str(q_id)] = {
                "questionId": q_id,
                "questionText": question_text,
                "standardAnswer": standard_answer,
                "maxScore": max_score
            }
            
            # 同时保存验证后的题目信息
            validated_questions.append({
                "questionId": q_id,
                "questionText": question_text,
                "standardAnswer": standard_answer,
                "maxScore": max_score
            })
        
        return {
            "processing_result": {
                "status": "success",
                "message": f"成功处理{len(validated_questions)}道题目的标准答案"
            },
            "standard_answers_map": standard_answers_map,
            "questions_info": validated_questions,
            "total_questions": len(validated_questions)
        }
    except Exception as e:
        return {
            "processing_result": {
                "status": "error",
                "message": f"标准答案处理失败: {str(e)}"
            },
            "standard_answers_map": {},
            "questions_info": [],
            "total_questions": 0
        }
```

**输出变量说明**：
- `processing_result`: 处理结果对象，包含状态、消息
- `standard_answers_map`: 标准答案映射（字典格式），key是题目ID（字符串），value是题目信息对象
- `questions_info`: 验证后的题目信息数组
- `total_questions`: 题目总数

**在 Dify 中配置输出变量类型**：
1. 点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`processing_result`，**类型**：`Object`
   - **变量名**：`standard_answers_map`，**类型**：`Object`
   - **变量名**：`questions_info`，**类型**：`Array[Object]`
   - **变量名**：`total_questions`，**类型**：`Number`

**在 Dify 中如何引用**：
- 后续节点可以使用：
  - `{{节点2.standard_answers_map}}` - 获取标准答案映射
  - `{{节点2.questions_info}}` - 获取题目信息数组
  - `{{节点2.processing_result}}` - 获取处理结果

**标准答案映射的使用示例**：
在后续代码节点中，可以通过题目ID访问标准答案：
```python
# 获取题目ID为1的标准答案
standard_answer = standard_answers_map.get('1', {}).get('standardAnswer', '')
max_score = standard_answers_map.get('1', {}).get('maxScore', 10.0)
```

**配置要点**：
- ✅ 输入变量必须引用 `{{inputs.questions_info}}`
- ✅ 输出变量 `standard_answers_map` 的类型必须是 `Object`
- ✅ 输出变量 `questions_info` 的类型必须是 `Array[Object]`
- ✅ 代码会自动处理题目ID的转换（数字转字符串作为key）

---

## ⚠️ 重要提示：节点1和节点2的配置影响

### ✅ 好消息：后续节点**需要相应调整**！

**节点3（输入解析节点）的配置**：
- 节点3需要同时接收节点1和节点2的输出
- 节点1输出：`{{节点1.student_file_content}}`（学生作业文件内容）
- 节点2输出：`{{节点2.questions_info}}` 或 `{{节点2.standard_answers_map}}`（标准答案）

### 📝 节点3的输入变量配置

**节点3（输入解析节点）的输入变量**：
- `file_content`: `{{节点1.student_file_content}}`
  - 这是学生作业文件的文本内容
- `questions_info`: `{{节点2.questions_info}}`
  - 这是标准答案数组（从节点2获取）
- `standard_answers_map`: `{{节点2.standard_answers_map}}`（可选）
  - 这是标准答案映射表（如果需要直接使用映射表）

**建议**：
- 节点1的名称设置为 **"学生作业加载"** 或 **"节点1"**（清晰明了）
- 节点2的名称设置为 **"标准答案处理"** 或 **"节点2"**（清晰明了）
- 这样所有后续节点的引用都清晰明确

---

### 节点3：输入解析节点

**节点类型**：代码执行

**⚠️ 重要提示：变量选择限制**
- 节点3只能选择左侧变量列表中**显示的变量**
- 不能手动输入变量名，必须从列表中选择
- 如果变量不在列表中，说明前面的节点没有正确输出

**输入变量配置（根据您的界面）**：

根据您提供的界面，节点3可以选择的变量有：

1. **从 HTTP 请求节点（节点1）获取学生作业**：
   - ✅ `HTTP 请求 / {x} body String` - **选择这个！**
     - 这就是学生作业文件的文本内容
     - 在代码中对应的参数名：`file_content`
   - ❌ `HTTP 请求 / {x} files Array[File]` - 不选（这是文件对象，不是文本）

2. **从标准答案处理节点（节点2）获取标准答案**：
   - ✅ `标准答案处理 / {x} questions_info Array[Object]` - **选择这个！**
     - 这是标准答案数组
     - 在代码中对应的参数名：`questions_info`
   - ✅ `标准答案处理 / {x} standard_answers_map Object` - **可选**
     - 这是标准答案映射表
     - 在代码中对应的参数名：`standard_answers_map`（可选）

3. **从用户输入获取其他参数**：
   - ✅ `用户输入 / {x} scoring_points String` - **选择这个！**
     - 这是评分维度
     - 在代码中对应的参数名：`scoring_points`
   - ✅ `用户输入 / {x} default_max_score Number` - **选择这个！**
     - 这是默认满分
     - 在代码中对应的参数名：`default_max_score`

**配置步骤（一步一步来）**：

1. **找到输入变量配置区域**（在代码编辑器上方）
2. **点击每个输入变量字段**，会弹出变量选择列表
3. **从左侧变量列表中选择对应的变量**：
   - 第一个输入变量：选择 `HTTP 请求 / {x} body String`
   - 第二个输入变量：选择 `标准答案处理 / {x} questions_info Array[Object]`
   - 第三个输入变量：选择 `用户输入 / {x} scoring_points String`
   - 第四个输入变量：选择 `用户输入 / {x} default_max_score Number`

**⚠️ 注意**：
- 变量选择界面中，`{x}` 表示这是某个节点的输出
- `HTTP 请求` 就是节点1（学生作业加载节点）
- `标准答案处理` 就是节点2（标准答案处理节点）
- `用户输入` 就是工作流开始节点的输入参数

**代码内容**（根据您的界面调整）：
```python
def parser(file_content, questions_info, scoring_points, default_max_score):
    try:
        import json
        
        # 解析文件内容（兼容HTTP请求节点返回的字符串格式）
        student_content = ""
        if file_content:
            # HTTP请求节点通常返回字符串格式
            if isinstance(file_content, str):
                student_content = file_content
            # 兼容其他可能的格式
            elif hasattr(file_content, 'content'):
                student_content = file_content.content.decode('utf-8', errors='ignore')
            elif hasattr(file_content, 'read'):
                student_content = file_content.read().decode('utf-8', errors='ignore')
        
        # 验证输入
        errors = []
        if not student_content:
            errors.append("学生答案文档内容为空")
        
        # 处理 questions_info（可能是字符串或数组）
        processed_questions_info = []
        if questions_info:
            if isinstance(questions_info, str):
                # 如果是字符串，尝试解析为JSON
                try:
                    processed_questions_info = json.loads(questions_info)
                except:
                    processed_questions_info = []
            elif isinstance(questions_info, list):
                processed_questions_info = questions_info
        
        # 处理 scoring_points（可能是字符串或数组）
        processed_scoring_points = []
        if scoring_points:
            if isinstance(scoring_points, str):
                # 如果是字符串，尝试解析为JSON
                try:
                    processed_scoring_points = json.loads(scoring_points)
                except:
                    processed_scoring_points = []
            elif isinstance(scoring_points, list):
                processed_scoring_points = scoring_points
        
        # 处理 default_max_score
        final_max_score = default_max_score
        if final_max_score is None:
            final_max_score = 10.0
        elif isinstance(final_max_score, str):
            try:
                final_max_score = float(final_max_score)
            except:
                final_max_score = 10.0
        
        parsing_result = {
            "status": "success" if len(errors) == 0 else "error",
            "message": "输入解析完成" if len(errors) == 0 else "输入解析失败",
            "errors": errors,
            "file_size": len(student_content),
            "questions_count": len(processed_questions_info)
        }
        
        return {
            "parsing_result": parsing_result,
            "student_content": student_content,
            "questions_info": processed_questions_info,
            "scoring_points": processed_scoring_points,
            "default_max_score": final_max_score
        }
    except Exception as e:
        return {
            "parsing_result": {
                "status": "error",
                "message": f"输入解析异常: {str(e)}",
                "errors": [str(e)]
            },
            "student_content": "",
            "questions_info": [],
            "scoring_points": [],
            "default_max_score": 10.0
        }
```

**⚠️ 重要说明**：
- 函数名必须是 `parser`（根据您的界面显示）
- 参数顺序：`file_content`, `questions_info`, `scoring_points`, `default_max_score`
- `file_content` 对应 `HTTP 请求 / {x} body String`
- `questions_info` 对应 `标准答案处理 / {x} questions_info Array[Object]`
- `scoring_points` 对应 `用户输入 / {x} scoring_points String`（可能是字符串，需要解析）
- `default_max_score` 对应 `用户输入 / {x} default_max_score Number`

**输出变量说明**：
- `parsing_result`: 解析结果对象，包含状态、消息、错误信息、题目数量
- `student_content`: 学生答案的文本内容（字符串）
- `questions_info`: 题目信息数组（从节点2获取，已处理）
- `scoring_points`: 评分维度数组（从用户输入获取，已解析）
- `default_max_score`: 默认满分（数字）

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 在代码编辑器右下角，找到输出变量类型下拉菜单
2. 选择 **`Object`**（因为函数返回的是字典）
3. 或者点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`parsing_result`，**类型**：`Object`
   - **变量名**：`student_content`，**类型**：`String`
   - **变量名**：`questions_info`，**类型**：`Array[Object]`
   - **变量名**：`scoring_points`，**类型**：`Array[Object]`
   - **变量名**：`default_max_score`，**类型**：`Number`

**在 Dify 中如何引用**：
- 后续节点可以使用：
  - `{{输入解析.parsing_result}}` - 解析结果
  - `{{输入解析.student_content}}` - 学生答案文本
  - `{{输入解析.questions_info}}` - 题目信息数组
  - `{{输入解析.scoring_points}}` - 评分维度数组
  - `{{输入解析.default_max_score}}` - 默认满分

**⚠️ 重要提示**：
- 如果 `scoring_points` 在用户输入中是字符串格式，代码会自动解析为数组
- 如果 `questions_info` 在节点2中已经是数组，代码会直接使用
- 所有输入参数都会经过验证和处理，确保类型正确

---

### 节点4：文档处理节点

**节点类型**：代码执行

**⚠️ 重要提示：变量选择限制**
- 节点4只能选择左侧变量列表中显示的变量
- 必须从列表中选择，不能手动输入

**输入变量配置（根据变量列表选择）**：

根据节点3的输出，节点4可以选择的变量有：

1. **从输入解析节点（节点3）获取**：
   - ✅ `输入解析 / {x} student_content String` - **选择这个！**
     - 这是学生答案的文本内容
     - 在代码中对应的参数名：`student_content`
   - ✅ `输入解析 / {x} questions_info Array[Object]` - **选择这个！**
     - 这是题目信息数组
     - 在代码中对应的参数名：`questions_info`
   - ✅ `输入解析 / {x} parsing_result Object` - **选择这个！**
     - 这是解析结果对象
     - 在代码中对应的参数名：`parsing_result`
   - ✅ `输入解析 / {x} scoring_points Array[Object]` - **可选**
     - 这是评分维度数组
   - ✅ `输入解析 / {x} default_max_score Number` - **可选**
     - 这是默认满分

**配置步骤**：
1. 在输入变量配置区域，点击每个输入变量字段
2. 从左侧变量列表中选择对应的变量：
   - 第一个输入变量：选择 `输入解析 / {x} student_content String`
   - 第二个输入变量：选择 `输入解析 / {x} questions_info Array[Object]`
   - 第三个输入变量：选择 `输入解析 / {x} parsing_result Object`

**代码内容**（根据实际输入变量调整）：
```python
def document_processor(student_content, questions_info, parsing_result):
    try:
        # 检查解析结果
        if parsing_result and parsing_result.get('status') != 'success':
            return {
                "processing_result": {
                    "status": "error",
                    "message": "输入解析失败，无法处理文档",
                    "errors": parsing_result.get('errors', [])
                },
                "student_data": {},
                "standard_answers_map": {}
            }
        
        import re
        
        # 清理文本
        def clean_text(text):
            if not text: return ""
            text = re.sub(r'\n\s*\n', '\n\n', text)
            text = re.sub(r'[ \t]+', ' ', text)
            return text.strip()
        
        cleaned_student = clean_text(student_content)
        
        # 从 questions_info 构建 standard_answers_map
        standard_answers_map = {}
        if questions_info:
            for q_info in questions_info:
                q_id = q_info.get('questionId')
                if q_id:
                    standard_answers_map[str(q_id)] = {
                        "questionId": q_id,
                        "questionText": q_info.get('questionText', ''),
                        "standardAnswer": q_info.get('standardAnswer', ''),
                        "maxScore": q_info.get('maxScore', 10.0)
                    }
        
        student_data = {
            "cleaned_text": cleaned_student,
            "content_length": len(cleaned_student),
            "line_count": cleaned_student.count('\n') + 1
        }
        
        return {
            "processing_result": {
                "status": "success",
                "message": "文档处理完成"
            },
            "student_data": student_data,
            "standard_answers_map": standard_answers_map
        }
    except Exception as e:
        return {
            "processing_result": {
                "status": "error",
                "message": f"文档处理失败: {str(e)}",
                "errors": [str(e)]
            },
            "student_data": {},
            "standard_answers_map": {}
        }
```

**⚠️ 重要说明**：
- 函数参数：`student_content`, `questions_info`, `parsing_result`
- `standard_answers_map` 不再作为输入参数，而是在代码中从 `questions_info` 构建
- 这样更符合实际变量选择的情况

**输出变量说明**：
- `processing_result`: 处理结果对象，包含状态、消息、错误信息
- `student_data`: 学生数据对象，包含清理后的文本、内容长度、行数等
- `standard_answers_map`: 标准答案映射（字典格式），key是题目ID，value是题目信息

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`processing_result`，**类型**：`Object`
   - **变量名**：`student_data`，**类型**：`Object`
   - **变量名**：`standard_answers_map`，**类型**：`Object`

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{文档处理.processing_result}}`、`{{文档处理.student_data}}`、`{{文档处理.standard_answers_map}}` 等

---

### 节点5：题目匹配提示词准备

**节点类型**：代码执行

**输入变量**：
- `student_data`: {{文档处理.student_data}}
- `standard_answers_map`: {{文档处理.standard_answers_map}}
- `scoring_points`: {{输入解析.scoring_points}}
- `default_max_score`: {{输入解析.default_max_score}}

**代码内容**：
```python
def prepare_matching_prompt(student_data, standard_answers_map, scoring_points, default_max_score):
    try:
        import json
        
        # 构建评分要点字符串
        scoring_points_str = ""
        if scoring_points:
            for point in scoring_points:
                point_name = point.get('point', point.get('name', ''))
                weight = point.get('weight', point.get('value', 1.0))
                scoring_points_str += f"- {point_name}: 权重{weight}\n"
        else:
            scoring_points_str = "- 答案正确性: 权重7\n- 解题过程: 权重2\n- 表达规范: 权重1\n"
        
        # 构建标准答案信息
        standard_answers_info = json.dumps(standard_answers_map, ensure_ascii=False, indent=2)
        
        prompt = f"""
你是一个专业的试卷分析助手，需要从学生答案文档中提取所有题目，并与标准答案进行匹配。

标准答案信息：
{standard_answers_info}

评分维度：
{scoring_points_str}

默认满分：{default_max_score}

学生答案内容：
{student_data.get('cleaned_text', '')}

任务要求：
1. 仔细分析学生答案文档，识别所有题目（通过题号、序号等）
2. 为每个题目匹配对应的标准答案（从标准答案信息中查找）
3. 如果题目ID能匹配，使用对应的标准答案和满分
4. 如果无法匹配，使用默认满分和通用评分标准
5. 为每个题目生成完整的结构化数据

输出必须严格按照以下JSON格式：
{{
  "summary": "整体分析总结",
  "totalScore": 100.0,
  "questions": [
    {{
      "questionId": 1,
      "questionNumber": "1",
      "questionText": "完整的题干内容...",
      "studentAnswer": "学生的具体答案内容...",
      "standardAnswer": "对应的标准答案内容...",
      "maxScore": 10.0,
      "questionType": "short_answer",
      "knowledgePoint": "相关知识点",
      "scoringPoints": [
        {{"point": "答案正确性", "weight": 7}},
        {{"point": "解题过程", "weight": 2}},
        {{"point": "表达规范", "weight": 1}}
      ]
    }}
  ]
}}

请开始分析：
"""
        
        return {
            "matching_prompt": prompt,
            "prompt_preparation_status": {
                "status": "success",
                "message": "题目匹配提示词准备完成"
            }
        }
    except Exception as e:
        return {
            "matching_prompt": f"错误：提示词准备失败 - {str(e)}",
            "prompt_preparation_status": {
                "status": "error",
                "message": f"提示词准备失败: {str(e)}"
            }
        }
```

**输出变量说明**：
- `matching_prompt`: 题目匹配的提示词（字符串）
- `prompt_preparation_status`: 提示词准备状态对象，包含状态、消息

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`matching_prompt`，**类型**：`String`
   - **变量名**：`prompt_preparation_status`，**类型**：`Object`

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{题目匹配提示词准备.matching_prompt}}`、`{{题目匹配提示词准备.prompt_preparation_status}}` 等

---

### 节点6：题目匹配与解析

**节点类型**：LLM节点

**模型选择**：llama3.2 CHAT（或你配置的其他模型）

**上下文设置**：
- **SYSTEM提示词**：`{{题目匹配提示词准备.matching_prompt}}`

**说明**：
- 这个节点会同时使用**学生答案**和**标准答案**
- 学生答案来自：`{{文档处理.student_data.cleaned_text}}`（在节点5的提示词中已包含）
- 标准答案来自：`{{文档处理.standard_answers_map}}`（在节点5的提示词中已包含）
- LLM会分析学生答案文档，提取题目，并与标准答案进行匹配

**输出变量名**：`matching_result`

**输出变量说明**：
- `matching_result`: LLM返回的题目匹配结果（字符串格式，包含JSON）

**在 Dify 中配置输出变量类型**（LLM节点通常自动设置）：
- **变量名**：`matching_result`，**类型**：`String`
- LLM节点会自动设置输出变量，通常不需要手动配置

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{题目匹配与解析.matching_result}}`

**注意**：
- 这个输出是LLM返回的文本，可能包含JSON格式的数据
- 需要在下一个节点（节点7）中解析JSON

---

### 节点7：批改准备节点

**节点类型**：代码执行

**输入变量**：
- `matching_result`: {{题目匹配与解析.matching_result}}
- `standard_answers_map`: {{文档处理.standard_answers_map}}
- `scoring_points`: {{输入解析.scoring_points}}
- `default_max_score`: {{输入解析.default_max_score}}

**代码内容**：
```python
def grading_preparer(matching_result, standard_answers_map, scoring_points, default_max_score):
    try:
        import json
        import re
        
        # 解析LLM输出
        result_text = matching_result if isinstance(matching_result, str) else str(matching_result)
        json_match = re.search(r'\{.*\}', result_text, re.DOTALL)
        
        if not json_match:
            return {
                "preparation_result": {
                    "status": "error",
                    "message": "无法从LLM输出中提取JSON"
                },
                "grading_data": {},
                "gradable_questions": []
            }
        
        try:
            data = json.loads(json_match.group())
        except json.JSONDecodeError as e:
            return {
                "preparation_result": {
                    "status": "error",
                    "message": f"JSON解析失败: {str(e)}"
                },
                "grading_data": {},
                "gradable_questions": []
            }
        
        # 处理题目数据
        questions = data.get('questions', [])
        validated_questions = []
        
        for question in questions:
            # 设置默认值
            if 'maxScore' not in question:
                question['maxScore'] = default_max_score
            if 'questionType' not in question:
                question['questionType'] = 'short_answer'
            
            # 如果题目ID存在，尝试从标准答案映射中补充信息
            q_id = question.get('questionId')
            if q_id and str(q_id) in standard_answers_map:
                std_info = standard_answers_map[str(q_id)]
                if not question.get('standardAnswer'):
                    question['standardAnswer'] = std_info.get('standardAnswer', '')
                if not question.get('questionText'):
                    question['questionText'] = std_info.get('questionText', '')
                if 'maxScore' not in question:
                    question['maxScore'] = std_info.get('maxScore', default_max_score)
            
            # 设置评分点
            if 'scoringPoints' not in question or not question['scoringPoints']:
                if scoring_points:
                    question['scoringPoints'] = scoring_points
                else:
                    question['scoringPoints'] = [
                        {"point": "答案正确性", "weight": 7},
                        {"point": "解题过程", "weight": 2},
                        {"point": "表达规范", "weight": 1}
                    ]
            
            validated_questions.append(question)
        
        # 筛选可批改的题目（必须有标准答案和学生答案）
        gradable_questions = [
            q for q in validated_questions
            if q.get('standardAnswer') and q.get('studentAnswer')
        ]
        
        return {
            "preparation_result": {
                "status": "success",
                "message": f"准备完成，{len(gradable_questions)}道题目可以批改"
            },
            "grading_data": {
                "summary": data.get('summary', ''),
                "all_questions": validated_questions,
                "gradable_questions": gradable_questions
            },
            "gradable_questions": gradable_questions
        }
    except Exception as e:
        return {
            "preparation_result": {
                "status": "error",
                "message": f"准备过程异常: {str(e)}"
            },
            "grading_data": {},
            "gradable_questions": []
        }
```

**输出变量说明**：
- `preparation_result`: 准备结果对象，包含状态、消息
- `grading_data`: 批改数据对象，包含汇总信息、所有题目、可批改题目
- `gradable_questions`: 可批改的题目数组（这是迭代节点的数据源）

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`preparation_result`，**类型**：`Object`
   - **变量名**：`grading_data`，**类型**：`Object`
   - **变量名**：`gradable_questions`，**类型**：`Array[Object]`

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{批改准备.preparation_result}}`、`{{批改准备.grading_data}}`、`{{批改准备.gradable_questions}}` 等

---

### 节点8：迭代节点

**节点类型**：迭代（Iterator）

**配置**：
- **迭代数据源**：`{{批改准备.gradable_questions}}`
- **迭代变量名**：`item` 或 `current_question`（根据Dify版本，默认可能是 `item`）
- **说明**：对每道可批改的题目进行逐一处理

**重要**：
- 查看左侧变量列表中的"当前迭代"部分，确认实际的迭代变量名
- 如果显示的是 `item`，则在节点9的提示词中使用 `{{item}}`
- 如果显示的是 `current_question`，则在节点9的提示词中使用 `{{current_question}}`

**子节点连接**：迭代节点内部包含节点9（单题批改节点）

**输出变量说明**：
- 迭代节点会自动收集内部所有子节点（节点9）的输出
- 输出是一个数组，包含所有题目的批改结果
- **重要**：需要在迭代节点设置中启用"收集输出"选项

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 在迭代节点设置中找到"收集输出"或"Collect Output"选项
2. 启用该选项
3. 设置输出变量名：`graded_questions_list`（或使用默认名称）
4. **变量类型**：`Array[Object]`（因为收集的是多个题目的批改结果对象）

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{迭代.graded_questions_list}}` 或 `{{迭代.所有输出}}` 或 `{{迭代.output}}`（具体名称取决于Dify版本和您的设置）

**配置步骤**：
1. 在迭代节点设置中找到"收集输出"或"Collect Output"选项
2. 启用该选项
3. 设置输出变量名：`graded_questions_list`
4. 选择输出变量类型：`Array[Object]`

---

### 节点9：单题批改节点（迭代内部）

**节点类型**：LLM节点

**输入变量**：
- `current_question`: {{迭代.current_question}} 或 {{迭代.item}}（根据迭代节点的变量名）
- `scoring_points`: {{输入解析.scoring_points}}（可选，如果题目中已包含评分点）

**重要说明：上下文配置 vs 提示词中的变量引用**

⚠️ **关键点**：LLM节点的"上下文"配置是可选的，不是必需的！

- **"上下文"配置**：只能选择一个变量，用于特殊的上下文功能
- **提示词中的变量引用**：可以在提示词中直接使用 `{{变量名}}` 引用多个变量
- **推荐方式**：直接在SYSTEM提示词中使用变量引用，不需要在"上下文"中配置

**配置步骤**：

1. **模型选择**：
   - 选择您配置的模型（如 `llama3.2 CHAT`）

2. **上下文配置**（可选，可以不配置）：
   - 如果"上下文"部分显示 `迭代 / {x} item Object`，可以选择它
   - 或者直接留空，不选择任何上下文
   - **注意**：即使不选择上下文，也可以在提示词中使用变量

3. **SYSTEM提示词配置**（重要！）：
   - 在SYSTEM提示词文本框中，直接使用变量引用
   - 如果迭代变量名是 `item`，使用 `{{item}}`
   - 如果迭代变量名是 `current_question`，使用 `{{current_question}}`
   - 可以在提示词中同时使用多个变量

⚠️ **重要提示：变量属性访问**

如果您在输入 `{{item.questionId}}` 时，系统只能识别到 `item`，无法细化到属性，请按以下方式解决：

**方法1：直接手动输入完整路径（推荐）** ✅

**操作步骤**：
1. 在SYSTEM提示词文本框中，**直接手动输入**（不要使用变量插入按钮）
2. 输入完整的变量路径，例如：
   ```
   - 题目ID：{{item.questionId}}
   - 题号：{{item.questionNumber}}
   - 题干：{{item.questionText}}
   - 标准答案：{{item.standardAnswer}}
   - 学生答案：{{item.studentAnswer}}
   - 满分：{{item.maxScore}}
   - 题目类型：{{item.questionType}}
   ```

3. **重要**：
   - 即使您使用变量插入按钮，系统可能只显示识别到 `item`
   - 这是**正常的**，因为变量插入功能只识别对象本身
   - 但您**手动输入**的 `{{item.questionId}}` 等路径，系统运行时**能正确解析**
   - Dify的模板引擎支持这种点号访问语法

4. **验证**：
   - 保存配置后，运行一次测试
   - 如果LLM的输出中包含了正确的题目信息，说明解析成功

**方法2：使用代码执行节点预处理（如果方法1不行）**
- 在迭代节点内部，在LLM节点之前添加一个代码执行节点
- 代码执行节点提取 `item` 的所有属性，输出为单独的变量
- LLM节点使用这些单独的变量

**方法3：在提示词中使用整个对象**
- 如果属性访问有问题，可以在提示词中使用 `{{item}}`，然后在提示词中说明对象结构
- 让LLM自己从对象中提取需要的属性（不推荐，但可以作为备选方案）

**SYSTEM提示词**（根据您的迭代变量名调整）：
```
你是一个专业的阅卷老师，需要对学生的答案进行评分。

题目信息：
- 题目ID：{{item.questionId}}
- 题号：{{item.questionNumber}}
- 题干：{{item.questionText}}
- 标准答案：{{item.standardAnswer}}
- 学生答案：{{item.studentAnswer}}
- 满分：{{item.maxScore}}
- 题目类型：{{item.questionType}}

评分维度：
{{#each item.scoringPoints}}
- {{this.point}}: 权重{{this.weight}}
{{/each}}
```

**或者如果您的迭代变量名是 `current_question`，使用以下版本**：
```
你是一个专业的阅卷老师，需要对学生的答案进行评分。

题目信息：
- 题目ID：{{current_question.questionId}}
- 题号：{{current_question.questionNumber}}
- 题干：{{current_question.questionText}}
- 标准答案：{{current_question.standardAnswer}}
- 学生答案：{{current_question.studentAnswer}}
- 满分：{{current_question.maxScore}}
- 题目类型：{{current_question.questionType}}

评分维度：
{{#each current_question.scoringPoints}}
- {{this.point}}: 权重{{this.weight}}
{{/each}}

评分要求：
1. 仔细对比学生答案与标准答案
2. 根据评分维度，为每个维度给出得分
3. 计算总分（不超过满分）
4. 给出详细的反馈意见
5. 判断答案是否正确（总分达到满分的80%以上视为正确）

输出必须严格按照以下JSON格式：
{
  "questionId": {{item.questionId}},
  "questionNumber": "{{item.questionNumber}}",
  "questionText": "{{item.questionText}}",
  "studentAnswer": "{{item.studentAnswer}}",
  "standardAnswer": "{{item.standardAnswer}}",
  "maxScore": {{item.maxScore}},
  "score": 8.5,
  "isCorrect": true,
  "feedback": "答案基本正确，但解题过程不够详细...",
  "pointScores": [
    {"point": "答案正确性", "score": 6.0, "maxScore": 7.0, "comment": "答案正确"},
    {"point": "解题过程", "score": 1.5, "maxScore": 2.0, "comment": "过程不够详细"},
    {"point": "表达规范", "score": 1.0, "maxScore": 1.0, "comment": "表达清晰"}
  ],
  "knowledgePoint": "{{item.knowledgePoint}}",
  "questionType": "{{item.questionType}}"
}

请开始评分：
```

**注意**：如果您的迭代变量名不是 `item`，请将提示词中所有的 `{{item}}` 替换为您的实际变量名（如 `{{current_question}}`）

**输出变量配置**：

1. **输出变量**（在页面底部，点击展开）：
   - 点击"+"号添加输出变量
   - **变量名**：`graded_question`
   - **类型**：选择 `String`（LLM返回的是文本，包含JSON）

2. **其他设置**：
   - **失败时重试**：可以开启（可选）
   - **结构化输出**：可以关闭（因为我们在提示词中已经要求JSON格式）

**输出变量说明**：
- `graded_question`: 单个题目的批改结果（字符串格式，包含JSON）
  - 包含：`questionId`、`questionNumber`、`questionText`、`studentAnswer`、`standardAnswer`、`maxScore`、`score`、`isCorrect`、`feedback`、`pointScores` 等字段
  - 注意：虽然内容是JSON格式，但LLM节点输出的是字符串，需要在后续节点中解析

**在 Dify 中如何引用**：
- 此节点在迭代节点内部，输出会被迭代节点自动收集
- 不需要手动引用，迭代节点会自动收集所有 `graded_question` 输出

**说明**：
- 此节点在迭代节点内部，会对每道题目执行一次
- 输出单个题目的批改结果
- 迭代节点会自动收集所有题目的批改结果，形成数组

**配置要点总结**：
1. ✅ **上下文配置**：可选，可以不选择，或者选择迭代的 `item`
2. ✅ **提示词中的变量**：直接在SYSTEM提示词中使用 `{{item.xxx}}` 或 `{{current_question.xxx}}`
3. ✅ **多个变量**：可以在提示词中同时使用多个变量，不需要在"上下文"中配置
4. ✅ **输出变量**：设置为 `graded_question`，类型为 `String`
5. ✅ **变量属性访问**：如果系统只能识别到 `item`，直接手动输入完整的 `{{item.questionId}}` 等路径即可，系统运行时能正确解析

**输出格式示例**：
```json
{
  "questionId": 1,
  "questionNumber": "1",
  "questionText": "题目内容",
  "studentAnswer": "学生答案",
  "standardAnswer": "标准答案",
  "maxScore": 10.0,
  "score": 8.5,
  "isCorrect": true,
  "feedback": "答案基本正确...",
  "pointScores": [
    {"point": "答案正确性", "score": 6.0, "maxScore": 7.0, "comment": "答案正确"}
  ]
}
```

---

### 节点10：结果汇总节点

**节点类型**：代码执行

**输入变量配置**（根据您提供的图片，迭代节点的输出变量是 `output`）：

1. **在节点10的输入变量部分，点击"+"号添加以下变量**：

   - **变量名**：`graded_questions`
   - **变量值**：`{{迭代.output}}`
     - ⚠️ **重要**：根据您的图片，迭代节点的输出变量名是 `output`（类型显示为 `Array[String]`）
     - 虽然类型显示为 `Array[String]`，但实际内容是JSON字符串数组，代码会自动解析

   - **变量名**：`grading_data`
   - **变量值**：`{{批改准备.grading_data}}`

   - **变量名**：`summary`
   - **变量值**：`{{批改准备.grading_data.summary}}`
     - ⚠️ **注意**：如果左侧列表中没有显示 `grading_data.summary`，可以：
       - 方法1：手动输入完整路径：`{{批改准备.grading_data.summary}}`
       - 方法2：先引用 `{{批改准备.grading_data}}`，然后在代码中使用 `grading_data.get('summary')` 访问

2. **如果左侧变量列表中没有显示嵌套属性**（如 `grading_data` 或 `grading_data.summary`）：
   - **可以直接手动输入**完整的变量路径
   - 例如：`{{批改准备.grading_data}}` 或 `{{批改准备.grading_data.summary}}`
   - Dify 支持点号访问嵌套属性，即使不在列表中也能正常工作

3. **关于迭代节点的 `output` 变量**：
   - 类型显示为 `Array[String]` 是正常的
   - 因为节点9（LLM节点）输出的是字符串格式的JSON
   - 节点10的代码会自动解析这些JSON字符串

4. **如何从左侧变量列表选择变量**：
   - 在左侧变量列表中，找到 **"迭代"** 分类
   - 点击 `output` (Array[String]) 变量
   - 它会自动插入到输入变量中，格式为：`{{迭代.output}}`
   - 如果左侧列表中没有显示 `grading_data`，可以：
     - 找到 **"批改准备"** 分类
     - 点击 `grading_data` (Object) 变量
     - 或者手动输入：`{{批改准备.grading_data}}`

5. **如果左侧变量列表中没有显示某个变量**：
   - 可以**手动输入**变量引用，例如：`{{批改准备.grading_data.summary}}`
   - Dify 支持手动输入变量路径，即使不在列表中也能正常工作

**代码内容**：
```python
def result_aggregator(graded_questions, grading_data, summary):
    try:
        import json
        
        # 处理迭代结果（迭代节点收集的是字符串数组 Array[String]）
        all_graded = []
        if isinstance(graded_questions, list):
            all_graded = graded_questions
        elif hasattr(graded_questions, '__iter__'):
            all_graded = list(graded_questions)
        
        # 确保每个结果都是字典格式
        # 注意：迭代节点收集的是字符串数组（每个元素是JSON字符串），需要解析
        processed_questions = []
        for item in all_graded:
            if isinstance(item, dict):
                # 如果已经是字典，直接使用
                processed_questions.append(item)
            elif isinstance(item, str):
                # 如果是字符串（JSON格式），需要解析
                try:
                    parsed = json.loads(item)
                    if isinstance(parsed, dict):
                        processed_questions.append(parsed)
                    elif isinstance(parsed, list):
                        # 如果解析后是数组，展开它
                        processed_questions.extend([p for p in parsed if isinstance(p, dict)])
                except json.JSONDecodeError as e:
                    # JSON解析失败，跳过这个项目
                    print(f"JSON解析失败: {item[:50]}... 错误: {str(e)}")
                    pass
        
        # 处理 summary（如果传入的是 None 或空字符串，尝试从 grading_data 获取）
        final_summary = summary
        if not final_summary and grading_data:
            if isinstance(grading_data, dict):
                final_summary = grading_data.get('summary', '')
            elif isinstance(grading_data, str):
                try:
                    grading_dict = json.loads(grading_data)
                    final_summary = grading_dict.get('summary', '') if isinstance(grading_dict, dict) else ''
                except:
                    pass
        
        # 计算总分
        total_score = sum(q.get('score', 0) for q in processed_questions)
        total_max_score = sum(q.get('maxScore', 0) for q in processed_questions)
        
        # 统计正确率
        correct_count = sum(1 for q in processed_questions if q.get('isCorrect', False))
        total_count = len(processed_questions)
        accuracy = (correct_count / total_count * 100) if total_count > 0 else 0
        
        # 构建汇总结果
        aggregated_result = {
            "summary": final_summary or f"共批改{total_count}道题目，正确{correct_count}道，正确率{accuracy:.1f}%",
            "totalScore": round(total_score, 2),
            "totalMaxScore": round(total_max_score, 2),
            "accuracy": round(accuracy, 2),
            "correctCount": correct_count,
            "totalCount": total_count,
            "questions": processed_questions
        }
        
        return {
            "aggregation_result": {
                "status": "success",
                "message": f"汇总完成，共{total_count}道题目"
            },
            "structured_output": aggregated_result
        }
    except Exception as e:
        return {
            "aggregation_result": {
                "status": "error",
                "message": f"汇总失败: {str(e)}"
            },
            "structured_output": {
                "summary": f"汇总失败: {str(e)}",
                "totalScore": 0.0,
                "totalMaxScore": 0.0,
                "accuracy": 0.0,
                "correctCount": 0,
                "totalCount": 0,
                "questions": []
            }
        }
```

**输出变量说明**：
- `aggregation_result`: 汇总结果对象，包含状态、消息
- `structured_output`: 结构化的输出对象，包含汇总信息、总分、题目列表等

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 点击"输出变量"部分的"+"号，添加以下输出变量：
   - **变量名**：`aggregation_result`，**类型**：`Object`
   - **变量名**：`structured_output`，**类型**：`Object`

**在 Dify 中如何引用**：
- 后续节点可以使用：`{{结果汇总.aggregation_result}}`、`{{结果汇总.structured_output}}` 等

**注意**：
- 这个节点的输出变量名在代码中返回的是字典，Dify会自动解析
- 如果Dify要求设置输出变量名，可以设置为：`final_result`

---

### 节点11：输出格式化节点

**节点类型**：代码执行

**输入变量**：
- `structured_output`: {{结果汇总.structured_output}}
- `aggregation_result`: {{结果汇总.aggregation_result}}

**代码内容**：
```python
def output_formatter(structured_output, aggregation_result):
    try:
        import json
        
        # 验证汇总结果
        if aggregation_result.get('status') != 'success':
            return {
                "error": True,
                "message": aggregation_result.get('message', '汇总失败'),
                "data": {
                    "outputs": {
                        "structured_output": structured_output
                    }
                }
            }
        
        # 确保输出格式符合代码期望
        formatted_output = {
            "data": {
                "outputs": {
                    "structured_output": structured_output
                }
            }
        }
        
        return formatted_output
    except Exception as e:
        return {
            "error": True,
            "message": f"格式化失败: {str(e)}",
            "data": {
                "outputs": {
                    "structured_output": {
                        "summary": f"格式化失败: {str(e)}",
                        "totalScore": 0.0,
                        "questions": []
                    }
                }
            }
        }
```

**输出变量说明**：
- `formatted_output`: 格式化后的最终输出（字典格式）
  - 包含 `data.outputs.structured_output` 结构
  - 这是工作流的最终输出，会被后端代码接收

**在 Dify 中配置输出变量类型**（按照图片中的方式）：
1. 点击"输出变量"部分的"+"号，添加输出变量：
   - **变量名**：`formatted_output`，**类型**：`Object`

**在 Dify 中如何引用**：
- 这是工作流的最终输出，不需要后续节点引用
- 后端代码会直接获取这个输出

**注意**：
- 如果Dify要求设置输出变量名，可以设置为：`formatted_output`
- 确保输出格式完全符合代码期望的结构

**输出格式示例**：
```json
{
  "data": {
    "outputs": {
      "structured_output": {
        "summary": "...",
        "totalScore": 85.0,
        "questions": [...]
      }
    }
  }
}
```

---

## 📋 所有节点输出变量总览表

为了方便您配置，这里是所有节点的输出变量清单（包含数据类型）：

| 节点编号 | 节点名称 | 输出变量名 | 数据类型 | 说明 | 后续节点如何引用 |
|---------|---------|-----------|---------|------|----------------|
| 节点0 | 开始节点 | 无 | - | 自动接收inputs参数 | 直接使用 `{{inputs.xxx}}` |
| **节点1** | **学生作业加载** | `student_file_content` | `String` | 学生作业文件内容（字符串） | `{{节点1.student_file_content}}` |
| **节点2** | **标准答案处理** | `processing_result` | `Object` | 处理结果对象 | `{{节点2.processing_result}}` |
| **节点2** | **标准答案处理** | `standard_answers_map` | `Object` | 标准答案映射 | `{{节点2.standard_answers_map}}` |
| **节点2** | **标准答案处理** | `questions_info` | `Array[Object]` | 题目信息数组 | `{{节点2.questions_info}}` |
| **节点2** | **标准答案处理** | `total_questions` | `Number` | 题目总数 | `{{节点2.total_questions}}` |
| 节点3 | 输入解析 | `parsing_result` | `Object` | 解析结果对象 | `{{输入解析.parsing_result}}` |
| 节点3 | 输入解析 | `student_content` | `String` | 学生答案文本 | `{{输入解析.student_content}}` |
| 节点3 | 输入解析 | `questions_info` | `Array[Object]` | 题目信息数组 | `{{输入解析.questions_info}}` |
| 节点3 | 输入解析 | `standard_answers_map` | `Object` | 标准答案映射 | `{{输入解析.standard_answers_map}}` |
| 节点3 | 输入解析 | `scoring_points` | `Array[Object]` | 评分维度数组 | `{{输入解析.scoring_points}}` |
| 节点3 | 输入解析 | `default_max_score` | `Number` | 默认满分 | `{{输入解析.default_max_score}}` |
| 节点4 | 文档处理 | `processing_result` | `Object` | 处理结果对象 | `{{文档处理.processing_result}}` |
| 节点4 | 文档处理 | `student_data` | `Object` | 学生数据对象 | `{{文档处理.student_data}}` |
| 节点4 | 文档处理 | `standard_answers_map` | `Object` | 标准答案映射 | `{{文档处理.standard_answers_map}}` |
| 节点5 | 题目匹配提示词准备 | `matching_prompt` | `String` | 提示词（字符串） | `{{题目匹配提示词准备.matching_prompt}}` |
| 节点5 | 题目匹配提示词准备 | `prompt_preparation_status` | `Object` | 准备状态对象 | `{{题目匹配提示词准备.prompt_preparation_status}}` |
| 节点6 | 题目匹配与解析 | `matching_result` | `String` | LLM返回的匹配结果 | `{{题目匹配与解析.matching_result}}` |
| 节点7 | 批改准备 | `preparation_result` | `Object` | 准备结果对象 | `{{批改准备.preparation_result}}` |
| 节点7 | 批改准备 | `grading_data` | `Object` | 批改数据对象 | `{{批改准备.grading_data}}` |
| 节点7 | 批改准备 | `gradable_questions` | `Array[Object]` | 可批改题目数组 | `{{批改准备.gradable_questions}}` |
| 节点8 | 迭代节点 | `graded_questions_list` | `Array[Object]` | 收集所有批改结果 | `{{迭代.graded_questions_list}}` |
| 节点9 | 单题批改 | `graded_question` | `String` | 单个题目批改结果（JSON字符串） | 在迭代内部使用 |
| 节点10 | 结果汇总 | `aggregation_result` | `Object` | 汇总结果对象 | `{{结果汇总.aggregation_result}}` |
| 节点10 | 结果汇总 | `structured_output` | `Object` | 结构化输出对象 | `{{结果汇总.structured_output}}` |
| 节点11 | 输出格式化 | `formatted_output` | `Object` | 最终格式化输出 | 工作流最终输出 |

### 💡 使用提示

1. **节点名称要一致**：
   - 如果节点2的名称是"文件加载"，节点3就要用 `{{文件加载.file_content}}`
   - 如果节点2的名称是"批量下载为文本"，节点3就要用 `{{批量下载为文本.file_content}}`

2. **输出变量引用格式**：
   - 格式：`{{节点名称.输出变量名}}`
   - 例如：`{{输入解析.student_content}}`

3. **迭代节点的输出**：
   - 迭代节点会自动收集内部所有子节点的输出
   - 需要在迭代节点设置中启用"收集输出"选项
   - 输出是一个数组，包含所有迭代结果

4. **代码执行节点的输出**：
   - 代码执行节点返回的字典会自动成为输出变量
   - 可以直接通过 `{{节点名称.键名}}` 引用

5. **配置输出变量类型的方法**（按照您提供的图片）：
   - 在代码执行节点的配置页面，找到"输出变量"部分
   - 点击"+"号添加输出变量
   - 填写变量名（要和代码中return的键名一致）
   - 在下拉菜单中选择正确的数据类型：
     - `String`：字符串类型
     - `Number`：数字类型
     - `Boolean`：布尔类型（true/false）
     - `Object`：对象类型（字典）
     - `Array[String]`：字符串数组
     - `Array[Number]`：数字数组
     - `Array[Object]`：对象数组
   - 可以添加多个输出变量，每个都要设置类型

---

## 🔗 工作流节点连接顺序

```
节点0（开始） 
  ├─→ 节点1（学生作业加载）─┐
  └─→ 节点2（标准答案处理）─┤
                            ↓
                     节点3（输入解析）
                        ↓
                     节点4（文档处理）
                        ↓
                     节点5（题目匹配提示词准备）
                        ↓
                     节点6（题目匹配与解析）
                        ↓
                     节点7（批改准备）
                        ↓
                     节点8（迭代节点）
                        ├─→ 节点9（单题批改）[迭代内部]
                        ↓
                     节点10（结果汇总）
                        ↓
                     节点11（输出格式化）
                        ↓
                      结束
```

**说明**：
- 节点0（开始节点）同时提供 `document.upload_file_id` 和 `questions_info`
- 节点1和节点2可以**并行执行**（互不依赖）
- 节点3需要等待节点1和节点2都完成

---

## 📝 工作流输入参数配置

**⚠️ 重要：确保工作流输入参数与后端代码匹配！**

后端代码（已修复）使用 `inputs.put("document", fileInput)`，所以工作流**必须**使用 `document` 作为参数名。

在 Dify 工作流编辑器中，需要在"输入变量"部分配置以下参数：

### 必需参数
- `document` (Object) ⚠️ **参数名必须是 `document`，不能是 `url` 或其他名称**
  - `upload_file_id` (String): 文件ID
  - `transfer_method` (String): "local_file"
  - `type` (String): "document"

**配置步骤**：
1. 在 Dify 工作流编辑器中，找到"输入变量"或"Input Variables"部分
2. 点击"+"号添加新变量
3. **变量名**：`document`（必须完全一致）
4. **类型**：选择 `Object`
5. 在对象内部，添加以下字段：
   - `upload_file_id` (String)
   - `transfer_method` (String)
   - `type` (String)

### 可选参数
- `questions_info` (Array): 题目信息数组
  ```json
  [
    {
      "questionId": 1,
      "questionText": "题目内容",
      "standardAnswer": "标准答案",
      "maxScore": 10.0
    }
  ]
  ```
- `scoring_points` (Array): 评分维度数组
  ```json
  [
    {"point": "答案正确性", "weight": 7},
    {"point": "解题过程", "weight": 2},
    {"point": "表达规范", "weight": 1}
  ]
  ```
- `default_max_score` (Number): 默认满分，默认值 10.0

---

### ✅ 工作流配置检查清单（与后端代码匹配）

**在配置工作流之前，请确认以下内容**：

- [ ] **输入变量名必须是 `document`**（不是 `url` 或其他名称）⚠️⚠️⚠️
- [ ] **节点2（文件加载）的 URL 使用 `{{document.upload_file_id}}`**（不是 `{{url.upload_file_id}}`）
- [ ] **工作流输入参数结构**：
  ```json
  {
    "document": {
      "upload_file_id": "file-xxx",
      "transfer_method": "local_file",
      "type": "document"
    },
    "questions_info": [...],
    "scoring_points": [...],
    "default_max_score": 10.0
  }
  ```

**如果工作流之前使用的是 `url` 参数名，需要修改为 `document`**：
1. 在 Dify 工作流编辑器中，找到"输入变量"部分
2. 将 `url` 变量重命名为 `document`
3. 更新所有引用 `{{url.upload_file_id}}` 的地方为 `{{document.upload_file_id}}`
4. 保存工作流

**后端代码（已修复）**：
```java
// ✅ 正确：使用 "document"
inputs.put("document", fileInput);

// ❌ 错误：使用 "url"（已修复）
// inputs.put("url", fileInput);
```

---

## 🔄 工作流是否需要改变？

### 答案：取决于您当前的工作流配置

**情况1：如果工作流已经使用 `document` 参数名** ✅
- **不需要改变**，工作流配置已经正确
- 只需确认节点2的 URL 使用 `{{document.upload_file_id}}`

**情况2：如果工作流使用 `url` 参数名** ⚠️
- **需要修改**，将 `url` 改为 `document`
- 修改步骤：
  1. 在 Dify 工作流编辑器中，找到"输入变量"部分
  2. 将 `url` 变量重命名为 `document`
  3. 更新所有引用 `{{url.upload_file_id}}` 的地方为 `{{document.upload_file_id}}`
  4. 保存工作流

**情况3：如果工作流使用其他参数名** ⚠️
- **需要修改**，统一使用 `document`
- 确保与后端代码匹配

### 快速检查方法

1. **检查工作流输入变量**：
   - 打开 Dify 工作流编辑器
   - 查看"输入变量"部分
   - 确认是否有名为 `document` 的变量

2. **检查节点2的 URL**：
   - 打开节点2（文件加载节点）
   - 查看 URL 配置
   - 确认使用 `{{document.upload_file_id}}`

3. **测试运行**：
   - 使用测试功能运行工作流
   - 查看"上次运行"标签页
   - 如果输入显示 `1 null`，说明参数名不匹配

### 总结

- ✅ **后端代码已修复**：使用 `document` 参数名
- ✅ **工作流文档已更新**：使用 `document` 参数名
- ⚠️ **如果工作流之前使用 `url`，需要修改为 `document`**
- ✅ **节点2的 URL 配置**：使用 `{{document.upload_file_id}}`（已正确）

---

## 📤 作业上传与标准答案设置流程

### 1. 学生提交作业（前端操作）

**API端点**：`POST /api/student/{studentId}/tasks/{taskId}/submit`

**请求格式**：`multipart/form-data`

**请求参数**：
- `files`: 文件数组（支持多个文件）
- `studentId`: 学生ID（路径参数）
- `taskId`: 任务ID（路径参数）

**示例**：
```bash
curl -X POST "http://localhost:8080/api/student/1/tasks/100/submit" \
  -F "files=@homework1.pdf" \
  -F "files=@homework2.pdf"
```

**说明**：
- 学生提交的作业文件会保存在服务器本地
- 文件路径存储在 `Submission` 表的 `file_path` 字段中
- 支持上传多个文件（PDF、Word、图片等格式）

---

### 2. 教师设置标准答案（前端操作）

**方式1：创建题目时设置标准答案**

**API端点**：`POST /api/teacher/question-bank/questions?teacherId={teacherId}`

**请求体**：
```json
{
  "courseId": 1,
  "knowledgePointId": 1,
  "type": "SHORT_ANSWER",
  "body": "请简述人工智能的定义",
  "standardAnswer": "人工智能是计算机科学的一个分支，致力于创建能够执行通常需要人类智能的任务的系统...",
  "difficulty": 3
}
```

**方式2：更新题目时修改标准答案**

**API端点**：`PUT /api/teacher/question-bank/questions/{questionId}?teacherId={teacherId}`

**请求体**：
```json
{
  "courseId": 1,
  "knowledgePointId": 1,
  "type": "SHORT_ANSWER",
  "body": "请简述人工智能的定义",
  "standardAnswer": "更新后的标准答案...",
  "difficulty": 3
}
```

**说明**：
- 标准答案存储在 `Question` 表的 `standard_answer` 字段
- 当调用AI批改时，系统会自动从 `Question` 表读取标准答案
- 通过 `questions_info` 参数传递给 Dify 工作流

---

### 3. AI批改流程（后端自动处理）

当教师调用智能批改API时，系统会自动：

1. **获取学生作业文件**：
   - 从 `Submission` 表读取文件路径
   - 文件已保存在服务器本地

2. **上传文件到 Dify**：
   - 调用 `ReportAiScoreService.uploadFileToDify()` 方法
   - 上传到 Dify 云端，获取 `upload_file_id`

3. **准备标准答案**：
   - 从 `Question` 表读取所有题目的标准答案
   - 构建 `questions_info` 数组，包含：
     - `questionId`: 题目ID
     - `questionText`: 题目内容
     - `standardAnswer`: 标准答案
     - `maxScore`: 满分

4. **调用 Dify 工作流**：
   - 传递 `upload_file_id`（学生作业文件）
   - 传递 `questions_info`（标准答案数组）
   - 传递 `scoring_points`（评分维度）
   - 传递 `default_max_score`（默认满分）

---

### 4. 完整流程总结

**前端操作流程**：

1. **教师端**：
   - 创建任务（Task）
   - 创建题目（Question），设置标准答案（`standardAnswer`）
   - 将题目关联到任务

2. **学生端**：
   - 查看任务列表
   - 提交作业文件（通过 `POST /api/student/{studentId}/tasks/{taskId}/submit`）
   - 文件保存在服务器本地

3. **教师端（批改）**：
   - 调用智能批改API（`POST /api/ai-score/task/{taskId}`）
   - 系统自动：
     - 从 `Submission` 表获取学生作业文件
     - 从 `Question` 表获取标准答案
     - 上传文件到 Dify
     - 调用工作流进行批改
     - 返回批改结果

**数据流向**：
```
学生提交作业 
  → 文件保存在服务器（Submission.file_path）
  → 教师调用批改API
    → 系统读取文件路径
    → 上传到 Dify（获取 upload_file_id）
    → 从 Question 表读取标准答案
    → 构建 questions_info 数组
    → 调用 Dify 工作流
      → 工作流处理并返回结果
    → 系统保存批改结果
```

**重要说明**：
- ✅ **学生作业文件**：通过提交API上传，保存在服务器本地
- ✅ **标准答案**：通过题目管理API设置，存储在数据库的 `Question` 表中
- ✅ **文件上传到 Dify**：由后端自动完成，不需要前端操作
- ✅ **工作流调用**：由后端自动完成，前端只需要调用批改API

---

### 🔍 工作流如何区分学生作业和标准答案？

**区分方式**：通过**参数名**和**数据类型**自动区分

| 数据类型 | 参数名 | 数据格式 | 来源 | 处理方式 |
|---------|-------|---------|------|---------|
| **学生作业** | `document.upload_file_id` | 文件ID（字符串） | 学生提交的文件 | 节点2下载文件内容 |
| **标准答案** | `questions_info` | 数组（JSON） | 数据库 `Question` 表 | 直接使用，不需要下载 |

**详细说明**：

1. **学生作业（文件）**：
   - 参数：`document.upload_file_id`（例如：`"file-abc123"`）
   - 类型：文件ID字符串
   - 来源：学生通过 `POST /api/student/{studentId}/tasks/{taskId}/submit` 上传
   - 处理：节点2通过 HTTP 请求下载文件内容
   - 工作流中引用：`{{document.upload_file_id}}`

2. **标准答案（文本数据）**：
   - 参数：`questions_info`（例如：`[{"questionId": 1, "standardAnswer": "答案内容", ...}]`）
   - 类型：JSON 数组
   - 来源：数据库 `Question` 表的 `standard_answer` 字段
   - 处理：直接传递给工作流，不需要下载
   - 工作流中引用：`{{inputs.questions_info}}`

**后端代码示例**（如何准备数据）：
```java
// 1. 上传学生作业文件到 Dify
String uploadFileId = uploadFileToDify(filePath, user);

// 2. 准备文件输入对象
Map<String, Object> fileInput = new HashMap<>();
fileInput.put("upload_file_id", uploadFileId);
fileInput.put("transfer_method", "local_file");
fileInput.put("type", "document");

// 3. 从数据库读取标准答案
List<Map<String, Object>> questionsInfo = new ArrayList<>();
for (Question question : questions) {
    Map<String, Object> qInfo = new HashMap<>();
    qInfo.put("questionId", question.getId());
    qInfo.put("questionText", question.getBody());
    qInfo.put("standardAnswer", question.getStandardAnswer());  // 从数据库读取
    qInfo.put("maxScore", 10.0);
    questionsInfo.add(qInfo);
}

// 4. 调用工作流
Map<String, Object> inputs = new HashMap<>();
inputs.put("document", fileInput);  // 学生作业文件
inputs.put("questions_info", questionsInfo);  // 标准答案数组
```

**工作流内部处理**：
- 节点2（文件加载）：使用 `{{document.upload_file_id}}` 下载学生作业文件
- 节点3（输入解析）：接收 `{{inputs.questions_info}}` 获取标准答案数组
- 节点4（文档处理）：构建标准答案映射表，供后续节点使用

**总结**：
- ✅ **学生作业 = 文件**（需要下载）
- ✅ **标准答案 = 文本数据**（直接使用）
- ✅ **工作流通过参数名自动区分**，不需要手动判断

---

## 🧪 测试方法

### 1. 准备工作

#### 步骤1：学生提交作业（模拟）

```bash
# 学生提交作业
curl -X POST "http://localhost:8080/api/student/1/tasks/100/submit" \
  -F "files=@student_answer.pdf"
```

#### 步骤2：教师设置标准答案（模拟）

```bash
# 创建题目并设置标准答案
curl -X POST "http://localhost:8080/api/teacher/question-bank/questions?teacherId=1" \
  -H "Content-Type: application/json" \
  -d '{
    "courseId": 1,
    "type": "SHORT_ANSWER",
    "body": "请简述人工智能的定义",
    "standardAnswer": "人工智能是计算机科学的一个分支...",
    "difficulty": 3
  }'
```

#### 步骤3：直接测试 Dify 工作流（可选）

如果您想直接测试 Dify 工作流，可以：

1. **上传文件到 Dify**：
```bash
curl -X POST "https://api.dify.ai/v1/files/upload" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -F "file=@student_answer.pdf"
```

获取返回的 `upload_file_id`

2. **调用工作流**：
```bash
curl -X POST "https://api.dify.ai/v1/workflows/run" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "inputs": {
      "document": {
        "upload_file_id": "file-xxx",
        "transfer_method": "local_file",
        "type": "document"
      },
      "questions_info": [
        {
          "questionId": 1,
          "questionText": "请简述人工智能的定义",
          "standardAnswer": "人工智能是计算机科学的一个分支...",
          "maxScore": 10.0
        }
      ],
      "scoring_points": [
        {"point": "答案正确性", "weight": 7},
        {"point": "解题过程", "weight": 2},
        {"point": "表达规范", "weight": 1}
      ],
      "default_max_score": 10.0
    }
  }'
```

### 2. 验证输出格式

检查返回的 JSON 是否包含：
```json
{
  "data": {
    "outputs": {
      "structured_output": {
        "summary": "...",
        "totalScore": 85.0,
        "questions": [...]
      }
    }
  }
}
```

---

## ⚠️ 常见问题

### 问题1：迭代节点无法收集输出

**解决方案**：
- 确保迭代节点的"收集输出"选项已启用
- 检查迭代变量名是否正确
- 验证子节点的输出变量名

### 问题2：LLM输出格式不正确

**解决方案**：
- 在提示词中明确要求JSON格式
- 使用代码节点进行JSON提取和验证
- 添加错误处理逻辑

### 问题3：文件加载失败

**解决方案**：
- 确认文件已通过 `/files/upload` 上传
- 验证 `upload_file_id` 是否正确
- 检查文件类型是否支持

### 问题3.1：HTTP请求节点返回 "invalid json" 错误

**错误信息**：
```
An error occurred in the bowenliang123/download/download, 
error type: ValueError, error details: invalid json
```

**输入显示**：`1 null`（说明 `document.upload_file_id` 是 null）

**问题原因**（按优先级排序）：

**原因1：文件未上传到 Dify（最常见）** ⚠️
- `upload_file_id` 为 `null`，说明文件上传到 Dify 失败
- 或者后端代码没有正确调用 `uploadFileToDify()` 方法
- 导致 URL 变成：`https://api.dify.ai/v1/files/null/download`
- 返回错误页面（可能是 HTML），无法解析为 JSON

**原因2：工作流输入参数名错误** ⚠️
- 后端代码使用了 `inputs.put("url", fileInput)` 而不是 `inputs.put("document", fileInput)`
- 工作流期望的参数名是 `document`，但实际传入的是 `url`
- 导致 `{{document.upload_file_id}}` 无法获取到值，返回 `null`

**原因3：响应格式设置错误**
- HTTP 请求节点返回的是文件内容（文本格式），不是 JSON
- 但 Dify 可能尝试将响应解析为 JSON，导致失败
- 或者 URL 配置错误，返回了错误页面

**解决方案**：

**方法0：检查后端代码参数名（最重要！）** ⚠️⚠️⚠️

**问题**：后端代码可能使用了错误的参数名

**检查代码**：
在 `ReportAiScoreService.java` 中，查找以下代码：
```java
inputs.put("url", fileInput);  // ❌ 错误！
```

**应该改为**：
```java
inputs.put("document", fileInput);  // ✅ 正确！
```

**原因**：
- 工作流期望的参数名是 `document`
- 如果使用 `url`，工作流无法识别，`{{document.upload_file_id}}` 会返回 `null`
- 导致 URL 变成 `https://api.dify.ai/v1/files/null/download`，返回错误

**修复步骤**：
1. 打开 `ReportAiScoreService.java`
2. 找到所有 `inputs.put("url", fileInput)` 的地方
3. 改为 `inputs.put("document", fileInput)`
4. 重新编译运行

**方法1：检查文件上传是否成功** ✅

**检查步骤**：
1. **查看后端日志**：
   - 查找 `[uploadFileToDify]` 开头的日志
   - 确认文件是否成功上传
   - 确认返回的 `upload_file_id` 不是 `null`

2. **检查文件路径**：
   - 确认文件确实存在于服务器
   - 检查文件路径是否正确

3. **检查 Dify API 响应**：
   - 查看 `uploadFileToDify()` 方法的返回值
   - 如果返回 `null`，说明上传失败

4. **验证文件类型**：
   - 确认文件类型是否支持（PDF、Word、TXT等）
   - 某些文件类型可能不支持

**常见上传失败原因**：
- 文件不存在或路径错误
- Dify API Key 不正确
- 网络连接问题
- 文件大小超限

**方法2：检查响应格式设置**
1. 在 HTTP 请求节点的设置中，找到"响应格式"或"Response Format"选项
2. 如果设置为"JSON"，改为"Text"或"Raw"
3. 因为文件下载返回的是文件内容（文本），不是 JSON

**方法3：添加响应处理代码节点（如果方法1和2不行）**
在节点2之后添加一个代码执行节点来处理响应：

1. **添加新节点**（在节点2和节点3之间）：
   - 节点名称：`响应处理`
   - 节点类型：代码执行

2. **输入变量**：
   - `http_response`: {{文件加载.响应}} 或 {{文件加载.output}}

3. **代码内容**：
   ```python
   def process_http_response(http_response):
       try:
           # 如果响应是字符串，直接返回
           if isinstance(http_response, str):
               return {"file_content": http_response}
           
           # 如果响应是字典，尝试提取文本内容
           if isinstance(http_response, dict):
               # 尝试不同的可能字段
               if 'text' in http_response:
                   return {"file_content": http_response['text']}
               elif 'content' in http_response:
                   return {"file_content": http_response['content']}
               elif 'body' in http_response:
                   return {"file_content": http_response['body']}
               else:
                   # 如果找不到，返回整个响应的字符串表示
                   import json
                   return {"file_content": json.dumps(http_response, ensure_ascii=False)}
           
           # 其他情况，转换为字符串
           return {"file_content": str(http_response)}
       except Exception as e:
           return {
               "file_content": "",
               "error": f"响应处理失败: {str(e)}"
           }
   ```

4. **输出变量**：
   - `file_content`: String

5. **更新节点3的输入**：
   - 将 `{{文件加载.file_content}}` 改为 `{{响应处理.file_content}}`

**方法4：使用 Dify 内置的文件加载节点（推荐）** ✅
如果 Dify 有内置的文件加载节点，使用它会更简单：
- 不需要配置 HTTP 请求
- 自动处理文件下载和格式转换
- 直接输出文件内容

**快速检查清单**（按优先级排序）：
- [ ] **后端代码参数名是否正确**：`inputs.put("document", fileInput)` 而不是 `inputs.put("url", fileInput)` ⚠️⚠️⚠️ **最重要！**
- [ ] **文件是否成功上传到 Dify**：查看后端日志，确认 `upload_file_id` 不是 `null` ⚠️⚠️
- [ ] **工作流输入参数配置**：确认工作流输入变量中有 `document` 参数 ⚠️
- [ ] URL 是否正确（包含 `{{document.upload_file_id}}`）
- [ ] HTTP 请求方法是否为 GET
- [ ] 响应格式是否设置为 Text 或 Raw（不是 JSON）
- [ ] `upload_file_id` 是否有值

**如何查看 HTTP 请求节点的实际响应**：
1. 在 Dify 工作流编辑器中，找到节点2（文件加载节点）
2. 点击"上次运行"标签页
3. 查看实际的响应内容
4. 如果响应是 JSON 格式的错误信息，说明 URL 或认证有问题
5. 如果响应是文件内容（文本），说明正常，问题在于后续节点期望 JSON

**常见错误响应示例**：
```json
{
  "code": "file_not_found",
  "message": "文件不存在"
}
```
如果看到这样的响应，说明文件ID不正确或文件未上传。

**正确的响应应该是**：
- 文件内容的纯文本（如果是文本文件）
- 或者二进制数据的文本表示（如果是PDF等）

### 问题4：输出格式不匹配

**解决方案**：
- 使用输出格式化节点确保格式一致
- 检查代码中期望的输出结构
- 添加格式验证逻辑

### 问题5：找不到输出变量或引用错误

**常见错误**：
- 提示"找不到变量 xxx"
- 提示"节点名称不存在"
- 输出变量为 null 或 undefined

**解决方案**：
1. **检查节点名称是否一致**：
   - 如果节点2的名称是"文件加载"，节点3必须用 `{{文件加载.file_content}}`
   - 如果节点2的名称是"批量下载为文本"，节点3必须用 `{{批量下载为文本.file_content}}`
   - **建议**：统一使用"文件加载"作为节点2的名称

2. **检查输出变量名是否正确**：
   - 查看每个节点的"输出变量说明"部分
   - 确保引用的变量名和节点实际输出的变量名一致
   - 代码执行节点返回的字典键名就是输出变量名

3. **检查节点是否已执行**：
   - 如果前面的节点执行失败，后面的节点可能找不到输出变量
   - 检查每个节点的执行状态

4. **检查迭代节点的输出收集**：
   - 确保迭代节点启用了"收集输出"选项
   - 迭代节点的输出变量名可能是 `所有输出`、`output` 或自定义名称
   - 查看迭代节点的设置，确认实际的输出变量名

5. **使用输出变量总览表**：
   - 参考文档中的"📋 所有节点输出变量总览表"
   - 那里列出了所有节点的输出变量和引用方法

6. **检查输出变量类型是否正确**：
   - 确保每个输出变量的类型都正确配置
   - 参考总览表中的数据类型列
   - 如果类型不匹配，可能导致后续节点无法正确读取数据

### 问题6：变量只能识别到对象，无法访问属性（如只能选到 `item`，不能选到 `item.questionId`）

**问题描述**：
- 在提示词中输入 `{{item.questionId}}` 时，系统只能识别到 `item`
- 无法进一步细化到 `item.questionId`、`item.studentAnswer` 等属性
- 担心系统无法正确解析这些属性

**解决方案**：

**方法1：直接手动输入完整路径（最简单，推荐）** ✅
1. **不要依赖自动补全**：
   - 当您点击变量插入按钮时，系统可能只显示 `item`
   - 这是正常的，因为变量插入功能只识别对象本身

2. **手动输入完整路径**：
   - 在提示词文本框中，直接**手动输入**完整的变量路径
   - 例如：`{{item.questionId}}`、`{{item.studentAnswer}}`、`{{item.maxScore}}`
   - 系统虽然只显示识别到 `item`，但**实际运行时能正确解析**这些属性

3. **验证方法**：
   - 保存配置后，运行一次测试
   - 检查LLM的输出，看是否正确使用了题目信息
   - 如果输出中包含正确的题目ID、学生答案等，说明解析成功

**方法2：使用代码执行节点预处理（如果方法1不行）**
如果方法1不行，可以在迭代节点内部，在LLM节点之前添加一个代码执行节点：

1. **添加代码执行节点**（在迭代内部，LLM节点之前）：
   - 节点名称：`题目信息提取`
   - 输入变量：`item`: {{迭代.item}}
   - 代码内容：
   ```python
   def extract_question_info(item):
       return {
           "question_id": item.get('questionId'),
           "question_number": item.get('questionNumber'),
           "question_text": item.get('questionText'),
           "student_answer": item.get('studentAnswer'),
           "standard_answer": item.get('standardAnswer'),
           "max_score": item.get('maxScore'),
           "question_type": item.get('questionType'),
           "scoring_points": item.get('scoringPoints', [])
       }
   ```
   - 输出变量：`question_info`（类型：Object）

2. **在LLM节点中使用提取的变量**：
   - 在提示词中使用：`{{题目信息提取.question_info.question_id}}`
   - 这样就能直接访问属性了

**方法3：在提示词中说明对象结构（不推荐，但可用）**
如果以上方法都不行，可以在提示词中使用整个对象，然后说明结构：
```
题目信息对象：
{{item}}

请从上述对象中提取以下信息：
- questionId: 题目ID
- questionNumber: 题号
- questionText: 题干
- studentAnswer: 学生答案
- standardAnswer: 标准答案
- maxScore: 满分
- questionType: 题目类型
- scoringPoints: 评分维度数组
```

**推荐使用方法1**，因为：
- ✅ 最简单，不需要添加额外节点
- ✅ Dify的模板引擎支持 `{{item.xxx}}` 这种语法
- ✅ 虽然编辑器只显示识别到 `item`，但运行时能正确解析
- ✅ 这是Dify的标准用法

### 问题7：LLM节点的上下文只能选择一个变量

**问题描述**：
- 在LLM节点的"上下文"配置中，只能选择一个变量
- 但是需要同时使用多个变量（如迭代的 `item` 和 `scoring_points`）

**解决方案**：
1. **"上下文"配置是可选的**：
   - 不需要在"上下文"中配置所有变量
   - "上下文"功能是用于特殊的上下文传递，不是必需的

2. **直接在提示词中使用变量**：
   - 在SYSTEM提示词中，直接使用 `{{变量名}}` 引用变量
   - 可以同时使用多个变量，例如：
     ```
     {{item.questionId}}
     {{item.studentAnswer}}
     {{输入解析.scoring_points}}
     ```

3. **迭代节点的变量**：
   - 如果迭代变量名是 `item`，使用 `{{item.xxx}}`
   - 如果迭代变量名是 `current_question`，使用 `{{current_question.xxx}}`
   - 查看左侧变量列表，确认实际的变量名

4. **配置步骤**：
   - 在"上下文"中可以选择迭代的 `item`（可选）
   - 在SYSTEM提示词中，使用 `{{item.xxx}}` 引用迭代变量的所有属性
   - 如果需要其他节点的变量，直接在提示词中使用 `{{节点名.变量名}}`

**示例**：
```
题目信息：
- 题目ID：{{item.questionId}}
- 学生答案：{{item.studentAnswer}}
- 标准答案：{{item.standardAnswer}}
- 评分维度：{{item.scoringPoints}}
```

### 问题8：输出变量类型配置错误

**常见错误**：
- 提示"类型不匹配"
- 后续节点无法读取数据
- 数据为 null 或 undefined

**解决方案**：
1. **检查数据类型是否正确**：
   - 字符串类型的数据选择 `String`
   - 数字类型的数据选择 `Number`
   - 对象/字典类型的数据选择 `Object`
   - 数组类型的数据选择 `Array[Object]`、`Array[String]` 等

2. **参考代码返回的数据结构**：
   - 查看每个节点的代码，看return返回的是什么类型
   - 如果返回的是字典，选择 `Object`
   - 如果返回的是列表，选择 `Array[Object]` 或对应的数组类型

3. **使用输出变量总览表**：
   - 文档中的总览表列出了每个输出变量的正确类型
   - 按照表格中的类型配置即可

4. **LLM节点的输出**：
   - LLM节点通常返回 `String` 类型（文本）
   - 即使内容是JSON格式，也是字符串类型
   - 需要在后续代码节点中解析JSON

5. **LLM节点的上下文配置**：
   - "上下文"配置是可选的，不是必需的
   - 即使不选择上下文，也可以在提示词中使用变量引用
   - 在提示词中直接使用 `{{变量名}}` 可以同时使用多个变量
   - 如果"上下文"只能选择一个，不用担心，直接在提示词中引用所有需要的变量即可

---

## 📚 相关代码位置

- **服务类**：`com.example.smartlearn.service.ai.DocBasedAiGradingService`
- **工作流调用**：`callDocQuestionWorkflow` 方法
- **输出解析**：`parseWorkflowResponse` 方法

---

## ✅ 检查清单

在配置完工作流后，请确认：

### 基本配置检查
- [ ] 移除了HTTP请求节点（节点1）
- [ ] 使用开始节点接收 `inputs` 参数
- [ ] 文件通过 `upload_file_id` 传递
- [ ] 迭代节点正确配置了数据源
- [ ] 输出格式包含 `data.outputs.structured_output`
- [ ] 所有代码节点都有错误处理

### 输出变量检查（重要！）
- [ ] **节点1（学生作业加载）**的输出变量名设置为 `student_file_content`（推荐）或 `file_content`，类型为 `String`
- [ ] **节点2（标准答案处理）**的所有输出变量都已配置，类型正确：
  - `processing_result`: `Object`
  - `standard_answers_map`: `Object`
  - `questions_info`: `Array[Object]`
  - `total_questions`: `Number`
- [ ] 节点3的所有输出变量都已配置，类型正确：
  - `parsing_result`: `Object`
  - `student_content`: `String`
  - `questions_info`: `Array[Object]`
  - `scoring_points`: `Array[Object]`
  - `default_max_score`: `Number`
- [ ] 节点3的输入变量正确引用了节点1和节点2的输出：
  - `file_content`: `{{节点1.student_file_content}}`
  - `questions_info`: `{{节点2.questions_info}}`
  - `standard_answers_map`: `{{节点2.standard_answers_map}}`（可选）
- [ ] 节点4的所有输出变量都已配置，类型正确：
  - `processing_result`: `Object`
  - `student_data`: `Object`
  - `standard_answers_map`: `Object`
- [ ] 节点4的输入变量正确引用了节点3的输出：`{{输入解析.student_content}}` 等
- [ ] 节点5的所有输出变量都已配置，类型正确：
  - `matching_prompt`: `String`
  - `prompt_preparation_status`: `Object`
- [ ] 节点5的输入变量正确引用了节点4的输出：`{{文档处理.student_data}}` 等
- [ ] 节点6的输出变量 `matching_result` 类型为 `String`
- [ ] 节点6的输入变量正确引用了节点5的输出：`{{题目匹配提示词准备.matching_prompt}}`
- [ ] 节点7的所有输出变量都已配置，类型正确：
  - `preparation_result`: `Object`
  - `grading_data`: `Object`
  - `gradable_questions`: `Array[Object]`
- [ ] 节点7的输入变量正确引用了节点6的输出：`{{题目匹配与解析.matching_result}}`
- [ ] 节点8（迭代节点）的迭代数据源正确：`{{批改准备.gradable_questions}}`
- [ ] 节点8（迭代节点）启用了"收集输出"选项，输出变量类型为 `Array[Object]`
- [ ] 节点9（LLM节点）的配置正确：
  - 确认迭代变量名（查看左侧变量列表中的"当前迭代"）
  - 在SYSTEM提示词中手动输入完整的变量路径（如 `{{item.questionId}}`）
  - 即使系统只显示识别到 `item`，也要输入完整的 `{{item.xxx}}` 路径
  - "上下文"配置可选，可以不选择或选择迭代的 `item`
  - 输出变量 `graded_question` 类型为 `String`
  - 测试运行一次，确认能正确解析题目信息
- [ ] 节点10的所有输出变量都已配置，类型正确：
  - `aggregation_result`: `Object`
  - `structured_output`: `Object`
- [ ] 节点10的输入变量正确引用了节点8的输出：`{{迭代.graded_questions_list}}` 或 `{{迭代.所有输出}}`
- [ ] 节点11的输出变量 `formatted_output` 类型为 `Object`
- [ ] 节点11的输入变量正确引用了节点10的输出：`{{结果汇总.structured_output}}`

### 功能测试检查
- [ ] 测试了完整的批改流程
- [ ] 验证了输出格式与代码期望一致
- [ ] 检查了每个节点的输出变量是否正确传递到下一个节点

---

## ☁️ Dify 云端部署注意事项

### 📋 云端 vs 本地部署的主要区别

| 配置项 | 本地部署 | 云端部署 |
|--------|---------|---------|
| **Base URL** | `http://localhost/v1` | `https://api.dify.ai/v1` |
| **文件上传 API** | `http://localhost/v1/files/upload` | `https://api.dify.ai/v1/files/upload` |
| **工作流运行 API** | `http://localhost/v1/workflows/run` | `https://api.dify.ai/v1/workflows/run` |
| **文件下载 URL** | `http://localhost/v1/files/{id}/download` | `https://api.dify.ai/v1/files/{id}/download` |
| **API Key 格式** | 本地生成的 Key | 云端应用生成的 Key（`app-xxxxx`） |

---

### ✅ 后端配置检查清单

#### 1. `application.properties` 配置

**必须配置项**：
```properties
# ✅ 云端 Dify 基础地址（必须）
dify.base-url=https://api.dify.ai/v1

# ✅ 智能批改工作流的 API Key（必须）
dify.grading.api-key=app-Xf6MBAxfTCSASxkX16sDLOV6

# ✅ 行为分析工作流的 API Key（如果使用）
dify.behavior.api-key=app-h6hs2b1lJkxBkFCk9dMvUT1R
```

**检查步骤**：
- [ ] 确认 `dify.base-url` 是 `https://api.dify.ai/v1`（不是 `http://localhost/v1`）
- [ ] 确认 `dify.grading.api-key` 是云端应用的 API Key（格式：`app-xxxxx`）
- [ ] 确认 API Key 有**文件上传**和**工作流运行**权限

---

#### 2. 代码中的 API 调用

**文件上传方法**（`ReportAiScoreService.uploadFileToDify`）：
```java
// ✅ 正确：使用 baseUrl（会自动使用云端地址）
String uploadUrl = baseUrl + "/files/upload";  // 结果：https://api.dify.ai/v1/files/upload
```

**工作流调用方法**（`ReportAiScoreService.callDocQuestionWorkflow`）：
```java
// ✅ 正确：使用 baseUrl（会自动使用云端地址）
String url = baseUrl + "/workflows/run";  // 结果：https://api.dify.ai/v1/workflows/run
```

**检查步骤**：
- [ ] 确认代码中使用的是 `baseUrl` 变量，而不是硬编码的本地地址
- [ ] 确认所有 API 调用都使用 `https://` 协议（云端必须使用 HTTPS）

---

### ✅ 工作流配置检查清单

#### 1. 节点2（文件加载节点）的 URL 配置

**云端配置**（必须）：
```
https://api.dify.ai/v1/files/{{document.upload_file_id}}/download
```

**检查步骤**：
- [ ] 确认 URL 使用的是 `https://api.dify.ai/v1`（不是 `http://localhost/v1`）
- [ ] 确认 URL 中包含 `{{document.upload_file_id}}`（不是硬编码的文件ID）
- [ ] 确认 HTTP 请求方法为 **GET**
- [ ] 确认响应格式设置为 **Text** 或 **Raw**（不是 JSON）

---

#### 2. HTTP 请求头的配置

**云端配置**（必须）：
```json
{
  "Authorization": "Bearer app-Xf6MBAxfTCSASxkX16sDLOV6"
}
```

**重要说明**：
- ⚠️ **API Key 必须与工作流所属的应用一致**
- ⚠️ **不能使用其他应用的 API Key**，否则会返回 403 错误
- ⚠️ **API Key 必须有文件访问权限**

**检查步骤**：
- [ ] 确认 HTTP 请求头中包含 `Authorization` 字段
- [ ] 确认 `Bearer` 后面跟的是**当前工作流应用的 API Key**
- [ ] 确认 API Key 格式正确（`app-xxxxx`）

---

#### 3. SSL 证书验证

**云端配置**（建议）：
- **是否启用SSL证书验证**：**是**（推荐）

**说明**：
- 云端 Dify 使用 HTTPS，建议启用 SSL 证书验证
- 如果启用后出现证书错误，可以临时改为"否"进行测试
- 生产环境建议启用 SSL 验证，确保安全性

---

### ⚠️ 云端部署常见问题

#### 问题1：文件上传失败（401/403 错误）

**错误信息**：
```
401 Unauthorized
或
403 Forbidden
```

**可能原因**：
1. **API Key 不正确**：
   - 检查 `application.properties` 中的 `dify.grading.api-key` 是否正确
   - 确认 API Key 是云端应用的 Key，不是本地生成的

2. **API Key 权限不足**：
   - 确认 API Key 有**文件上传**权限
   - 在 Dify 控制台检查 API Key 的权限设置

3. **API Key 与工作流不匹配**：
   - 确认使用的 API Key 是**工作流所属应用的 Key**
   - 不同应用的 API Key 不能混用

**解决方案**：
1. 登录 Dify 云端控制台
2. 进入工作流应用 → 访问 API → API 密钥
3. 复制正确的 API Key
4. 更新 `application.properties` 中的 `dify.grading.api-key`
5. 重启后端服务

---

#### 问题2：文件下载失败（404 错误）

**错误信息**：
```
404 Not Found
或
文件不存在
```

**可能原因**：
1. **文件未成功上传到云端**：
   - 检查 `uploadFileToDify()` 方法的返回值
   - 确认返回的 `upload_file_id` 不是 `null`

2. **文件ID不正确**：
   - 确认工作流中使用的 `{{document.upload_file_id}}` 有值
   - 检查后端日志，确认上传返回的文件ID

3. **文件下载 URL 配置错误**：
   - 确认节点2的 URL 使用 `https://api.dify.ai/v1/files/{{document.upload_file_id}}/download`
   - 不是 `http://localhost/v1/files/...`

**解决方案**：
1. 检查后端日志中的 `[uploadFileToDify]` 日志
2. 确认文件上传成功，获取到 `upload_file_id`
3. 检查工作流节点2的 URL 配置
4. 确认使用云端地址（`https://api.dify.ai/v1`）

---

#### 问题3：工作流运行失败（网络超时）

**错误信息**：
```
Connection timeout
或
Read timeout
```

**可能原因**：
1. **网络连接问题**：
   - 服务器无法访问 `https://api.dify.ai`
   - 防火墙或代理设置阻止了连接

2. **请求超时时间太短**：
   - 文件较大，上传或下载需要较长时间
   - 工作流执行时间较长

**解决方案**：
1. **检查网络连接**：
   ```bash
   # 测试是否能访问 Dify 云端
   curl -I https://api.dify.ai/v1
   ```

2. **增加超时时间**：
   - 在 `RestTemplate` 配置中增加超时时间
   - 在节点2的 HTTP 请求中设置超时时间为 60 秒或更长

3. **检查代理设置**：
   - 如果服务器需要代理才能访问外网，配置代理设置

---

#### 问题4：API Key 权限问题

**错误信息**：
```
403 Forbidden
或
权限不足
```

**可能原因**：
- API Key 没有文件上传权限
- API Key 没有工作流运行权限
- API Key 属于其他应用

**解决方案**：
1. 登录 Dify 云端控制台
2. 进入应用设置 → API 密钥
3. 确认 API Key 的权限包括：
   - ✅ **文件上传**
   - ✅ **工作流运行**
   - ✅ **文件访问**
4. 如果权限不足，创建新的 API Key 或联系管理员

---

### 📝 云端部署完整检查清单

#### 后端配置
- [ ] `application.properties` 中 `dify.base-url=https://api.dify.ai/v1`
- [ ] `application.properties` 中 `dify.grading.api-key` 是云端应用的 API Key
- [ ] API Key 格式正确（`app-xxxxx`）
- [ ] API Key 有文件上传和工作流运行权限
- [ ] 代码中使用 `baseUrl` 变量，不是硬编码地址

#### 工作流配置
- [ ] 节点2的 URL 使用 `https://api.dify.ai/v1/files/{{document.upload_file_id}}/download`
- [ ] 节点2的 HTTP 请求头包含正确的 `Authorization`（使用工作流应用的 API Key）
- [ ] 节点2的响应格式设置为 **Text** 或 **Raw**
- [ ] 节点2的 SSL 证书验证设置为 **是**（推荐）
- [ ] 工作流输入参数名使用 `document`（不是 `url`）

#### 网络和权限
- [ ] 服务器能访问 `https://api.dify.ai`
- [ ] 防火墙允许 HTTPS 连接
- [ ] API Key 权限配置正确
- [ ] 文件上传测试成功

---

### 🔍 测试云端部署

#### 步骤1：测试文件上传

```bash
# 使用 curl 测试文件上传
curl -X POST "https://api.dify.ai/v1/files/upload" \
  -H "Authorization: Bearer app-Xf6MBAxfTCSASxkX16sDLOV6" \
  -F "file=@test.pdf" \
  -F "user=test-user"
```

**预期结果**：
```json
{
  "id": "file-xxxxx",
  "name": "test.pdf",
  "size": 12345,
  ...
}
```

#### 步骤2：测试工作流运行

```bash
# 使用 curl 测试工作流
curl -X POST "https://api.dify.ai/v1/workflows/run" \
  -H "Authorization: Bearer app-Xf6MBAxfTCSASxkX16sDLOV6" \
  -H "Content-Type: application/json" \
  -d '{
    "inputs": {
      "document": {
        "upload_file_id": "file-xxxxx",
        "transfer_method": "local_file",
        "type": "document"
      }
    },
    "response_mode": "blocking",
    "user": "test-user"
  }'
```

**预期结果**：
```json
{
  "data": {
    "outputs": {
      "structured_output": {
        ...
      }
    }
  }
}
```

---

### 💡 云端部署最佳实践

1. **使用环境变量管理 API Key**：
   - 不要将 API Key 硬编码在代码中
   - 使用环境变量或配置文件管理

2. **监控 API 调用**：
   - 在 Dify 控制台查看 API 调用日志
   - 监控文件上传和工作流运行的错误率

3. **设置合理的超时时间**：
   - 文件上传：30-60 秒
   - 工作流运行：60-120 秒（根据工作流复杂度）
   - ⚠️ **重要**：代码中需要配置 `RestTemplate` 的超时时间，否则可能因为默认超时时间太短导致失败

4. **错误处理和重试**：
   - 实现网络错误的重试机制
   - 记录详细的错误日志，便于排查问题

5. **API Key 安全**：
   - 定期轮换 API Key
   - 不要将 API Key 提交到代码仓库
   - 使用不同环境（开发/生产）的 API Key

---

### ⚙️ 后端代码优化建议（可选但推荐）

#### 建议1：配置 RestTemplate 超时时间

**当前问题**：
代码中直接创建 `RestTemplate` 实例，没有配置超时时间，可能导致云端调用时超时。

**解决方案**：创建 `RestTemplate` 配置类

**创建配置类**（`DifyRestTemplateConfig.java`）：
```java
package com.example.smartlearn.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class DifyRestTemplateConfig {
    
    @Bean(name = "difyRestTemplate")
    public RestTemplate difyRestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setRequestFactory(clientHttpRequestFactory());
        return restTemplate;
    }
    
    private ClientHttpRequestFactory clientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 连接超时时间（毫秒）
        factory.setConnectTimeout(10000); // 10秒
        // 读取超时时间（毫秒）- 文件上传和工作流运行可能需要较长时间
        factory.setReadTimeout(120000); // 120秒
        return factory;
    }
}
```

**修改 `ReportAiScoreService.java`**：
```java
@Autowired
@Qualifier("difyRestTemplate")
private RestTemplate difyRestTemplate; // 注入配置好的 RestTemplate

// 在 uploadFileToDify 方法中，替换：
// RestTemplate restTemplate = new RestTemplate();
// 为：
// 直接使用 this.difyRestTemplate
```

**或者，如果不想创建配置类，可以在每个方法中配置**：
```java
RestTemplate restTemplate = new RestTemplate();
SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
factory.setConnectTimeout(10000); // 10秒
factory.setReadTimeout(120000); // 120秒
restTemplate.setRequestFactory(factory);
```

**推荐**：使用配置类方式，统一管理所有 Dify API 调用的超时设置。

---

## 🎯 总结

修正后的工作流：
1. ✅ 正确接收 `inputs` 参数
2. ✅ 通过文件ID加载文件内容（使用HTTP请求节点或内置文件加载节点）
3. ✅ 使用迭代节点逐题批改
4. ✅ 输出格式符合代码期望
5. ✅ 包含完整的错误处理

### 📌 关于节点2的重要说明

**如果节点2使用HTTP请求节点**：
- ✅ **其他节点不需要修改**（节点3的代码已兼容字符串格式）
- ✅ 只需要确保节点2的输出变量名为 `file_content`
- ✅ 建议节点2的名称设置为"文件加载"，方便后续节点引用
- ✅ 节点3的输入变量引用：`{{文件加载.file_content}}`

**如果节点2使用内置文件加载节点**：
- ✅ 更简单，直接配置即可
- ✅ 输出变量名同样设置为 `file_content`
- ✅ 其他节点引用方式不变

按照此配置重新创建工作流，即可与后端代码完美对接。

