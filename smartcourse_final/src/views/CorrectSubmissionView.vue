<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Download, View, MagicStick } from '@element-plus/icons-vue'
import { aiGradingService } from '@/services/aiGrading.service'
import type { 
  SubjectiveGradeRequest, 
  SubmissionGradeResult,
  FeedbackRequest 
} from '@/types/aiGrading'

const route = useRoute()
const router = useRouter()
const submissionId = Number(route.params.submissionId)

interface SubmissionDetail {
  id: number
  studentName: string
  submittedAt: string
  content?: string
  filePath?: string
  grade?: number
  feedback?: string
  taskType?: string
  taskId?: number
  answers?: Answer[]
  description?: string
}

interface SubmissionFile {
  index: number
  originalName: string
  savedPath: string
}

interface ScoringPoint {
  point: string // 得分点描述
  score: number // 该得分点的分值
}

interface Answer {
  id: number
  questionBody: string
  answerContent: string
  correctAnswer?: string
  type: string
  score: number
  maxScore: number
  isCorrect?: boolean
  scoringPoints?: ScoringPoint[] // 主观题的细化得分点
}

interface ShortAnswer {
  submissionId: number
  questionId: number
  questionContent: string
  studentAnswer: string
  maxScore: number
}

const detail = ref<SubmissionDetail | null>(null)
const grade = ref(0)
const feedback = ref('')
const downloading = ref(false)
const previewing = ref(false)
const previewVisible = ref(false)
const previewUrl = ref('')
const previewFileName = ref('')
const textContent = ref('')
const answers = ref<Answer[]>([])

// AI批改相关
const aiGrading = ref(false)
const aiGradeResult = ref<SubmissionGradeResult | null>(null)
const showAiPanel = ref(false)
const generatingFeedback = ref(false)

// 文件相关
const submissionFiles = ref<SubmissionFile[]>([])
const filesLoading = ref(false)

// 简答题批改相关
const ungradedShortAnswers = ref<ShortAnswer[]>([])
const shortAnswerLoading = ref(false)
const gradeDialogVisible = ref(false)
const currentShortAnswer = ref<ShortAnswer | null>(null)
const gradeScore = ref(0)
const gradeFeedback = ref('')
const gradeLoading = ref(false)

// 计算属性：判断是否为测验
const isQuiz = computed(() => {
  return (
    detail.value?.taskType === 'QUIZ' || (detail.value?.answers && detail.value.answers.length > 0)
  )
})

// 计算属性：自动计算总分
const calculatedTotalScore = computed(() => {
  if (!answers.value || answers.value.length === 0) return 0
  return answers.value.reduce((total, answer) => total + (answer.score || 0), 0)
})

// 计算属性：计算满分
const calculatedMaxScore = computed(() => {
  if (!answers.value || answers.value.length === 0) return 0
  return answers.value.reduce((total, answer) => total + (answer.maxScore || 10), 0)
})

// 计算属性：判断是否有主观题
const hasSubjectiveQuestions = computed(() => {
  return answers.value.some(ans => 
    ans.type === 'SHORT_ANSWER' || ans.type === 'FILL_IN_BLANK'
  )
})

// 计算属性：判断是否可以使用AI批改
const canUseAiGrading = computed(() => {
  // 有主观题或者有文件提交的作业可以使用AI批改
  return hasSubjectiveQuestions.value || (!isQuiz.value && submissionFiles.value.length > 0)
})

function formatDateTime(dateStr: string) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  const h = String(date.getHours()).padStart(2, '0')
  const min = String(date.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${h}:${min}`
}

// ==================== AI批改相关函数 ====================

/**
 * 触发AI辅助批改
 */
async function triggerAiGrading() {
  try {
    await ElMessageBox.confirm(
      '是否使用AI对该提交进行智能批改？AI将分析学生的答案并给出评分建议。',
      'AI智能批改',
      {
        confirmButtonText: '开始批改',
        cancelButtonText: '取消',
        type: 'info',
      }
    )

    aiGrading.value = true

    // 构建批改请求参数
    const gradeRequest: SubjectiveGradeRequest = {
      criteria: {
        logic: 0.3,      // 逻辑性 30%
        expression: 0.2,  // 表达 20%
        content: 0.5,     // 内容 50%
      },
      requireReview: true, // 标记需要教师复核
    }

    // 调用AI批改接口
    const result = await aiGradingService.gradeSubjective(submissionId, gradeRequest)

    ElMessage.success('AI批改完成！')
    
    // 获取详细的AI评分结果
    aiGradeResult.value = await aiGradingService.getSubmissionGrade(
      submissionId,
      false, // 不需要复核记录
      false  // 不需要原始JSON
    )

    // 应用AI评分建议
    applyAiGradingSuggestions(result)
    
    // 显示AI批改面板
    showAiPanel.value = true

  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('AI批改失败:', error)
      ElMessage.error(error.response?.data?.message || 'AI批改失败')
    }
  } finally {
    aiGrading.value = false
  }
}

/**
 * 应用AI批改建议
 */
function applyAiGradingSuggestions(result: any) {
  // 应用主观题得分
  if (result.subjectiveScores) {
    for (const [questionKey, score] of Object.entries(result.subjectiveScores)) {
      // 查找对应的答案并更新分数
      const questionIndex = parseInt(questionKey.replace('Q', '')) - 1
      if (answers.value[questionIndex]) {
        answers.value[questionIndex].score = Number(score)
      }
    }
  }

  // 更新总分和反馈
  if (isQuiz.value) {
    grade.value = calculatedTotalScore.value
  }

  // 如果有AI总结，更新反馈
  if (result.aiSummary) {
    feedback.value = result.aiSummary
  }
}

/**
 * 接受AI评分
 */
function acceptAiGrading() {
  ElMessage.success('已采用AI评分建议')
  showAiPanel.value = false
}

/**
 * 拒绝AI评分并手动调整
 */
function rejectAiGrading() {
  ElMessageBox.confirm(
    '拒绝AI评分后，您需要手动调整分数。是否继续？',
    '提示',
    {
      confirmButtonText: '继续',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    showAiPanel.value = false
    ElMessage.info('请手动调整评分')
  }).catch(() => {
    // 取消操作
  })
}

/**
 * 生成个性化学习反馈
 */
async function generatePersonalizedFeedback() {
  try {
    generatingFeedback.value = true

    const feedbackRequest: FeedbackRequest = {
      tone: 'ENCOURAGING', // 鼓励性语气
      includeResources: true, // 包含资源推荐
      includePlan: true, // 包含学习计划
    }

    const feedbackResult = await aiGradingService.generatePersonalizedFeedback(
      submissionId,
      feedbackRequest
    )

    // 显示反馈内容
    ElMessageBox.alert(
      `
        <div style="text-align: left; line-height: 1.8;">
          <h4 style="color: #409eff;">📝 个性化反馈</h4>
          <p>${feedbackResult.feedbackText}</p>
          
          ${feedbackResult.recommendedResources.length > 0 ? `
            <h4 style="color: #67c23a; margin-top: 16px;">📚 推荐学习资源</h4>
            <ul>
              ${feedbackResult.recommendedResources.map(r => 
                `<li><strong>${r.title}</strong> (${r.type})</li>`
              ).join('')}
            </ul>
          ` : ''}
          
          ${feedbackResult.learningPlan ? `
            <h4 style="color: #e6a23c; margin-top: 16px;">📅 学习计划</h4>
            <p style="white-space: pre-wrap;">${feedbackResult.learningPlan}</p>
          ` : ''}
        </div>
      `,
      '个性化学习反馈',
      {
        dangerouslyUseHTMLString: true,
        confirmButtonText: '添加到评语',
        cancelButtonText: '关闭',
        distinguishCancelAndClose: true,
      }
    ).then(() => {
      // 将反馈添加到评语中
      feedback.value = feedbackResult.feedbackText
      ElMessage.success('已添加到评语')
    }).catch(() => {
      // 用户取消
    })

  } catch (error: any) {
    console.error('生成个性化反馈失败:', error)
    ElMessage.error('生成反馈失败')
  } finally {
    generatingFeedback.value = false
  }
}

// ==================== 文件相关函数 ====================

async function fetchSubmissionFiles() {
  if (!submissionId) return

  filesLoading.value = true
  try {
    const response = await axios.get(`/api/correct/files/${submissionId}`)
    submissionFiles.value = response.data.files || []
  } catch (error) {
    console.error('获取文件列表失败:', error)
    if (detail.value?.filePath) {
      try {
        const filePath = detail.value.filePath
        if (filePath.trim().startsWith('[')) {
          submissionFiles.value = JSON.parse(filePath)
        } else {
          submissionFiles.value = [
            {
              index: 0,
              originalName: getFileName(filePath),
              savedPath: filePath,
            },
          ]
        }
      } catch (e) {
        console.error('解析文件路径失败:', e)
        submissionFiles.value = []
      }
    }
  } finally {
    filesLoading.value = false
  }
}

function getFileName(filePath: string) {
  if (!filePath) return '未知文件'

  if (filePath.trim().startsWith('{')) {
    try {
      const jsonData = JSON.parse(filePath)
      const originalFileName = jsonData.originalName
      if (originalFileName && originalFileName.trim()) {
        return originalFileName
      }

      const savedPath = jsonData.savedPath
      if (savedPath && savedPath.trim()) {
        return extractFileNameFromPath(savedPath)
      }

      return '未知文件'
    } catch (error) {
      console.error('解析JSON格式文件路径失败:', error)
      return '解析失败'
    }
  }

  return extractFileNameFromPath(filePath)
}

function extractFileNameFromPath(filePath: string): string {
  if (!filePath) return '未知文件'

  const parts = filePath.split('/')
  const fileName = parts[parts.length - 1]

  if (fileName.includes('_')) {
    const underscoreIndex = fileName.indexOf('_')
    if (underscoreIndex > 0) {
      return fileName.substring(underscoreIndex + 1)
    }
  }

  return fileName || '未知文件'
}

function getFileType(filePath: string): string {
  if (!filePath) return '未知类型'
  const fileName = getFileName(filePath).toLowerCase()
  const extension = fileName.substring(fileName.lastIndexOf('.') + 1)

  const typeMap: Record<string, string> = {
    pdf: 'PDF文档',
    doc: 'Word文档',
    docx: 'Word文档',
    ppt: 'PowerPoint',
    pptx: 'PowerPoint',
    xls: 'Excel表格',
    xlsx: 'Excel表格',
    txt: '文本文件',
    jpg: '图片文件',
    jpeg: '图片文件',
    png: '图片文件',
    gif: '图片文件',
    mp4: '视频文件',
    avi: '视频文件',
    mov: '视频文件',
    zip: '压缩文件',
    rar: '压缩文件',
  }

  return typeMap[extension] || `${extension.toUpperCase()}文件`
}

function isImageFile(fileName: string): boolean {
  if (!fileName) return false
  const ext = fileName.toLowerCase().substring(fileName.lastIndexOf('.') + 1)
  return ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].includes(ext)
}

function isPdfFile(fileName: string): boolean {
  if (!fileName) return false
  return fileName.toLowerCase().endsWith('.pdf')
}

function isTextFile(fileName: string): boolean {
  if (!fileName) return false
  const ext = fileName.toLowerCase().substring(fileName.lastIndexOf('.') + 1)
  return ['txt', 'md', 'json', 'xml', 'html', 'css', 'js'].includes(ext)
}

function getQuestionTypeName(type: string) {
  const typeMap: Record<string, string> = {
    SINGLE_CHOICE: '单选题',
    MULTI_CHOICE: '多选题',
    FILL_IN_BLANK: '填空题',
    SHORT_ANSWER: '简答题',
  }
  return typeMap[type] || type
}

function getQuestionTypeColor(type: string) {
  const colorMap: Record<string, string> = {
    SINGLE_CHOICE: 'primary',
    MULTI_CHOICE: 'success',
    FILL_IN_BLANK: 'warning',
    SHORT_ANSWER: 'info',
  }
  return colorMap[type] || 'default'
}

async function loadTextContent() {
  if (!isTextFile(previewFileName.value)) return

  try {
    const response = await axios.get(previewUrl.value)
    textContent.value = response.data
  } catch (error) {
    console.error('加载文本内容失败:', error)
    textContent.value = '无法加载文件内容'
  }
}

function handleImageError() {
  ElMessage.error('图片加载失败')
}

async function downloadFile(fileIndex: number) {
  if (submissionFiles.value.length === 0) return

  const file = submissionFiles.value.find((f) => f.index === fileIndex)
  if (!file) {
    ElMessage.error('文件不存在')
    return
  }

  downloading.value = true
  try {
    const BASE_API = 'http://localhost:8081'
    const url = BASE_API + file.savedPath
    const response = await axios.get(url, {
      responseType: 'blob',
      timeout: 30000,
    })

    const blob = new Blob([response.data], {
      type: response.headers['content-type'] || 'application/octet-stream',
    })
    const fileName = file.originalName || getFileName(file.savedPath)

    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.setAttribute('download', fileName)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(link.href)

    ElMessage.success('文件下载成功')
  } catch (error: unknown) {
    console.error('下载失败:', error)
    const err = error as { response?: { status?: number }; code?: string }
    let errorMsg = '文件下载失败'
    if (err.response?.status === 404) {
      errorMsg = '文件不存在'
    } else if (err.code === 'ECONNABORTED') {
      errorMsg = '下载超时，请重试'
    }
    ElMessage.error(errorMsg)
  } finally {
    downloading.value = false
  }
}

async function previewFile(fileIndex: number) {
  if (submissionFiles.value.length === 0) return

  const file = submissionFiles.value.find((f) => f.index === fileIndex)
  if (!file) {
    ElMessage.error('文件不存在')
    return
  }

  const fileName = (file.originalName || getFileName(file.savedPath)).toLowerCase()
  const isImage = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp'].some((ext) => fileName.endsWith(ext))
  const isText = ['txt', 'md', 'json', 'xml', 'html', 'css', 'js'].some((ext) =>
    fileName.endsWith(ext),
  )
  const isPdfOrWord =
    fileName.endsWith('.pdf') || fileName.endsWith('.doc') || fileName.endsWith('.docx')

  if (isImage || isText) {
    try {
      const response = await axios.get(`/api/correct/preview/${submissionId}/file/${fileIndex}`)
      const BASE_API = 'http://localhost:8081'
      previewUrl.value = BASE_API + response.data
      previewFileName.value = file.originalName || getFileName(file.savedPath)
      previewVisible.value = true
      ElMessage.success('文件预览已打开')
    } catch (error: unknown) {
      console.error('预览失败:', error)
      const err = error as { response?: { status?: number } }
      let errorMsg = '文件预览失败'
      if (err.response?.status === 404) {
        errorMsg = '文件不存在'
      } else if (err.response?.status === 400) {
        errorMsg = '该文件类型不支持预览'
      }
      ElMessage.error(errorMsg)
    }
  } else if (isPdfOrWord) {
    ElMessage.info('该文件类型不支持在线预览，请下载后查看')
    downloadFile(fileIndex)
  } else {
    ElMessage.info('该文件类型不支持在线预览，请下载后查看')
    downloadFile(fileIndex)
  }
}

// ==================== 简答题批改相关函数 ====================

async function fetchUngradedShortAnswers() {
  if (!detail.value?.taskId) {
    return
  }

  shortAnswerLoading.value = true
  try {
    const res = await axios.get(`/api/correct/quiz/ungraded-short-answers/${detail.value.taskId}`)
    ungradedShortAnswers.value = res.data || []
  } catch (e) {
    console.error('获取未批改简答题失败:', e)
    ungradedShortAnswers.value = []
  } finally {
    shortAnswerLoading.value = false
  }
}

function openGradeDialog(row: ShortAnswer) {
  currentShortAnswer.value = row
  gradeScore.value = 0
  gradeFeedback.value = ''
  gradeDialogVisible.value = true
}

async function submitShortAnswerGrade() {
  if (!currentShortAnswer.value) return
  gradeLoading.value = true
  try {
    await axios.post('/api/correct/quiz/grade-short-answer', {
      submissionId: currentShortAnswer.value.submissionId,
      questionId: currentShortAnswer.value.questionId,
      score: gradeScore.value,
      feedback: gradeFeedback.value,
    })
    ElMessage.success('批改成功')
    gradeDialogVisible.value = false
    fetchUngradedShortAnswers()
  } catch (e) {
    console.error('提交批改失败:', e)
    ElMessage.error('批改失败')
  } finally {
    gradeLoading.value = false
  }
}

function getStem(questionData: ShortAnswer) {
  try {
    const content = questionData.questionContent
    if (!content) return '题目内容为空'
    
    // 尝试解析JSON格式
    const obj = typeof content === 'string' ? JSON.parse(content) : content
    return obj.stem || content
  } catch {
    // 解析失败，直接返回原内容
    return questionData.questionContent || '题目内容解析失败'
  }
}

function getAnswer(questionData: ShortAnswer) {
  try {
    const content = questionData.questionContent
    if (!content) return ''
    
    const obj = typeof content === 'string' ? JSON.parse(content) : content
    return obj.answer || ''
  } catch {
    return ''
  }
}

function getStudentAnswer(row: ShortAnswer) {
  return row.studentAnswer || '无答案'
}

function getMaxScore(row: ShortAnswer) {
  return row.maxScore || 10
}

// ==================== 得分点管理函数 ====================

/**
 * 判断是否为主观题
 */
function isSubjectiveQuestion(type: string): boolean {
  return type === 'SHORT_ANSWER' || type === 'FILL_IN_BLANK'
}

/**
 * 为主观题添加得分点
 */
function addScoringPoint(answerIndex: number) {
  if (!answers.value[answerIndex].scoringPoints) {
    answers.value[answerIndex].scoringPoints = []
  }
  answers.value[answerIndex].scoringPoints!.push({
    point: '',
    score: 0,
  })
}

/**
 * 删除主观题的得分点
 */
function removeScoringPoint(answerIndex: number, pointIndex: number) {
  answers.value[answerIndex].scoringPoints?.splice(pointIndex, 1)
}

/**
 * 计算得分点的总分
 */
function calculateScoringPointsTotal(scoringPoints: ScoringPoint[] | undefined): number {
  if (!scoringPoints || scoringPoints.length === 0) return 0
  return scoringPoints.reduce((total, point) => total + (point.score || 0), 0)
}

// ==================== 初始化和提交 ====================

onMounted(async () => {
  try {
    const res = await axios.get(`/api/correct/detail/${submissionId}`)
    detail.value = res.data
    grade.value = detail.value.grade || 0
    feedback.value = detail.value.feedback || ''
    answers.value = res.data.answers || []

    if (isQuiz.value) {
      grade.value = calculatedTotalScore.value
    }

    await fetchSubmissionFiles()
    await fetchUngradedShortAnswers()

    // 检查是否已有AI评分
    try {
      aiGradeResult.value = await aiGradingService.getSubmissionGrade(
        submissionId,
        false,
        false
      )
      if (aiGradeResult.value) {
        showAiPanel.value = true
      }
    } catch (error) {
      // 没有AI评分记录，忽略错误
    }

  } catch (error) {
    console.error('加载批改详情失败:', error)
    ElMessage.error('加载批改详情失败')
  }
})

watch(
  () => previewUrl.value,
  (newUrl) => {
    if (newUrl && isTextFile(previewFileName.value)) {
      loadTextContent()
    }
  },
  { immediate: true },
)

watch(
  answers,
  () => {
    if (isQuiz.value) {
      grade.value = calculatedTotalScore.value
    }
  },
  { deep: true },
)

async function submitGrade() {
  try {
    await axios.post(`/api/correct/grade/${submissionId}`, {
      grade: grade.value,
      feedback: feedback.value,
      answers: answers.value.map((ans) => ({
        id: ans.id,
        score: ans.score,
        scoringPoints: isSubjectiveQuestion(ans.type) && ans.scoringPoints 
          ? ans.scoringPoints.map((p) => ({
              point: p.point,
              score: p.score,
            }))
          : undefined,
      })),
    })
    ElMessage.success('批改成功')
    router.back()
  } catch (error) {
    console.error('批改失败:', error)
    ElMessage.error('批改失败')
  }
}
</script>

<template>
  <div class="correct-submission-view">
    <div class="header-bar">
      <div class="page-title">
        <el-icon style="font-size: 28px; margin-right: 8px"><i class="el-icon-edit"></i></el-icon>
        <span>{{ isQuiz ? '批改测验' : '批改作业' }}</span>
      </div>
      
      <!-- AI辅助按钮 -->
      <div class="ai-actions" v-if="canUseAiGrading">
        <el-button 
          type="primary" 
          :loading="aiGrading"
          @click="triggerAiGrading"
          :icon="MagicStick"
        >
          AI智能批改
        </el-button>
        <el-button 
          type="success" 
          :loading="generatingFeedback"
          @click="generatePersonalizedFeedback"
          plain
        >
          生成个性化反馈
        </el-button>
      </div>
    </div>

    <!-- AI批改结果面板 -->
    <el-alert
      v-if="showAiPanel && aiGradeResult"
      type="info"
      :closable="false"
      class="ai-panel"
    >
      <template #title>
        <div class="ai-panel-header">
          <el-icon class="ai-icon"><MagicStick /></el-icon>
          <span>AI批改建议</span>
        </div>
      </template>
      <div class="ai-panel-content">
        <div class="ai-summary">
          <strong>AI评价：</strong>
          <p>{{ aiGradeResult.aiSummary }}</p>
        </div>
        
        <div class="ai-scores" v-if="aiGradeResult.subjectiveScores">
          <strong>主观题得分：</strong>
          <el-tag 
            v-for="(score, key) in aiGradeResult.subjectiveScores" 
            :key="key"
            type="success"
            style="margin: 4px"
          >
            {{ key }}: {{ score }}分
          </el-tag>
        </div>

        <div class="ai-actions-bar">
          <el-button type="success" size="small" @click="acceptAiGrading">
            采用AI评分
          </el-button>
          <el-button type="warning" size="small" @click="rejectAiGrading">
            手动调整
          </el-button>
        </div>
      </div>
    </el-alert>

    <div v-if="detail" class="card">
      <div v-if="detail.description" class="info-row">
        <span class="info-label">任务内容：</span>
        <span class="content-text">{{ detail.description }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">学生：</span>
        <span>{{ detail.studentName }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">提交时间：</span>
        <span>{{ formatDateTime(detail.submittedAt) }}</span>
      </div>

      <div v-if="detail.content && !isQuiz" class="info-row">
        <span class="info-label">作答内容：</span>
        <span class="content-text">{{ detail.content }}</span>
      </div>

      <div class="info-row">
        <span class="info-label">附件：</span>
        <div v-if="submissionFiles.length > 0" class="files-container">
          <div v-for="file in submissionFiles" :key="file.index" class="file-info">
            <el-icon class="file-icon"><Document /></el-icon>
            <div class="file-actions">
              <div class="file-header">
                <span class="file-name">{{
                  file.originalName || getFileName(file.savedPath)
                }}</span>
                <span class="file-type">{{ getFileType(file.savedPath) }}</span>
              </div>
              <div class="file-buttons">
                <el-button
                  type="primary"
                  size="small"
                  @click="downloadFile(file.index)"
                  :loading="downloading"
                >
                  <el-icon><Download /></el-icon>
                  下载
                </el-button>
                <el-button
                  type="success"
                  size="small"
                  @click="previewFile(file.index)"
                  :loading="previewing"
                >
                  <el-icon><View /></el-icon>
                  预览
                </el-button>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="no-file">
          <span class="no-file-text">学生未提交文件</span>
        </div>
      </div>
      
      <el-divider />

      <!-- 测验题目批改部分 -->
      <div v-if="answers.length > 0" class="quiz-answers">
        <h3>测验题目批改</h3>
        <div class="score-summary">
          <span>总分：{{ calculatedTotalScore }} / {{ calculatedMaxScore }}</span>
        </div>
        <div v-for="(ans, idx) in answers" :key="ans.id" class="quiz-answer-card">
          <div class="question-title">
            <b>第{{ idx + 1 }}题：</b> {{ ans.questionBody }}
            <span v-if="ans.maxScore !== undefined" class="score-tag"
              >（满分：{{ ans.maxScore }}分）</span
            >
            <el-tag size="small" :type="getQuestionTypeColor(ans.type)" style="margin-left: 8px">
              {{ getQuestionTypeName(ans.type) }}
            </el-tag>
          </div>
          <div class="answer-content">
            <span class="label">学生答案：</span>
            <span class="student-answer">{{ ans.answerContent || '未作答' }}</span>
          </div>

          <div v-if="ans.correctAnswer" class="correct-answer-row">
            <span class="label">正确答案：</span>
            <span class="correct-answer">{{ ans.correctAnswer }}</span>
          </div>

          <div class="answer-score-row">
            <span class="label">得分：</span>
            <el-input-number
              v-model="ans.score"
              :min="0"
              :max="ans.maxScore"
              :step="1"
              :precision="0"
              size="small"
              style="width: 100px"
            />
            <span v-if="ans.type === 'SINGLE_CHOICE' || ans.type === 'MULTI_CHOICE'">
              <el-tag
                :type="ans.isCorrect ? 'success' : 'danger'"
                size="small"
                style="margin-left: 8px"
              >
                {{ ans.isCorrect ? '正确' : '错误' }}
              </el-tag>
            </span>
          </div>

          <!-- 主观题得分点编辑 -->
          <div v-if="isSubjectiveQuestion(ans.type)" class="scoring-points-section">
            <div class="scoring-points-header">
              <span class="scoring-points-title">细化得分点</span>
              <el-button
                text
                type="primary"
                size="small"
                @click="addScoringPoint(idx)"
              >
                + 添加得分点
              </el-button>
            </div>
            <div
              v-if="ans.scoringPoints && ans.scoringPoints.length > 0"
              class="scoring-points-list"
            >
              <div
                class="scoring-point-item"
                v-for="(point, pIndex) in ans.scoringPoints"
                :key="pIndex"
              >
                <el-input
                  v-model="point.point"
                  placeholder="得分点描述（如：观点明确、逻辑清晰等）"
                  style="flex: 1; margin-right: 12px;"
                  size="small"
                />
                <el-input-number
                  v-model="point.score"
                  :min="0"
                  :max="ans.maxScore"
                  :step="0.5"
                  :precision="1"
                  placeholder="分值"
                  style="width: 120px; margin-right: 12px;"
                  size="small"
                />
                <el-button
                  text
                  type="danger"
                  size="small"
                  @click="removeScoringPoint(idx, pIndex)"
                >
                  删除
                </el-button>
              </div>
              <div class="scoring-points-total">
                <span>得分点小计：{{ calculateScoringPointsTotal(ans.scoringPoints) }} / {{ ans.maxScore }}</span>
              </div>
            </div>
            <div v-else class="scoring-points-empty">
              <el-text type="info" size="small">
                请添加细化得分点，用于更精确的评分参考
              </el-text>
            </div>
          </div>
        </div>
      </div>

      <!-- 非测验才显示总分批改 -->
      <el-form v-if="!isQuiz" label-width="60px" class="grade-form">
        <el-form-item label="得分">
          <el-input-number v-model="grade" :min="0" />
        </el-form-item>
        <el-form-item label="评语">
          <el-input v-model="feedback" type="textarea" :autosize="{ minRows: 3 }" />
        </el-form-item>
      </el-form>

      <!-- 测验显示自动计算的总分和评语 -->
      <div v-if="isQuiz" class="quiz-grade-section">
        <el-form label-width="60px" class="grade-form">
          <el-form-item label="总分">
            <span class="auto-score">{{ calculatedTotalScore }} / {{ calculatedMaxScore }}</span>
            <span class="score-note">（自动计算）</span>
          </el-form-item>
          <el-form-item label="评语">
            <el-input v-model="feedback" type="textarea" :autosize="{ minRows: 3 }" />
          </el-form-item>
        </el-form>
      </div>

      <div class="btn-row">
        <el-button @click="router.back()">返回</el-button>
        <el-button type="primary" @click="submitGrade">保存批改</el-button>
      </div>
    </div>

    <!-- 文件预览对话框 -->
    <el-dialog
      v-model="previewVisible"
      :title="previewFileName"
      width="80%"
      :before-close="() => (previewVisible = false)"
    >
      <div class="preview-content">
        <img
          v-if="isImageFile(previewFileName)"
          :src="previewUrl"
          :alt="previewFileName"
          class="preview-image"
          @error="handleImageError"
        />

        <iframe
          v-else-if="isPdfFile(previewFileName)"
          :src="previewUrl"
          class="preview-pdf"
          frameborder="0"
        ></iframe>

        <div
          v-else-if="isTextFile(previewFileName)"
          class="preview-text"
          v-html="textContent"
        ></div>

        <div v-else class="preview-unsupported">
          <el-icon class="unsupported-icon"><Document /></el-icon>
          <p>该文件类型不支持在线预览</p>
          <el-button type="primary" @click="downloadFile(0)">
            <el-icon><Download /></el-icon>
            下载文件
          </el-button>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewVisible = false">关闭</el-button>
          <el-button type="primary" @click="downloadFile(0)">
            <el-icon><Download /></el-icon>
            下载
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 简答题批改对话框 -->
    <el-dialog v-model="gradeDialogVisible" title="批改简答题" width="500px">
      <div v-if="currentShortAnswer">
        <div style="margin-bottom: 15px"><b>题目：</b>{{ getStem(currentShortAnswer) }}</div>
        <div style="margin-bottom: 15px"><b>标准答案：</b>{{ getAnswer(currentShortAnswer) }}</div>
        <div style="margin-bottom: 15px">
          <b>学生答案：</b>{{ getStudentAnswer(currentShortAnswer) }}
        </div>
        <el-form label-width="60px">
          <el-form-item label="得分">
            <el-input-number v-model="gradeScore" :min="0" :max="getMaxScore(currentShortAnswer)" />
            <span style="margin-left: 8px">/ {{ getMaxScore(currentShortAnswer) }}</span>
          </el-form-item>
          <el-form-item label="评语">
            <el-input v-model="gradeFeedback" type="textarea" :autosize="{ minRows: 2 }" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="gradeDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitShortAnswerGrade" :loading="gradeLoading"
          >提交批改</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.correct-submission-view {
  min-height: 100vh;
  background: #f7f8fa;
  padding: 0;
}

.header-bar {
  padding: 32px 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  margin: -24px -24px 0 -24px;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.15);
}

.page-title {
  display: flex;
  align-items: center;
  font-size: 2rem;
  font-weight: bold;
  color: white;
}

.ai-actions {
  display: flex;
  gap: 12px;
}

.ai-panel {
  margin: 24px 0;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}

.ai-panel-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 1.1rem;
  font-weight: bold;
  color: #409eff;
}

.ai-icon {
  font-size: 1.3rem;
  color: #409eff;
}

.ai-panel-content {
  margin-top: 12px;
}

.ai-summary {
  margin-bottom: 16px;
}

.ai-summary p {
  margin: 8px 0;
  color: #606266;
  line-height: 1.6;
}

.ai-scores {
  margin-bottom: 16px;
}

.ai-actions-bar {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  width: 100vw;
  min-height: calc(100vh - 80px);
  margin: 32px 0 0 0;
  padding: 40px 6vw 32px 6vw;
}

.info-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 16px;
  font-size: 16px;
}

.info-label {
  color: #909399;
  min-width: 80px;
  font-weight: 500;
}

.content-text {
  white-space: pre-wrap;
  word-break: break-all;
  color: #333;
}

.files-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
}

.file-name {
  color: #409eff;
  font-weight: 500;
  margin-right: 8px;
}

.file-info {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex: 1;
  padding: 12px;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  background: #f8f9fa;
  transition: all 0.3s;
}

.file-info:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.file-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}

.file-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.file-type {
  color: #909399;
  font-size: 12px;
  background: #f5f7fa;
  padding: 2px 8px;
  border-radius: 4px;
}

.file-buttons {
  display: flex;
  gap: 8px;
}

.file-icon {
  color: #409eff;
  font-size: 18px;
  margin-top: 2px;
}

.no-file {
  display: flex;
  align-items: center;
}

.no-file-text {
  color: #c0c4cc;
  font-style: italic;
}

.grade-form {
  margin-top: 12px;
}

.btn-row {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  margin-top: 18px;
}

.quiz-answers {
  margin: 20px 0;
}

.quiz-answers h3 {
  color: #409eff;
  margin-bottom: 16px;
  font-size: 18px;
}

.score-summary {
  background: #f0f9ff;
  padding: 12px 16px;
  border-radius: 8px;
  margin-bottom: 16px;
  font-weight: bold;
  color: #409eff;
}

.quiz-grade-section {
  margin-top: 20px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 8px;
}

.auto-score {
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}

.score-note {
  margin-left: 8px;
  color: #909399;
  font-size: 14px;
}

.preview-content {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  max-height: 70vh;
  overflow: auto;
}

.preview-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.preview-pdf {
  width: 100%;
  height: 70vh;
  border: none;
}

.preview-text {
  width: 100%;
  height: 70vh;
  overflow: auto;
  padding: 16px;
  background: #f8f9fa;
  border: 1px solid #e9ecef;
  border-radius: 4px;
  font-family: 'Courier New', monospace;
  font-size: 14px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.preview-unsupported {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 40px;
  color: #909399;
}

.unsupported-icon {
  font-size: 48px;
  color: #c0c4cc;
}

.preview-unsupported p {
  margin: 0;
  font-size: 16px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.quiz-answer-card {
  margin-bottom: 16px;
  padding: 16px;
  border: 1px solid #e9ecef;
  border-radius: 8px;
  background: #fff;
  transition: all 0.3s;
}

.quiz-answer-card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.question-title {
  font-weight: bold;
  margin-bottom: 8px;
}

.score-tag {
  color: #909399;
  font-size: 0.8em;
  margin-left: 8px;
}

.answer-content {
  margin-bottom: 8px;
}

.correct-answer-row {
  margin-bottom: 8px;
}

.label {
  font-weight: bold;
  color: #606266;
  min-width: 80px;
  display: inline-block;
}

.student-answer {
  background-color: #f0f9ff;
  padding: 4px 8px;
  border-radius: 4px;
  border-left: 3px solid #409eff;
  color: #409eff;
  font-weight: 500;
}

.correct-answer {
  background-color: #f0f9ff;
  padding: 4px 8px;
  border-radius: 4px;
  border-left: 3px solid #67c23a;
  color: #67c23a;
  font-weight: 500;
}

.answer-score-row {
  display: flex;
  align-items: center;
}

.scoring-points-section {
  margin-top: 16px;
  padding: 16px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e9ecef;
}

.scoring-points-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.scoring-points-title {
  font-weight: 600;
  color: #409eff;
  font-size: 14px;
}

.scoring-points-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.scoring-point-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  background: #fff;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
}

.scoring-points-total {
  margin-top: 12px;
  padding: 8px;
  background: #e6f7ff;
  border-radius: 4px;
  text-align: right;
  font-weight: 500;
  color: #409eff;
}

.scoring-points-empty {
  padding: 12px;
  text-align: center;
  color: #909399;
}
</style>