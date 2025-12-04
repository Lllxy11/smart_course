<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ArrowDown, Document } from '@element-plus/icons-vue'
import { aiGradingService } from '@/services/aiGrading.service'
import {
  getTaskDetailById,
  getQuizDetail,
  parseQuestionBody,
  getQuestionTypeName,
  type QuizQuestionDetail,
} from '@/services/task'
import { useAuthStore } from '@/stores/auth'
import type {
  SubmissionGradeResult,
  ExportRequest,
  AutoGradeRequest,
  AutoGradeResponse,
  FeedbackResponse,
  FeedbackSummary,
  TaskFeedbackListResponse,
  StudentRecommendation,
  ExportStatusResponse,
  GradedShortAnswer,
  ReviewShortAnswerRequest,
  QuizResultItem,
  SubmissionGradingDetailResponse,
  ManualGradeRequest,
  ManualGradeResponse,
  QuestionAdjustment,
} from '@/types/aiGrading'

interface TableSpanMethodProps {
  row: FlatRow
  column: unknown
  rowIndex: number
  columnIndex: number
}

interface FileScore {
  index: number
  fileName: string
  fileExtension: string
  paperGrade: number
  c1?: number
  c2?: number
  completeness?: number
  innovation?: number
  filePath: string
}

interface StudentResult {
  studentId: number
  studentName: string
  submissionId: number
  submittedAt: string
  totalGrade: number
  feedback: string
  hasAiScore: boolean
  fileScores: FileScore[]
  aiGradeDetail?: SubmissionGradeResult
}

interface TaskAiScoreResult {
  taskId: number
  taskTitle: string
  taskDescription: string
  studentResults: StudentResult[]
}

interface FlatRow {
  studentId: number
  studentName: string
  submissionId: number
  fileName: string
  fileExtension: string
  paperGrade: number
  c1?: number
  c2?: number
  hasAiScore: boolean
  aiSummary?: string
  requiresTeacherReview?: boolean
}

interface CriteriaRow {
  label: string
  weight: number
}

interface ReviewAdjustmentRow {
  questionId: number
  questionTitle: string
  aiScore: number
  adjustedScore: number
  maxScore: number
  aiFeedback?: string | null
  comment: string
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const resultData = ref<TaskAiScoreResult | null>(null)
const loading = ref(false)
const exportLoading = ref(false)
const taskId = computed(() => Number(route.params.taskId) || 0)

const defaultObjectiveCriteria: CriteriaRow[] = [
  { label: '结构规范性', weight: 0.2 },
  { label: '内容契合度', weight: 0.2 },
  { label: '逻辑严谨性', weight: 0.2 },
  { label: '语言表达', weight: 0.2 },
  { label: '创新表现', weight: 0.2 },
]

const wholeTaskCriteria = ref<CriteriaRow[]>(
  JSON.parse(JSON.stringify(defaultObjectiveCriteria)),
)
const subjectiveCriteria = ref<CriteriaRow[]>([
  { label: '内容完整性', weight: 0.4 },
  { label: '表达清晰度', weight: 0.3 },
  { label: '思维创新', weight: 0.3 },
])

// 题目答案结构
interface QuestionAnswer {
  questionId: number
  questionText: string
  standardAnswer: string
  isSubjective: boolean
  maxScore: number
  scoringPoints?: ScoringPoint[] // 主观题的细化得分点
}

// 主观题细化得分点
interface ScoringPoint {
  point: string // 得分点描述
  score: number // 该得分点的分值
}

interface TaskQuestionOption {
  questionId: number
  questionText: string
  standardAnswer: string
  questionType: string
  maxScore: number
  isSubjective: boolean
  displayLabel: string
}

const wholeTaskForm = ref({
  questionIdsText: '',
  studentIdsText: '',
  questions: [] as QuestionAnswer[],
  selectedStudentIds: [] as number[],
  dryRun: false,
})
const wholeTaskLoading = ref(false)
const wholeTaskResponse = ref<AutoGradeResponse | null>(null)
const taskQuestionOptions = ref<TaskQuestionOption[]>([])
const taskQuestionLoading = ref(false)
const selectedQuestionToAdd = ref<number | null>(null)
const linkedQuizId = ref<number | null>(null)
const questionPickerError = ref<string | null>(null)

const reviewForm = ref({
  resultId: null as number | null,
  decision: 'ACCEPT',
  comment: '',
  adjustmentsText: '',
})
const reviewLoading = ref(false)
const reviewDetailLoading = ref(false)
const reviewDetail = ref<SubmissionGradingDetailResponse | null>(null)
const reviewAdjustmentList = ref<ReviewAdjustmentRow[]>([])

// 已批改的主观题列表
const gradedShortAnswers = ref<GradedShortAnswer[]>([])
const gradedAnswersLoading = ref(false)

// 复核主观题表单
const reviewShortAnswerForm = ref({
  answerId: null as number | null,
  newScore: 0,
  reviewComment: '',
  reviewReason: '',
})
const reviewShortAnswerLoading = ref(false)

// 主观题批改表单
const subjectiveForm = ref({
  submissionId: null as number | null,
  requireReview: false,
})
const subjectiveLoading = ref(false)

const feedbackForm = ref({
  submissionId: null as number | null,
  tone: 'ENCOURAGING',
  includeResources: true,
  includePlan: true,
})
const feedbackLoading = ref(false)
const feedbackPreview = ref<FeedbackResponse | null>(null)

const feedbackQuery = ref({
  page: 1,
  size: 5,
  status: '',
  studentId: '',
})
const feedbackTableLoading = ref(false)
const feedbackResponse = ref<TaskFeedbackListResponse | null>(null)
const feedbackList = ref<FeedbackSummary[]>([])

const recommendForm = ref({
  studentIdsText: '',
  topN: 3,
  resourceTypes: [] as string[],
})
const recommendLoading = ref(false)
const recommendations = ref<StudentRecommendation[]>([])

// 教师自主批改表单
const manualGradeForm = ref({
  selectedStudentIds: [] as number[], // 多选学生
  currentStudentIndex: 0, // 当前批改的学生索引
  questionId: null as number | null,
  submissionId: null as number | null,
  score: 0,
  maxScore: 0,
  comment: '',
  isCorrect: true,
})
const manualGradeLoading = ref(false)
// 学生答案相关
const studentAnswerLoading = ref(false)
const gradingDetailLoading = ref(false)
const currentStudentAnswer = ref<string>('')
const currentQuestionText = ref<string>('')
const currentQuestionTitle = ref<string>('')
const currentQuestionType = ref<string>('')
// 批改详情数据
const gradingDetail = ref<SubmissionGradingDetailResponse | null>(null)

const submissionQuery = ref({
  submissionId: null as number | null,
  includeRaw: false,
})
const submissionLoading = ref(false)
const submissionResult = ref<SubmissionGradeResult | null>(null)
const submissionRawVisible = ref(false)

// 测试结果查询已下线，相关状态保留占位以防未来扩展

// 可选项数据
const availableQuestionIds = computed(() => {
  const questionIds = new Set<number>()
  // 从任务题目选项中提取
  taskQuestionOptions.value.forEach(q => {
    if (q.questionId) questionIds.add(q.questionId)
  })
  // 从批改结果中提取
  if (resultData.value?.studentResults) {
    resultData.value.studentResults.forEach(stu => {
      if (stu.fileScores && stu.fileScores.length > 0) {
        stu.fileScores.forEach(file => {
          // 尝试从文件名中提取题目ID（如果有）
          const match = file.fileName.match(/题目(\d+)/)
          if (match) {
            questionIds.add(Number(match[1]))
          }
        })
      }
    })
  }
  return Array.from(questionIds).sort((a, b) => a - b)
})


const availableStudentIds = computed(() => {
  if (!resultData.value?.studentResults) return []
  const students = resultData.value.studentResults.map(stu => ({
    studentId: stu.studentId,
    studentName: stu.studentName,
  }))
  // 去重并按ID排序
  const unique = Array.from(
    new Map(students.map(s => [s.studentId, s])).values()
  ).sort((a, b) => a.studentId - b.studentId)
  return unique
})

const availableSubmissionIds = computed(() => {
  if (!resultData.value?.studentResults) return []
  return resultData.value.studentResults
    .map(stu => ({
      submissionId: stu.submissionId,
      studentName: stu.studentName,
      studentId: stu.studentId,
    }))
    .filter(s => s.submissionId > 0)
    .sort((a, b) => a.submissionId - b.submissionId)
})

const exportStatusId = ref('')
const exportStatusLoading = ref(false)
const exportStatusResult = ref<ExportStatusResponse | null>(null)

onMounted(async () => {
  if (!taskId.value) {
    ElMessage.error('任务ID无效')
    return
  }
  await Promise.all([
    loadTaskResults(),
    loadFeedbackList(),
    loadGradedShortAnswers(),
    loadTaskQuestions(),
  ])
})

// 监听题目选项变化，如果已选择题目但maxScore未正确设置，重新设置
watch(
  () => taskQuestionOptions.value,
  (newOptions) => {
    if (newOptions.length > 0 && manualGradeForm.value.questionId) {
      const question = newOptions.find(q => q.questionId === manualGradeForm.value.questionId)
      if (question) {
        // 直接使用题目的实际分数，不使用默认值
        const maxScore = question.maxScore ?? 0
        if (manualGradeForm.value.maxScore !== maxScore) {
          console.log('题目选项已加载，更新maxScore:', maxScore)
          manualGradeForm.value.maxScore = maxScore
          currentQuestionText.value = question.questionText || ''
        }
      }
    }
  },
  { deep: true }
)

// 监听已批改答案列表变化，如果已选择学生和题目，尝试加载答案
watch(
  () => gradedShortAnswers.value,
  (newAnswers) => {
    if (newAnswers.length > 0 && currentGradingStudent.value && manualGradeForm.value.questionId) {
      // 检查是否有匹配的答案
      const hasAnswer = newAnswers.some(
        a => a.studentId === currentGradingStudent.value!.studentId && a.questionId === manualGradeForm.value.questionId
      )
      if (hasAnswer && !currentStudentAnswer.value && currentSubmissionId.value) {
        console.log('已批改答案列表已更新，尝试加载答案')
        loadCurrentStudentGradingDetail()
      }
    }
  },
  { deep: true }
)

async function loadTaskResults() {
  loading.value = true
  try {
    const res = await aiGradingService.getTaskAiScoreResults(taskId.value)
    resultData.value = res.data || res
    
    // 更新统计数据
    console.log('任务批改结果已加载:', {
      total: resultData.value?.studentResults?.length || 0,
      hasAiScore: resultData.value?.studentResults?.filter(s => s.hasAiScore).length || 0
    })
    
    // 数据已经在服务层处理好了，这里不需要再次获取详情
  } catch (error: any) {
    console.error('加载任务批改结果失败:', error)
    // 如果API不存在，显示友好提示
    if (error.response?.status === 404) {
      ElMessage.warning('该任务暂无批改结果，请先进行智能批改')
      resultData.value = {
        taskId: taskId.value,
        taskTitle: `任务 ${taskId.value}`,
        taskDescription: '',
        studentResults: [],
      }
    } else {
    ElMessage.error(error.response?.data?.message || '加载批改结果失败')
    }
  } finally {
    loading.value = false
  }
}

async function loadTaskQuestions() {
  if (!taskId.value) return
  taskQuestionLoading.value = true
  questionPickerError.value = null
  try {
    const detail = await getTaskDetailById(taskId.value)
    const quizId =
      detail.quizId ??
      detail.quizDetail?.id ??
      (detail.quizDetail as unknown as { quizId?: number })?.quizId
    linkedQuizId.value = quizId ?? null

    let questions: QuizQuestionDetail[] = detail.quizDetail?.questions ?? []
    const teacherId = Number(auth.user?.teacherId)
    if (quizId && teacherId) {
      try {
        const quizDetail = await getQuizDetail(quizId, teacherId)
        if (quizDetail?.questions?.length) {
          questions = quizDetail.questions
        }
      } catch (error) {
        console.warn('获取试卷详情失败，将使用任务附带的题目列表', error)
      }
    }

    taskQuestionOptions.value = transformQuizQuestionsToOptions(questions)
  } catch (error: any) {
    console.error('加载任务题目失败:', error)
    questionPickerError.value =
      error?.message || error?.response?.data?.message || '未能获取任务题目列表，可手动输入'
    taskQuestionOptions.value = []
  } finally {
    taskQuestionLoading.value = false
  }
}

function transformQuizQuestionsToOptions(questions: QuizQuestionDetail[]): TaskQuestionOption[] {
  const seen = new Set<number>()
  return questions
    .map((question) => {
      const parsed = parseQuestionBody(question.body || '{}')
      const text =
        (parsed?.stem ||
          parsed?.question ||
          parsed?.content ||
          parsed?.prompt ||
          '').toString().trim()
      const answer = (parsed?.answer || parsed?.correctAnswer || '').toString().trim()
      const score = question.score ?? (parsed?.score ? Number(parsed.score) : undefined)
      const readableType = getQuestionTypeName(question.type || 'SHORT_ANSWER')
      const isSubjective =
        (question.type || '').toUpperCase() === 'SHORT_ANSWER' ||
        (question.type || '').toUpperCase() === 'ESSAY'

      return {
        questionId: question.questionId,
        questionText: text || `题目 ${question.questionId}`,
        standardAnswer: answer,
        questionType: question.type || 'SHORT_ANSWER',
        maxScore: score ?? 0,
        isSubjective,
        displayLabel: `[${question.questionId}] ${
          text ? text.slice(0, 32) : '题干缺失'
        } · ${readableType} · ${score ?? '-'}分`,
      } as TaskQuestionOption
    })
    .filter((item) => {
      if (!item.questionId || seen.has(item.questionId)) return false
      seen.add(item.questionId)
      return true
    })
}

async function loadFeedbackList() {
  if (!taskId.value) return
  feedbackTableLoading.value = true
  try {
    const res = await aiGradingService.getTaskFeedbackList(taskId.value, {
      page: feedbackQuery.value.page,
      size: feedbackQuery.value.size,
      status: (feedbackQuery.value.status as 'PENDING' | 'GENERATED' | 'FAILED' | undefined) || undefined,
      studentId: feedbackQuery.value.studentId
        ? Number(feedbackQuery.value.studentId)
        : undefined,
    })
    feedbackResponse.value = res
    feedbackList.value = res.feedbackList
  } catch (error: any) {
    console.error('加载反馈列表失败:', error)
    ElMessage.error('加载个性化反馈列表失败')
  } finally {
    feedbackTableLoading.value = false
  }
}

function goBack() {
  router.back()
}

const flatRows = computed<FlatRow[]>(() => {
  if (!resultData.value) return []
  const rows: FlatRow[] = []
  for (const stu of resultData.value.studentResults) {
    if (stu.fileScores && stu.fileScores.length > 0) {
      for (const file of stu.fileScores) {
        rows.push({
          studentId: stu.studentId,
          studentName: stu.studentName,
          submissionId: stu.submissionId,
          fileName: file.fileName,
          fileExtension: file.fileExtension,
          // 展示该提交最新的总分（优先使用 totalGrade），而不是历史的 AI 初始得分
          paperGrade: stu.totalGrade ?? file.paperGrade,
          c1: file.c1 ?? file.completeness,
          c2: file.c2 ?? file.innovation,
          hasAiScore: stu.hasAiScore,
          aiSummary: stu.aiGradeDetail?.aiSummary,
          requiresTeacherReview: stu.aiGradeDetail?.requiresTeacherReview,
        })
      }
    } else {
      rows.push({
        studentId: stu.studentId,
        studentName: stu.studentName,
        submissionId: stu.submissionId,
        fileName: '未提交文件',
        fileExtension: '-',
        paperGrade: stu.totalGrade,
        hasAiScore: stu.hasAiScore,
        aiSummary: stu.aiGradeDetail?.aiSummary,
        requiresTeacherReview: stu.aiGradeDetail?.requiresTeacherReview,
      })
    }
  }
  return rows
})

function tableSpanMethod({ rowIndex, columnIndex }: TableSpanMethodProps) {
  if (columnIndex === 0) {
    const student = flatRows.value[rowIndex].studentName
    const firstIndex = flatRows.value.findIndex((r) => r.studentName === student)
    const count = flatRows.value.filter((r) => r.studentName === student).length
    if (rowIndex === firstIndex) {
      return { rowspan: count, colspan: 1 }
    }
    return { rowspan: 0, colspan: 0 }
  }
}

async function viewDetailedScore(submissionId: number) {
  try {
    loading.value = true
    const detail = await aiGradingService.getSubmissionGrade(
      submissionId,
      true,
      false,
    )
    let detailHtml = `
      <div style="text-align: left; line-height: 1.8;">
        <p><strong>总分：</strong>${detail.totalScore}</p>
    `
    if (detail.objectiveScores && Object.keys(detail.objectiveScores).length > 0) {
      detailHtml += '<p><strong>客观题得分：</strong></p><ul>'
      for (const [key, value] of Object.entries(detail.objectiveScores)) {
        detailHtml += `<li>${key}: ${value}</li>`
      }
      detailHtml += '</ul>'
    }
    if (detail.subjectiveScores && Object.keys(detail.subjectiveScores).length > 0) {
      detailHtml += '<p><strong>主观题得分：</strong></p><ul>'
      for (const [key, value] of Object.entries(detail.subjectiveScores)) {
        detailHtml += `<li>${key}: ${value}</li>`
      }
      detailHtml += '</ul>'
    }
    if (detail.aiSummary) {
      detailHtml += `<p><strong>AI评价：</strong></p><p style="color: #606266;">${detail.aiSummary}</p>`
    }
    if (detail.subjectiveReviews && detail.subjectiveReviews.length > 0) {
      detailHtml += '<p><strong>教师复核记录：</strong></p>'
      for (const review of detail.subjectiveReviews) {
        detailHtml += `
          <div style="background: #f5f7fa; padding: 10px; margin: 5px 0; border-radius: 4px;">
            <p>调整分数: ${review.adjustedScore}</p>
            <p>评语: ${review.comment}</p>
            <p>时间: ${review.reviewedAt}</p>
          </div>
        `
      }
    }
    detailHtml += '</div>'
    ElMessageBox.alert(detailHtml, '详细评分信息', {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '关闭',
    })
  } catch (error: any) {
    console.error('查看详细评分失败:', error)
    ElMessage.error('查看详细评分失败')
  } finally {
    loading.value = false
  }
}

function buildCriteriaMap(rows: CriteriaRow[]) {
  return rows.reduce<Record<string, number>>((acc, row) => {
    if (row.label.trim()) {
      acc[row.label.trim()] = Number(row.weight) || 0
    }
    return acc
  }, {})
}

function parseNumberList(value: string) {
  if (!value.trim()) return []
  return value
    .split(/[\s,，、;；]+/)
    .map((item) => Number(item.trim()))
    .filter((num) => !Number.isNaN(num))
}

function addQuestion() {
  wholeTaskForm.value.questions.push({
    questionId: 0,
    questionText: '',
    standardAnswer: '',
    isSubjective: false,
    maxScore: 10,
    scoringPoints: [],
  })
}

function removeQuestion(index: number) {
  wholeTaskForm.value.questions.splice(index, 1)
}

function applyQuestionOptionToForm(questionIndex: number, selectedId?: number | string | null) {
  if (selectedId === null || selectedId === undefined || selectedId === '') return
  const numericId = Number(selectedId)
  const target = wholeTaskForm.value.questions[questionIndex]
  if (!target) return
  const option = taskQuestionOptions.value.find((item) => item.questionId === numericId)
  if (!Number.isNaN(numericId)) {
    target.questionId = numericId
  }
  if (!option) return
  target.questionText = option.questionText
  target.standardAnswer = option.standardAnswer
  target.isSubjective = option.isSubjective
  target.maxScore = option.maxScore || target.maxScore
  target.scoringPoints = option.isSubjective ? target.scoringPoints || [] : []
}

function handleAddExistingQuestion() {
  if (!selectedQuestionToAdd.value) {
    ElMessage.warning('请选择需要添加的题目')
    return
  }
  const option = taskQuestionOptions.value.find(
    (item) => item.questionId === selectedQuestionToAdd.value,
  )
  if (!option) {
    ElMessage.error('未找到所选题目')
    return
  }
  wholeTaskForm.value.questions.push({
    questionId: option.questionId,
    questionText: option.questionText,
    standardAnswer: option.standardAnswer,
    isSubjective: option.isSubjective,
    maxScore: option.maxScore || 10,
    scoringPoints: option.isSubjective ? [] : [],
  })
  selectedQuestionToAdd.value = null
  ElMessage.success('题目已添加到批改列表')
}

function addScoringPoint(questionIndex: number) {
  if (!wholeTaskForm.value.questions[questionIndex].scoringPoints) {
    wholeTaskForm.value.questions[questionIndex].scoringPoints = []
  }
  wholeTaskForm.value.questions[questionIndex].scoringPoints!.push({
    point: '',
    score: 0,
  })
}

function removeScoringPoint(questionIndex: number, pointIndex: number) {
  wholeTaskForm.value.questions[questionIndex].scoringPoints?.splice(pointIndex, 1)
}

function addObjectiveCriteriaRow() {
  wholeTaskCriteria.value.push({ label: '', weight: 0 })
}

function removeObjectiveCriteriaRow(index: number) {
  if (wholeTaskCriteria.value.length === 1) return
  wholeTaskCriteria.value.splice(index, 1)
}

function addSubjectiveCriteriaRow() {
  subjectiveCriteria.value.push({ label: '', weight: 0 })
}

function removeSubjectiveCriteriaRow(index: number) {
  if (subjectiveCriteria.value.length === 1) return
  subjectiveCriteria.value.splice(index, 1)
}

async function handleWholeTaskGrade() {
  if (!taskId.value) return
  
  // 验证题目答案（若填写）
  for (const q of wholeTaskForm.value.questions) {
    if (!q.questionText.trim()) {
      ElMessage.warning('请填写题目内容')
    return
  }
    if (!q.standardAnswer.trim()) {
      ElMessage.warning('请填写标准答案')
    return
  }
    if (q.isSubjective && (!q.scoringPoints || q.scoringPoints.length === 0)) {
      ElMessage.warning('主观题请至少添加一个细化得分点')
      return
    }
  }
  
  wholeTaskLoading.value = true
  try {
    const payload: AutoGradeRequest = {
      dryRun: wholeTaskForm.value.dryRun,
    }

    // 构建题目ID列表
    const manualQuestionIds = parseNumberList(wholeTaskForm.value.questionIdsText)
    const questionIdsFromOverrides = wholeTaskForm.value.questions
      .map((q) => q.questionId)
      .filter((id) => id > 0)
    const questionIds = Array.from(
      new Set([...manualQuestionIds, ...questionIdsFromOverrides]),
    ).filter((id) => id > 0)
    if (questionIds.length) {
      payload.questionIds = questionIds
    }
    const manualStudentIds = parseNumberList(wholeTaskForm.value.studentIdsText)
    const studentIds = Array.from(
      new Set([
        ...manualStudentIds,
        ...wholeTaskForm.value.selectedStudentIds.filter((id) => !!id),
      ]),
    )
    if (studentIds.length) {
      payload.studentIds = studentIds
    }
    
    // 构建评分标准（从主观题的细化得分点中提取）
    const criteria = buildCriteriaMap(wholeTaskCriteria.value)
    if (Object.keys(criteria).length) {
      payload.criteria = criteria
    }
    
    // 添加学生ID列表（如果后端支持）
    const extendedPayload: any = {
      ...payload,
      studentIds: payload.studentIds,
      questions: wholeTaskForm.value.questions.length
        ? wholeTaskForm.value.questions.map((q) => ({
            questionId: q.questionId,
            questionText: q.questionText,
            standardAnswer: q.standardAnswer,
            isSubjective: q.isSubjective,
            maxScore: q.maxScore,
            scoringPoints: q.isSubjective
              ? (q.scoringPoints || []).map((p) => ({
                  point: p.point,
                  score: p.score,
                }))
        : undefined,
          }))
        : undefined,
    }
    
    const res = await aiGradingService.autoGradeObjective(taskId.value, extendedPayload)
    wholeTaskResponse.value = res
    ElMessage.success('已提交整份智能批改任务')
    // 延迟刷新结果，给后端处理时间
    setTimeout(() => {
      loadTaskResults()
    }, 2000)
  } catch (error: any) {
    console.error('整份批改失败:', error)
    ElMessage.error(error.response?.data?.message || '整份批改失败')
  } finally {
    wholeTaskLoading.value = false
  }
}

async function handleSubjectiveGrade() {
  if (!subjectiveForm.value.submissionId) {
    ElMessage.warning('请选择要批改的提交')
    return
  }
  const criteria = buildCriteriaMap(subjectiveCriteria.value)
  if (!Object.keys(criteria).length) {
    ElMessage.warning('请至少配置一个评分维度')
    return
  }
  subjectiveLoading.value = true
  try {
    await aiGradingService.gradeSubjective(subjectiveForm.value.submissionId, {
      criteria,
      requireReview: subjectiveForm.value.requireReview,
    })
    ElMessage.success('主观题AI批改已提交')
    await loadTaskResults()
  } catch (error: any) {
    console.error('主观题批改失败:', error)
    ElMessage.error(error.response?.data?.message || '主观题批改失败')
  } finally {
    subjectiveLoading.value = false
  }
}

async function handleTeacherReview() {
  if (!reviewForm.value.resultId) {
    ElMessage.warning('请选择需要复核的评分结果')
    return
  }
  const reviewerId = Number(auth.user?.teacherId)
  if (!reviewerId) {
    ElMessage.error('无法获取当前教师信息')
    return
  }

  const submissionId = reviewForm.value.resultId

  let questionAdjustments: QuestionAdjustment[] | undefined
  if (reviewAdjustmentList.value.length) {
    const prepared = reviewAdjustmentList.value
      .filter(row => row.adjustedScore !== row.aiScore || row.comment.trim())
      .map(row => ({
        questionId: row.questionId,
        adjustedScore: row.adjustedScore,
        comment: row.comment.trim() || undefined,
      }))
    if (prepared.length) {
      questionAdjustments = prepared
    }
  }
  
  let adjustedScores: Record<string, number> | undefined
  if (!questionAdjustments?.length && reviewForm.value.adjustmentsText.trim()) {
    try {
      adjustedScores = JSON.parse(reviewForm.value.adjustmentsText)
    } catch (error) {
      ElMessage.error('分数调整格式需为JSON')
      return
    }
  }

  reviewLoading.value = true
  try {
    const detail = await aiGradingService.getSubmissionGrade(submissionId, true, false)
    const resultId = (detail as any).resultId ?? submissionId

    await aiGradingService.reviewGradeResult(resultId, {
      reviewerId,
      adjustedScores,
      questionAdjustments,
      comment: reviewForm.value.comment,
      finalDecision: reviewForm.value.decision as 'ACCEPT' | 'ADJUST' | 'REJECT',
    })
    ElMessage.success('复核意见已提交')
    reviewForm.value.comment = ''
    reviewForm.value.adjustmentsText = ''
    reviewForm.value.resultId = null
    reviewAdjustmentList.value = []
    reviewDetail.value = null
    await Promise.all([loadTaskResults(), loadGradedShortAnswers()])
  } catch (error: any) {
    console.error('教师复核失败:', error)
    ElMessage.error(error.response?.data?.message || '教师复核失败')
  } finally {
    reviewLoading.value = false
  }
}

function resetReviewDetail() {
  reviewDetail.value = null
  reviewAdjustmentList.value = []
}

function reviewRowKey(row: ReviewAdjustmentRow) {
  return row.questionId
}

async function loadReviewDetail(submissionId: number) {
  reviewDetailLoading.value = true
  try {
    console.log('加载教师复核详情:', submissionId)
    const detail = await aiGradingService.getSubmissionGradingDetail(submissionId)
    reviewDetail.value = detail
    reviewAdjustmentList.value = (detail.questionResults || []).map((q) => ({
      questionId: q.questionId,
      questionTitle: q.questionTitle || `题目${q.questionId}`,
      aiScore: q.score ?? 0,
      adjustedScore: q.score ?? 0,
      maxScore: q.maxScore ?? 0,
      aiFeedback: q.feedback,
      comment: '',
    }))
  } catch (error: any) {
    const errorMsg = error.response?.data?.message || error.message || '加载复核详情失败'
    ElMessage.error(errorMsg)
    resetReviewDetail()
  } finally {
    reviewDetailLoading.value = false
  }
}

watch(
  () => reviewForm.value.resultId,
  (submissionId) => {
    if (submissionId) {
      loadReviewDetail(submissionId)
    } else {
      resetReviewDetail()
    }
  },
)

// 获取当前批改的学生信息
const currentGradingStudent = computed(() => {
  if (manualGradeForm.value.selectedStudentIds.length === 0) return null
  const studentId = manualGradeForm.value.selectedStudentIds[manualGradeForm.value.currentStudentIndex]
  if (!studentId) return null
  return availableStudentIds.value.find(s => s.studentId === studentId)
})

// 获取当前学生的提交ID
const currentSubmissionId = computed(() => {
  if (!currentGradingStudent.value) return null
  const student = resultData.value?.studentResults.find(s => s.studentId === currentGradingStudent.value!.studentId)
  return student?.submissionId || null
})

// 加载当前学生的批改详情
async function loadCurrentStudentGradingDetail() {
  if (!currentSubmissionId.value || !manualGradeForm.value.questionId) {
    gradingDetail.value = null
    return
  }
  
  gradingDetailLoading.value = true
  try {
    const detail = await aiGradingService.getSubmissionGradingDetail(currentSubmissionId.value)
    gradingDetail.value = detail
    
    // 找到当前题目的信息
    const questionResult = detail.questionResults.find(
      q => q.questionId === manualGradeForm.value.questionId
    )
    
    if (questionResult) {
      // 更新题目信息
      manualGradeForm.value.maxScore = questionResult.maxScore || 0
      currentQuestionTitle.value = questionResult.questionTitle || ''
      currentQuestionText.value = questionResult.questionTitle || ''
      currentQuestionType.value = questionResult.questionType || ''
      currentStudentAnswer.value = questionResult.studentAnswer || ''
      
      // 如果已有分数，填充到表单
      if (questionResult.score !== null && questionResult.score !== undefined) {
        manualGradeForm.value.score = questionResult.score
      }
      if (questionResult.feedback) {
        manualGradeForm.value.comment = questionResult.feedback
      }
      if (questionResult.isCorrect !== null && questionResult.isCorrect !== undefined) {
        manualGradeForm.value.isCorrect = questionResult.isCorrect
      }
    } else {
      // 如果题目不在详情中，尝试从题目选项中获取
      const question = taskQuestionOptions.value.find(q => q.questionId === manualGradeForm.value.questionId)
      if (question) {
        manualGradeForm.value.maxScore = question.maxScore ?? 0
        currentQuestionText.value = question.questionText || ''
        currentQuestionTitle.value = question.questionText || ''
      }
      currentStudentAnswer.value = '该题目尚未提交答案'
    }
  } catch (error: any) {
    console.error('加载批改详情失败:', error)
    ElMessage.error(error.response?.data?.message || '加载批改详情失败')
    currentStudentAnswer.value = '加载答案失败，请稍后重试'
  } finally {
    gradingDetailLoading.value = false
  }
}

// 切换到下一个学生
function nextStudent() {
  if (manualGradeForm.value.currentStudentIndex < manualGradeForm.value.selectedStudentIds.length - 1) {
    manualGradeForm.value.currentStudentIndex++
    resetGradingForm()
    loadCurrentStudentGradingDetail()
  }
}

// 切换到上一个学生
function prevStudent() {
  if (manualGradeForm.value.currentStudentIndex > 0) {
    manualGradeForm.value.currentStudentIndex--
    resetGradingForm()
    loadCurrentStudentGradingDetail()
  }
}

// 重置批改表单
function resetGradingForm() {
  manualGradeForm.value.score = 0
  manualGradeForm.value.comment = ''
  manualGradeForm.value.isCorrect = true
  currentStudentAnswer.value = ''
  gradingDetail.value = null
}

// 当选择题目时，加载当前学生的批改详情
function onManualGradeQuestionChange(questionId: number | null) {
  if (!questionId) {
    manualGradeForm.value.maxScore = 0
    currentQuestionText.value = ''
    currentQuestionTitle.value = ''
    currentStudentAnswer.value = ''
    return
  }
  
  // 如果有选中的学生，加载批改详情
  if (currentSubmissionId.value) {
    loadCurrentStudentGradingDetail()
  } else {
    // 否则从题目选项中获取基本信息
  const question = taskQuestionOptions.value.find(q => q.questionId === questionId)
  if (question) {
      manualGradeForm.value.maxScore = question.maxScore ?? 0
      currentQuestionText.value = question.questionText || ''
      currentQuestionTitle.value = question.questionText || ''
    }
  }
}

// 当选择学生列表变化时，重置到第一个学生
watch(
  () => manualGradeForm.value.selectedStudentIds,
  (newIds) => {
    if (newIds.length > 0) {
      manualGradeForm.value.currentStudentIndex = 0
      if (manualGradeForm.value.questionId) {
        loadCurrentStudentGradingDetail()
      }
    } else {
      resetGradingForm()
    }
  }
)

// 加载学生答案
async function loadStudentAnswer(studentId: number, questionId: number) {
  if (!studentId || !questionId) {
    currentStudentAnswer.value = ''
    return
  }
  
  studentAnswerLoading.value = true
  currentStudentAnswer.value = ''
  
  try {
    console.log('开始加载学生答案:', { studentId, questionId, gradedShortAnswersCount: gradedShortAnswers.value.length })
    
    // 方法1: 从已批改的主观题列表中查找（最可靠的方法）
    const gradedAnswer = gradedShortAnswers.value.find(
      a => a.studentId === studentId && a.questionId === questionId
    )
    if (gradedAnswer && gradedAnswer.studentAnswer) {
      currentStudentAnswer.value = gradedAnswer.studentAnswer
      console.log('从已批改列表中找到答案:', gradedAnswer.studentAnswer.substring(0, 50))
      studentAnswerLoading.value = false
      return
    }
    
    // 如果已批改列表为空或未加载，先尝试加载
    if (gradedShortAnswers.value.length === 0) {
      console.log('已批改列表为空，尝试重新加载...')
      try {
        await loadGradedShortAnswers()
        // 重新查找
        const retryAnswer = gradedShortAnswers.value.find(
          a => a.studentId === studentId && a.questionId === questionId
        )
        if (retryAnswer && retryAnswer.studentAnswer) {
          currentStudentAnswer.value = retryAnswer.studentAnswer
          console.log('重新加载后找到答案:', retryAnswer.studentAnswer.substring(0, 50))
          studentAnswerLoading.value = false
          return
        }
      } catch (error) {
        console.warn('重新加载已批改列表失败:', error)
      }
    }
    
    // 方法2: 从提交结果中获取（如果有）
    if (manualGradeForm.value.submissionId) {
      try {
        console.log('尝试从提交详情获取答案:', manualGradeForm.value.submissionId)
        const submissionDetail = await aiGradingService.getSubmissionGrade(
          manualGradeForm.value.submissionId,
          true,
          false
        )
        console.log('提交详情:', submissionDetail)
        // 尝试从提交详情中提取答案（如果后端返回了答案信息）
        // 注意：这取决于后端API是否返回答案内容
        if (submissionDetail.subjectiveScores && submissionDetail.subjectiveScores[`Q${questionId}`] !== undefined) {
          // 至少知道有这道题的得分
          console.log('找到题目得分:', submissionDetail.subjectiveScores[`Q${questionId}`])
        }
      } catch (error) {
        console.warn('从提交详情获取答案失败:', error)
      }
    }
    
    // 如果都没有找到，显示提示
    if (!currentStudentAnswer.value) {
      currentStudentAnswer.value = '未找到该学生的答案，可能尚未提交或答案尚未批改'
      console.log('未找到学生答案')
    }
  } catch (error: any) {
    console.error('加载学生答案失败:', error)
    currentStudentAnswer.value = '加载答案失败，请稍后重试'
  } finally {
    studentAnswerLoading.value = false
  }
}

// 教师自主批改
async function handleManualGrade() {
  if (!currentSubmissionId.value) {
    ElMessage.warning('请选择学生')
    return
  }
  if (!manualGradeForm.value.questionId) {
    ElMessage.warning('请选择题目')
    return
  }
  if (manualGradeForm.value.maxScore <= 0) {
    ElMessage.warning('题目总分无效，请先选择题目')
    return
  }
  if (manualGradeForm.value.score < 0 || manualGradeForm.value.score > manualGradeForm.value.maxScore) {
    ElMessage.warning(`分数必须在 0-${manualGradeForm.value.maxScore} 之间`)
    return
  }
  
  manualGradeLoading.value = true
  try {
    const teacherId = Number(auth.user?.teacherId) || null

    const request: ManualGradeRequest = {
      teacherId,
      questionGradings: [
        {
          questionId: manualGradeForm.value.questionId || undefined,
          score: manualGradeForm.value.score,
          feedback: manualGradeForm.value.comment || undefined,
          isCorrect: manualGradeForm.value.isCorrect,
        },
      ],
      // 可选：把本次得分也写到 totalGrade，方便后端直接更新提交总分
      totalGrade: manualGradeForm.value.score,
      overallFeedback: manualGradeForm.value.comment || undefined,
    }
    
    console.log('提交批改请求:', {
      submissionId: currentSubmissionId.value,
      request
    })
    
    const response = await aiGradingService.manualGradeSubmission(
      currentSubmissionId.value,
      request
    )
    
    console.log('批改响应:', response)
    
    if (response.success) {
      ElMessage.success(response.message || '批改结果已保存')
      
      // 同步更新所有相关数据
      await Promise.all([
        // 重新加载当前学生的批改详情
        loadCurrentStudentGradingDetail(),
        // 刷新任务结果（包含总分统计）
        loadTaskResults(),
        // 刷新已批改主观题列表（用于复核功能）
        loadGradedShortAnswers(),
      ])
      
      // 如果批改的是主观题，更新已批改列表中的分数
      if (response.questionType === 'SHORT_ANSWER' || response.questionType === 'ESSAY') {
        const answerIndex = gradedShortAnswers.value.findIndex(
          a => a.studentId === currentGradingStudent.value?.studentId && 
               a.questionId === response.questionId
        )
        if (answerIndex >= 0) {
          // 更新已批改列表中的分数
          gradedShortAnswers.value[answerIndex].currentScore = response.score
          gradedShortAnswers.value[answerIndex].originalScore = response.score
        }
      }
      
      // 自动切换到下一个学生（如果还有）
      if (manualGradeForm.value.currentStudentIndex < manualGradeForm.value.selectedStudentIds.length - 1) {
        setTimeout(() => {
          nextStudent()
        }, 500)
    } else {
        // 如果是最后一个学生，重置表单
        resetGradingForm()
      }
    } else {
      ElMessage.warning(response.message || '批改保存失败')
    }
  } catch (error: any) {
    console.error('教师自主批改失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '批改失败'
    ElMessage.error(errorMsg)
  } finally {
    manualGradeLoading.value = false
  }
}

async function handleFetchSubmissionResult() {
  if (!submissionQuery.value.submissionId) {
    ElMessage.warning('请选择提交ID')
    return
  }
  submissionLoading.value = true
  try {
    submissionResult.value = await aiGradingService.getSubmissionGrade(
      submissionQuery.value.submissionId,
      true,
      submissionQuery.value.includeRaw,
    )
    submissionRawVisible.value = submissionQuery.value.includeRaw
  } catch (error: any) {
    console.error('查询提交结果失败:', error)
    ElMessage.error(error.response?.data?.message || '查询失败')
  } finally {
    submissionLoading.value = false
  }
}

// 测验结果查询逻辑已移除（smart-learn-master 3 后端不再推荐在此页面直接查测验汇总）

async function handleGenerateFeedback() {
  if (!feedbackForm.value.submissionId) {
    ElMessage.warning('请选择提交记录')
    return
  }
  feedbackLoading.value = true
  try {
    const res = await aiGradingService.generatePersonalizedFeedback(
      feedbackForm.value.submissionId,
      {
        tone: feedbackForm.value.tone as 'ENCOURAGING' | 'NEUTRAL' | 'STRICT',
        includePlan: feedbackForm.value.includePlan,
        includeResources: feedbackForm.value.includeResources,
      },
    )
    feedbackPreview.value = res
    ElMessage.success('个性化反馈已生成')
    await loadFeedbackList()
  } catch (error: any) {
    console.error('生成反馈失败:', error)
    ElMessage.error(error.response?.data?.message || '生成反馈失败')
  } finally {
    feedbackLoading.value = false
  }
}

async function handleBatchRecommend() {
  recommendLoading.value = true
  try {
    const studentIds = parseNumberList(recommendForm.value.studentIdsText)
    const res = await aiGradingService.batchRecommendResources(taskId.value, {
      studentIds: studentIds.length ? studentIds : undefined,
      topN: recommendForm.value.topN,
      resourceTypes: recommendForm.value.resourceTypes.length
        ? recommendForm.value.resourceTypes
        : undefined,
    })
    recommendations.value = res.recommendations
    ElMessage.success('资源推荐生成完成')
  } catch (error: any) {
    console.error('资源推荐失败:', error)
    ElMessage.error(error.response?.data?.message || '资源推荐失败')
  } finally {
    recommendLoading.value = false
  }
}

function resetFeedbackFilters() {
  feedbackQuery.value = {
    page: 1,
    size: feedbackQuery.value.size,
    status: '',
    studentId: '',
  }
  loadFeedbackList()
}

async function handleCheckExportStatus() {
  if (!exportStatusId.value.trim()) {
    ElMessage.warning('请输入导出记录ID')
    return
  }
  const recordId = Number(exportStatusId.value)
  if (Number.isNaN(recordId)) {
    ElMessage.error('导出记录ID必须为数字')
    return
  }
  exportStatusLoading.value = true
  try {
    exportStatusResult.value = await aiGradingService.getExportStatus(recordId)
  } catch (error: any) {
    console.error('查询导出状态失败:', error)
    ElMessage.error(error.response?.data?.message || '查询导出状态失败')
  } finally {
    exportStatusLoading.value = false
  }
}

function handleFeedbackPageChange(page: number) {
  feedbackQuery.value.page = page
  loadFeedbackList()
}

// 加载已批改的主观题列表
async function loadGradedShortAnswers() {
  if (!taskId.value) {
    ElMessage.warning('任务ID无效')
    return
  }
  gradedAnswersLoading.value = true
  try {
    const answers = await aiGradingService.getGradedShortAnswers(taskId.value)
    gradedShortAnswers.value = answers || []
    console.log('已批改主观题列表加载完成，共', gradedShortAnswers.value.length, '条记录')
    
    if (gradedShortAnswers.value.length === 0) {
      console.warn('没有找到已批改的主观题')
    }
    
    // 如果已经选择了学生和题目，尝试重新加载答案
    if (currentSubmissionId.value && manualGradeForm.value.questionId) {
      console.log('自动重新加载学生答案...')
      await loadCurrentStudentGradingDetail()
    }
  } catch (error: any) {
    console.error('加载已批改主观题失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '加载已批改主观题失败'
    ElMessage.error(errorMsg)
    gradedShortAnswers.value = []
  } finally {
    gradedAnswersLoading.value = false
  }
}

// 复核主观题答案
async function handleReviewShortAnswer() {
  if (!reviewShortAnswerForm.value.answerId) {
    ElMessage.warning('请选择要复核的答案')
    return
  }
  if (reviewShortAnswerForm.value.newScore < 0) {
    ElMessage.warning('分数不能为负数')
    return
  }
  
  reviewShortAnswerLoading.value = true
  try {
    const params: ReviewShortAnswerRequest = {
      answerId: reviewShortAnswerForm.value.answerId,
      newScore: reviewShortAnswerForm.value.newScore,
      reviewComment: reviewShortAnswerForm.value.reviewComment || undefined,
      reviewReason: reviewShortAnswerForm.value.reviewReason || undefined,
    }
    await aiGradingService.reviewShortAnswer(params)
    ElMessage.success('复核成功')
    // 重置表单
    reviewShortAnswerForm.value = {
      answerId: null,
      newScore: 0,
      reviewComment: '',
      reviewReason: '',
    }
    // 重新加载数据
    await Promise.all([loadGradedShortAnswers(), loadTaskResults()])
  } catch (error: any) {
    console.error('复核主观题失败:', error)
    ElMessage.error(error.response?.data?.message || '复核失败')
  } finally {
    reviewShortAnswerLoading.value = false
  }
}

// 选择答案时自动填充当前分数
function onAnswerSelect(answerId: number) {
  const answer = gradedShortAnswers.value.find(a => a.answerId === answerId)
  if (answer) {
    reviewShortAnswerForm.value.newScore = answer.currentScore
  }
}

function getOriginalScore(answerId: number | null): string {
  if (!answerId) return '-'
  const answer = gradedShortAnswers.value.find(a => a.answerId === answerId)
  return answer ? `${answer.originalScore} / ${answer.maxScore}` : '-'
}

function getMaxScore(answerId: number | null): number {
  if (!answerId) return 100
  const answer = gradedShortAnswers.value.find(a => a.answerId === answerId)
  return answer ? answer.maxScore : 100
}

// 格式化日期时间
function formatDateTime(dateTime: string | undefined | null): string {
  if (!dateTime) return '-'
  try {
    const date = new Date(dateTime)
    if (isNaN(date.getTime())) return dateTime
    return date.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    })
  } catch (error) {
    return dateTime
  }
}

function showReviewHistory(answer: GradedShortAnswer) {
  if (!answer.reviewHistory || answer.reviewHistory.length === 0) {
    ElMessage.info('暂无复核历史')
    return
  }
  
  let historyHtml = `
    <div style="text-align: left; line-height: 1.8;">
      <p><strong>学生：</strong>${answer.studentName}</p>
      <p><strong>题目ID：</strong>${answer.questionId}</p>
      <p><strong>原始分数：</strong>${answer.originalScore} / ${answer.maxScore}</p>
      <p><strong>当前分数：</strong>${answer.currentScore} / ${answer.maxScore}</p>
      <hr style="margin: 16px 0; border: none; border-top: 1px solid #e2e6f0;" />
      <p><strong>复核历史：</strong></p>
  `
  
  answer.reviewHistory.forEach((review, index) => {
    historyHtml += `
      <div style="background: #f5f7fa; padding: 12px; margin: 8px 0; border-radius: 4px; border-left: 3px solid #409eff;">
        <p><strong>第 ${index + 1} 次复核</strong></p>
        <p><strong>复核人：</strong>${review.reviewerName || `ID: ${review.reviewerId}`}</p>
        <p><strong>复核时间：</strong>${formatDateTime(review.reviewedAt)}</p>
        <p><strong>分数变化：</strong>${review.scoreBefore} → ${review.scoreAfter}</p>
        ${review.reviewComment ? `<p><strong>评语：</strong>${review.reviewComment}</p>` : ''}
        ${review.reviewReason ? `<p><strong>原因：</strong>${review.reviewReason}</p>` : ''}
      </div>
    `
  })
  
  historyHtml += '</div>'
  
  ElMessageBox.alert(historyHtml, '复核历史记录', {
    dangerouslyUseHTMLString: true,
    confirmButtonText: '关闭',
    width: '600px',
  })
}

function formatJson(value: unknown) {
  try {
    return JSON.stringify(value, null, 2)
  } catch (error) {
    return String(value)
  }
}

const studentOptions = computed(() => resultData.value?.studentResults ?? [])

// 获取所有可选的学生列表（用于选择要批改的学生）
const availableStudents = computed(() => {
  if (!resultData.value?.studentResults) return []
  return resultData.value.studentResults.map(stu => ({
    studentId: stu.studentId,
    studentName: stu.studentName,
    submissionId: stu.submissionId,
  }))
})
const reviewCandidates = computed(() =>
  (resultData.value?.studentResults || []).filter((stu) => stu.hasAiScore),
)
const hasReviewAdjustments = computed(() =>
  reviewAdjustmentList.value.some(row => row.adjustedScore !== row.aiScore || row.comment.trim()),
)

const gradingFailures = computed(() => wholeTaskResponse.value?.gradingFailures || [])
const parsingFailures = computed(() => wholeTaskResponse.value?.parsingFailures || [])
const questionResultList = computed(
  () => wholeTaskResponse.value?.questionResults || [],
)

async function exportResults(format: 'PDF' | 'XLSX' | 'CSV') {
  try {
    exportLoading.value = true
    const exportRequest: ExportRequest = {
      format,
      includeFeedback: true,
      notify: false,
    }
    const exportResponse = await aiGradingService.exportTaskSummary(
      taskId.value,
      exportRequest,
    )
    ElMessage.success('导出任务已创建，正在生成文件...')
    const statusResponse = await aiGradingService.pollExportStatus(
      exportResponse.exportRecordId,
      2000,
      30,
    )
    if (statusResponse.status === 'COMPLETED' && statusResponse.downloadUrl) {
      const fileName =
        statusResponse.fileName ||
        `任务${taskId.value}_批改结果.${format.toLowerCase()}`
      await aiGradingService.downloadExportFile(
        statusResponse.downloadUrl,
        fileName,
      )
      ElMessage.success('导出成功！')
      exportStatusResult.value = statusResponse
    } else {
      ElMessage.error('导出失败')
    }
  } catch (error: any) {
    console.error('导出批改结果失败:', error)
    ElMessage.error(error.message || '导出失败')
  } finally {
    exportLoading.value = false
  }
}

const statistics = computed(() => {
  if (!resultData.value) return null
  const total = resultData.value.studentResults.length
  const hasAiScore = resultData.value.studentResults.filter(
    (s) => s.hasAiScore,
  ).length
  const needsReview = resultData.value.studentResults.filter(
    (s) => s.aiGradeDetail?.requiresTeacherReview,
  ).length
  const totalScores = resultData.value.studentResults
    .map((s) => s.totalGrade)
    .filter((g) => g > 0)
  const avgScore =
    totalScores.length > 0
      ? (totalScores.reduce((a, b) => a + b, 0) / totalScores.length).toFixed(2)
      : '0'
  const maxScore = totalScores.length > 0 ? Math.max(...totalScores) : 0
  const minScore = totalScores.length > 0 ? Math.min(...totalScores) : 0
  return {
    total,
    hasAiScore,
    needsReview,
    avgScore,
    maxScore,
    minScore,
  }
})
</script>

<template>
  <div class="task-ai-score-result-view">
    <div class="page-header">
      <h1>智能批改结果</h1>
      <div class="header-actions">
        <el-button @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
        返回
      </el-button>
        <el-dropdown @command="exportResults" :loading="exportLoading">
          <el-button type="primary" :loading="exportLoading">
            导出结果
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="XLSX">导出为 Excel</el-dropdown-item>
              <el-dropdown-item command="PDF">导出为 PDF</el-dropdown-item>
              <el-dropdown-item command="CSV">导出为 CSV</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <div v-if="resultData" class="task-info">
      <h2 class="task-title">{{ resultData.taskTitle }}</h2>
      <p class="task-description">{{ resultData.taskDescription }}</p>
    </div>

    <div v-if="statistics" class="statistics-cards">
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">总提交数</div>
          <div class="stat-value">{{ statistics.total }}</div>
        </div>
      </el-card>
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">已AI批改</div>
          <div class="stat-value success">{{ statistics.hasAiScore }}</div>
        </div>
      </el-card>
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">需要复核</div>
          <div class="stat-value warning">{{ statistics.needsReview }}</div>
        </div>
      </el-card>
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">平均分</div>
          <div class="stat-value">{{ statistics.avgScore }}</div>
        </div>
      </el-card>
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">最高分</div>
          <div class="stat-value">{{ statistics.maxScore }}</div>
        </div>
      </el-card>
      <el-card shadow="hover" class="stat-card">
        <div class="stat-content">
          <div class="stat-label">最低分</div>
          <div class="stat-value">{{ statistics.minScore }}</div>
        </div>
      </el-card>
    </div>

    <div class="smart-actions-grid">
      <el-card class="action-card full-width">
        <template #header>
          <div class="card-header">
            <span>整份智能批改</span>
          </div>
        </template>
        <el-form label-width="120px">
          <!-- 选择要批改的学生 -->
          <el-form-item label="选择学生">
            <el-select
              v-model="wholeTaskForm.selectedStudentIds"
              multiple
              filterable
              placeholder="选择要批改的学生（可多选）"
              style="width: 100%"
              collapse-tags
            >
              <el-option
                v-for="student in availableStudents"
                :key="student.studentId"
                :label="`${student.studentName} (ID: ${student.studentId})`"
                :value="student.studentId"
              />
            </el-select>
            <div class="form-tip">已选择 {{ wholeTaskForm.selectedStudentIds.length }} 名学生</div>
          </el-form-item>
          <el-form-item label="手动学生ID">
            <el-input
              v-model="wholeTaskForm.studentIdsText"
              placeholder="输入学生ID，逗号或空格分隔；留空表示全部学生"
              clearable
            />
          </el-form-item>
          <el-form-item label="题目ID筛选">
            <el-input
              v-model="wholeTaskForm.questionIdsText"
              placeholder="输入题目ID，逗号或空格分隔；留空表示全部题目"
              clearable
            />
          </el-form-item>

          <!-- 题目和标准答案 -->
          <el-form-item label="题目答案">
            <div class="questions-container">
              <div class="question-picker-bar">
                <el-select
                  v-model="selectedQuestionToAdd"
                  filterable
                  clearable
                  :loading="taskQuestionLoading"
                  :disabled="!taskQuestionOptions.length && !taskQuestionLoading"
                  placeholder="选择任务中的题目以快速添加"
                  style="flex: 1"
                >
                  <el-option
                    v-for="option in taskQuestionOptions"
                    :key="option.questionId"
                    :label="option.displayLabel"
                    :value="option.questionId"
                  />
                </el-select>
                <el-button
                  type="primary"
                  plain
                  :disabled="!selectedQuestionToAdd"
                  @click="handleAddExistingQuestion"
                >
                  添加到批改列表
                </el-button>
                <el-button text @click="loadTaskQuestions" :loading="taskQuestionLoading">
                  刷新题目
                </el-button>
              </div>
              <div class="form-tip" v-if="linkedQuizId">
                当前任务关联试卷 ID：{{ linkedQuizId }}，已加载 {{ taskQuestionOptions.length }} 道题
              </div>
              <el-alert
                v-if="questionPickerError"
                :title="questionPickerError"
                type="warning"
                :closable="false"
                show-icon
                class="question-picker-alert"
              />
              <div
                class="question-item"
                v-for="(question, qIndex) in wholeTaskForm.questions"
                :key="qIndex"
              >
                <div class="question-header">
                  <span class="question-number">题目 {{ qIndex + 1 }}</span>
                  <el-button
                    text
                    type="danger"
                    size="small"
                    @click="removeQuestion(qIndex)"
                  >
                    删除题目
                  </el-button>
                </div>
                
                <div class="question-content">
                  <el-form-item label="关联任务题目" style="margin-bottom: 12px;">
                    <el-select
                      :model-value="question.questionId || null"
                      filterable
                      clearable
                      :loading="taskQuestionLoading"
                      placeholder="选择题目后将自动填充"
                      @change="(value: number | string | null) => applyQuestionOptionToForm(qIndex, value)"
                    >
                      <el-option
                        v-for="option in taskQuestionOptions"
                        :key="option.questionId"
                        :label="option.displayLabel"
                        :value="option.questionId"
                      />
                    </el-select>
                  </el-form-item>
                  
                  <el-form-item label="题目ID" style="margin-bottom: 12px;">
                    <el-input-number
                      v-model="question.questionId"
                      :min="0"
                      placeholder="题目ID（可选）"
                      style="width: 100%"
                    />
                  </el-form-item>
                  
                  <el-form-item label="题目内容" style="margin-bottom: 12px;">
                    <el-input
                      v-model="question.questionText"
                      type="textarea"
                      :rows="2"
                      placeholder="请输入题目内容"
                    />
                  </el-form-item>
                  
                  <el-form-item label="标准答案" style="margin-bottom: 12px;">
                    <el-input
                      v-model="question.standardAnswer"
                      type="textarea"
                      :rows="3"
                      placeholder="请输入标准答案"
                    />
                  </el-form-item>
                  
                  <el-form-item label="题目类型" style="margin-bottom: 12px;">
                    <el-radio-group v-model="question.isSubjective">
                      <el-radio :label="false">客观题</el-radio>
                      <el-radio :label="true">主观题</el-radio>
                    </el-radio-group>
                  </el-form-item>
                  
                  <el-form-item label="满分" style="margin-bottom: 12px;">
                    <el-input-number
                      v-model="question.maxScore"
                      :min="0"
                      :max="100"
                      :step="1"
                      style="width: 100%"
                    />
                  </el-form-item>
                  
                  <!-- 主观题细化得分点 -->
                  <div v-if="question.isSubjective" class="scoring-points-section">
                    <div class="section-title">
                      <span>细化得分点</span>
                      <el-button
                        text
                        type="primary"
                        size="small"
                        @click="addScoringPoint(qIndex)"
                      >
                        + 添加得分点
                      </el-button>
                    </div>
                    <div
                      class="scoring-point-item"
                      v-for="(point, pIndex) in question.scoringPoints"
                      :key="pIndex"
                    >
                      <el-input
                        v-model="point.point"
                        placeholder="得分点描述（如：观点明确、逻辑清晰等）"
                        style="flex: 1; margin-right: 12px;"
                      />
                      <el-input-number
                        v-model="point.score"
                        :min="0"
                        :max="question.maxScore"
                        :step="0.5"
                        placeholder="分值"
                        style="width: 120px; margin-right: 12px;"
                      />
                      <el-button
                        text
                        type="danger"
                        size="small"
                        @click="removeScoringPoint(qIndex, pIndex)"
                      >
                        删除
                      </el-button>
                    </div>
                    <div v-if="!question.scoringPoints || question.scoringPoints.length === 0" class="empty-tip">
                      请添加细化得分点，用于AI批改时的评分参考
                    </div>
                  </div>
                </div>
              </div>
              
              <el-button
                type="primary"
                text
                @click="addQuestion"
                style="width: 100%; margin-top: 16px;"
              >
                + 添加题目
              </el-button>
            </div>
          </el-form-item>

          <!-- 评分维度（保留原有功能） -->
          <el-form-item label="评分维度">
          <div class="criteria-editor">
            <div
              class="criteria-row"
              v-for="(item, index) in wholeTaskCriteria"
              :key="index"
            >
              <el-input v-model="item.label" placeholder="评分维度" />
              <el-input-number
                v-model="item.weight"
                :min="0"
                :max="1"
                :step="0.05"
              />
              <el-button text type="danger" @click="removeObjectiveCriteriaRow(index)">
                删除
              </el-button>
            </div>
            <el-button text type="primary" @click="addObjectiveCriteriaRow">
              + 新增维度
            </el-button>
          </div>
          </el-form-item>

          <el-form-item label="试运行">
            <el-switch v-model="wholeTaskForm.dryRun" />
            <span class="form-tip" style="margin-left: 12px;">开启后仅试算，不保存结果</span>
          </el-form-item>
          
          <el-form-item>
            <el-button
              type="primary"
              :loading="wholeTaskLoading"
              @click="handleWholeTaskGrade"
              size="large"
            >
              开始整份批改
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="questionResultList.length" class="question-result-table">
          <h4>题目结果</h4>
          <el-table :data="questionResultList" size="small" stripe>
            <el-table-column prop="studentName" label="学生" min-width="120" />
            <el-table-column prop="questionId" label="题号" width="80" />
            <el-table-column prop="score" label="得分" width="90" />
            <el-table-column prop="isCorrect" label="结果" width="100">
              <template #default="{ row }">
                <el-tag v-if="row.isCorrect" type="success" size="small">正确</el-tag>
                <el-tag v-else type="warning" size="small">复核</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="AI反馈" min-width="200">
              <template #default="{ row }">
                <el-text truncated>{{ row.feedback || '-' }}</el-text>
              </template>
            </el-table-column>
            <el-table-column label="细化得分" min-width="200">
              <template #default="{ row }">
                <div v-if="row.pointScores?.length">
                  <div v-for="point in row.pointScores" :key="point.point">
                    {{ point.point }}：{{ point.score }}
                  </div>
                </div>
                <el-text v-else type="info">-</el-text>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-card
          v-if="gradingFailures.length"
          shadow="never"
          class="failure-card error"
        >
          <h4>批改失败 ({{ gradingFailures.length }})</h4>
          <ul>
            <li v-for="(failure, index) in gradingFailures" :key="index">
              <strong>题号：</strong>{{ failure.questionId || '-' }}
              <span v-if="failure.studentId">，学生ID：{{ failure.studentId }}</span>
              <span>，原因：{{ failure.reason }}</span>
            </li>
          </ul>
        </el-card>
        <el-card
          v-if="parsingFailures.length"
          shadow="never"
          class="failure-card warn"
        >
          <h4>标准答案解析失败 ({{ parsingFailures.length }})</h4>
          <ul>
            <li v-for="(failure, index) in parsingFailures" :key="index">
              <strong>题号：</strong>{{ failure.questionId || '-' }}
              <span>，详情：{{ failure.detail }}</span>
            </li>
          </ul>
        </el-card>
      </el-card>

    </div>

    <div class="smart-actions-grid">
      <el-card class="action-card full-width">
        <template #header>
          <div class="card-header">
            <span>教师自主批改</span>
          </div>
        </template>
        <el-form label-width="100px">
          <el-form-item label="选择学生" required>
            <el-select
              v-model="manualGradeForm.selectedStudentIds"
              multiple
              filterable
              placeholder="选择要批改的学生（可多选）"
              style="width: 100%"
              collapse-tags
              collapse-tags-tooltip
            >
              <el-option
                v-for="student in availableStudentIds"
                :key="student.studentId"
                :label="`${student.studentName} (ID: ${student.studentId})`"
                :value="student.studentId"
              />
            </el-select>
            <div class="form-tip">已选择 {{ manualGradeForm.selectedStudentIds.length }} 名学生</div>
          </el-form-item>
          
          <!-- 学生分页导航 -->
          <el-form-item v-if="manualGradeForm.selectedStudentIds.length > 0" label="当前学生">
            <div class="student-navigation">
              <el-button
                :disabled="manualGradeForm.currentStudentIndex === 0"
                @click="prevStudent"
                size="small"
              >
                <el-icon style="margin-right: 4px;"><ArrowLeft /></el-icon>
                上一个
              </el-button>
              <div class="student-info">
                <el-text type="primary" class="student-name">
                  {{ currentGradingStudent?.studentName || '未知' }}
                </el-text>
                <el-text type="info" class="student-index">
                  ({{ manualGradeForm.currentStudentIndex + 1 }} / {{ manualGradeForm.selectedStudentIds.length }})
                </el-text>
              </div>
              <el-button
                :disabled="manualGradeForm.currentStudentIndex >= manualGradeForm.selectedStudentIds.length - 1"
                @click="nextStudent"
                size="small"
              >
                下一个
                <el-icon style="margin-left: 4px;"><ArrowDown /></el-icon>
              </el-button>
            </div>
          </el-form-item>
          
          <el-form-item label="选择题目" required>
            <el-select
              v-model="manualGradeForm.questionId"
              filterable
              placeholder="选择要批改的题目"
              style="width: 100%"
              clearable
              @change="onManualGradeQuestionChange"
            >
              <el-option
                v-for="option in taskQuestionOptions"
                :key="option.questionId"
                :label="option.displayLabel"
                :value="option.questionId"
              />
            </el-select>
          </el-form-item>
          
          <!-- 题目内容区域 -->
          <div v-if="currentQuestionTitle" class="question-content-section">
            <div class="section-label">题目内容</div>
            <div class="question-content-box">
              {{ currentQuestionTitle }}
            </div>
          </div>
          
          <!-- 题目总分和学生答案区域 -->
          <div v-if="manualGradeForm.questionId" class="score-answer-section">
            <div class="score-row">
              <div class="score-label">题目总分</div>
              <div class="score-value">
                <el-text type="primary" style="font-weight: 600;">
                  {{ manualGradeForm.maxScore }}
                </el-text>
                <el-text type="info" style="margin-left: 4px; font-size: 13px;">分</el-text>
              </div>
            </div>
            
            <!-- 学生答案显示在总分下面 -->
            <div v-if="currentSubmissionId" class="student-answer-section">
              <div class="answer-header">
                <div class="answer-label">学生答案</div>
                <el-button
                  text
                  type="primary"
                  size="small"
                  :loading="gradingDetailLoading"
                  @click="loadCurrentStudentGradingDetail"
                  class="refresh-btn"
                >
                  <el-icon style="margin-right: 4px;"><ArrowDown /></el-icon>
                  刷新
                </el-button>
              </div>
              <div v-loading="gradingDetailLoading" class="answer-content">
                <div 
                  v-if="currentStudentAnswer && currentStudentAnswer !== '未找到该学生的答案，可能尚未提交或答案尚未批改' && currentStudentAnswer !== '加载答案失败，请稍后重试' && currentStudentAnswer !== '该题目尚未提交答案'" 
                  class="answer-text"
                >
                  {{ currentStudentAnswer }}
                </div>
                <div 
                  v-else 
                  class="answer-empty"
                  :class="{
                    'answer-warning': currentStudentAnswer === '未找到该学生的答案，可能尚未提交或答案尚未批改' || currentStudentAnswer === '加载答案失败，请稍后重试'
                  }"
                >
                  {{ currentStudentAnswer || '暂无答案，请先选择学生和题目' }}
                </div>
              </div>
            </div>
          </div>
          
          <el-form-item v-if="!manualGradeForm.questionId" label="满分">
            <el-text type="info" style="font-size: 14px;">请先选择题目以显示总分</el-text>
          </el-form-item>
          
          <el-form-item label="得分" required>
            <el-input-number
              v-model="manualGradeForm.score"
              :min="0"
              :max="manualGradeForm.maxScore"
              :step="0.5"
              :precision="1"
              style="width: 100%"
              placeholder="输入得分"
            />
            <div class="form-tip">满分：{{ manualGradeForm.maxScore }} 分，当前得分：{{ manualGradeForm.score }} / {{ manualGradeForm.maxScore }}</div>
          </el-form-item>
          
          <el-form-item label="是否正确">
            <el-radio-group v-model="manualGradeForm.isCorrect">
              <el-radio :label="true">正确</el-radio>
              <el-radio :label="false">错误</el-radio>
            </el-radio-group>
          </el-form-item>
          
          <el-form-item label="批改评语">
            <el-input
              v-model="manualGradeForm.comment"
              type="textarea"
              :rows="4"
              placeholder="输入批改评语（可选）"
              maxlength="500"
              show-word-limit
            />
          </el-form-item>
          
          <el-form-item>
            <el-button
              type="primary"
              :loading="manualGradeLoading"
              :disabled="!currentSubmissionId || !manualGradeForm.questionId"
              @click="handleManualGrade"
              style="width: 100%"
            >
              提交批改
            </el-button>
          </el-form-item>
        </el-form>
        
      </el-card>

      <el-card class="action-card full-width">
        <template #header>
          <div class="card-header">
            <span>提交结果查询</span>
          </div>
        </template>
        <div class="submission-query-layout">
          <el-form label-width="90px" class="submission-query-form">
            <el-form-item label="提交ID">
              <el-select
                v-model="submissionQuery.submissionId"
                filterable
                placeholder="选择提交ID"
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="submission in availableSubmissionIds"
                  :key="submission.submissionId"
                  :label="`${submission.studentName} - 提交ID: ${submission.submissionId}`"
                  :value="submission.submissionId"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="包含原始">
              <el-switch v-model="submissionQuery.includeRaw" />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="submissionLoading"
                @click="handleFetchSubmissionResult"
              >
                查询
              </el-button>
            </el-form-item>
          </el-form>

          <div class="submission-query-result">
            <div v-if="submissionResult" class="submission-result">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item label="总分">
                  {{ submissionResult.totalScore }}
                </el-descriptions-item>
                <el-descriptions-item label="AI总结">
                  {{ submissionResult.aiSummary || '-' }}
                </el-descriptions-item>
              </el-descriptions>
              <div class="submission-scores">
                <h4>客观题</h4>
                <div v-if="submissionResult.objectiveScores">
                  <div
                    v-for="(score, key) in submissionResult.objectiveScores"
                    :key="key"
                  >
                    {{ key }}：{{ score }}
                  </div>
                </div>
                <h4>主观题</h4>
                <div v-if="submissionResult.subjectiveScores">
                  <div
                    v-for="(score, key) in submissionResult.subjectiveScores"
                    :key="key"
                  >
                    {{ key }}：{{ score }}
                  </div>
                </div>
              </div>
              <el-collapse v-if="submissionRawVisible && submissionResult.rawAiResponse">
                <el-collapse-item title="原始数据">
                  <pre class="raw-json">{{ formatJson(submissionResult.rawAiResponse) }}</pre>
                </el-collapse-item>
              </el-collapse>
            </div>
            <el-empty v-else description="请选择提交并点击查询" />
          </div>
        </div>
      </el-card>

      <el-card class="action-card full-width">
        <template #header>
          <div class="card-header">
            <span>教师复核</span>
            <el-button text type="primary" size="small" @click="loadTaskResults">
              刷新
            </el-button>
          </div>
        </template>
        <el-form label-width="120px" class="review-form-inline">
          <el-form-item label="复核结果" class="review-result-item">
            <el-select
              v-model="reviewForm.resultId"
              placeholder="选择AI评分结果"
              clearable
              style="width: 100%"
              :loading="loading"
            >
              <el-option
                v-for="stu in reviewCandidates"
                :key="`${stu.submissionId}-${stu.studentId}`"
                :label="`${stu.studentName} - 提交ID: ${stu.submissionId}`"
                :value="stu.submissionId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="最终决定">
            <el-select v-model="reviewForm.decision" style="width: 220px">
              <el-option label="接受AI评分" value="ACCEPT" />
              <el-option label="调整后通过" value="ADJUST" />
              <el-option label="拒绝" value="REJECT" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="reviewLoading"
              :disabled="!reviewForm.resultId || (!hasReviewAdjustments && reviewForm.decision === 'ACCEPT')"
              @click="handleTeacherReview"
            >
              提交复核
            </el-button>
          </el-form-item>
        </el-form>

        <div v-if="reviewForm.resultId" class="review-detail-panel">
          <el-skeleton :rows="4" animated v-if="reviewDetailLoading" />
          <template v-else>
            <el-alert
              v-if="reviewDetail"
              type="info"
              :closable="false"
              show-icon
              class="review-detail-alert"
            >
              <template #default>
                <div class="review-detail-summary">
                  <span>提交ID：{{ reviewDetail.submissionId }}</span>
                  <span>AI总分：{{ reviewDetail.totalGrade ?? '-' }}</span>
                  <span>已批改题数：{{ reviewDetail.gradedQuestionCount ?? reviewAdjustmentList.length }}</span>
                </div>
              </template>
            </el-alert>
            <el-table
              v-if="reviewAdjustmentList.length"
              :data="reviewAdjustmentList"
              border
              size="small"
              :row-key="reviewRowKey"
              class="review-adjust-table"
            >
              <el-table-column prop="questionTitle" label="题目" min-width="180">
                <template #default="{ row }">
                  <div class="question-title-cell">
                    <span class="question-title-text">{{ row.questionTitle }}</span>
                    <el-tag size="small" type="info" class="question-id-tag">ID: {{ row.questionId }}</el-tag>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="AI得分/满分" width="140" align="center">
                <template #default="{ row }">
                  <div class="score-pair">
                    <el-text type="primary">{{ row.aiScore }}</el-text>
                    <span>/ {{ row.maxScore }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="调整分数" width="180">
                <template #default="{ row }">
                  <el-input-number
                    v-model="row.adjustedScore"
                    :min="0"
                    :max="row.maxScore"
                    :step="0.5"
                    size="small"
                    controls-position="right"
                  />
                </template>
              </el-table-column>
              <el-table-column label="复核评语" min-width="200">
                <template #default="{ row }">
                  <el-input
                    v-model="row.comment"
                    placeholder="可填写复核说明"
                    size="small"
                    maxlength="200"
                    show-word-limit
                  />
                </template>
              </el-table-column>
              <el-table-column label="AI反馈" min-width="220">
                <template #default="{ row }">
                  <el-text type="info" truncated>
                    {{ row.aiFeedback || '暂无反馈' }}
                  </el-text>
                </template>
              </el-table-column>
            </el-table>
            <el-empty
              v-else
              description="该提交暂无题目明细，选择其他学生尝试复核"
              image-size="80"
            />
          </template>
        </div>
      </el-card>

      <el-card class="action-card full-width">
        <template #header>
          <div class="card-header">
            <span>主观题复核（支持多次复核）</span>
            <el-button text type="primary" size="small" @click="loadGradedShortAnswers">
              刷新
            </el-button>
          </div>
        </template>
        <el-form label-width="120px">
          <el-form-item label="选择答案">
            <el-select
              v-model="reviewShortAnswerForm.answerId"
              placeholder="选择要复核的主观题答案"
              clearable
              filterable
              :loading="gradedAnswersLoading"
              style="width: 100%"
              @change="onAnswerSelect"
              @focus="loadGradedShortAnswers"
            >
              <el-option
                v-for="answer in gradedShortAnswers"
                :key="answer.answerId"
                :label="`${answer.studentName} - 题目${answer.questionId} (当前: ${answer.currentScore}/${answer.maxScore}分)`"
                :value="answer.answerId"
              >
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span>{{ answer.studentName }} - 题目{{ answer.questionId }}</span>
                  <el-text type="info" size="small" style="margin-left: 12px;">
                    当前: {{ answer.currentScore }}/{{ answer.maxScore }}分
                  </el-text>
                </div>
              </el-option>
              <el-option
                v-if="gradedShortAnswers.length === 0 && !gradedAnswersLoading"
                disabled
                label="暂无已批改的主观题"
                value=""
            />
            </el-select>
            <div class="form-tip" v-if="gradedShortAnswers.length > 0">
              共 {{ gradedShortAnswers.length }} 条已批改的主观题
            </div>
            <div class="form-tip" v-else-if="!gradedAnswersLoading" style="color: #909399;">
              暂无已批改的主观题，请先进行批改
            </div>
          </el-form-item>
          <el-form-item v-if="reviewShortAnswerForm.answerId" label="原始分数">
            <el-text type="info">
              {{ getOriginalScore(reviewShortAnswerForm.answerId) }}
            </el-text>
          </el-form-item>
          <el-form-item label="新分数">
            <el-input-number
              v-model="reviewShortAnswerForm.newScore"
              :min="0"
              :max="getMaxScore(reviewShortAnswerForm.answerId)"
              :step="0.5"
              style="width: 100%"
              placeholder="输入复核后的分数"
            />
          </el-form-item>
          <el-form-item label="复核评语">
            <el-input
              v-model="reviewShortAnswerForm.reviewComment"
              type="textarea"
              :rows="3"
              placeholder="填写复核评语（可选）"
            />
          </el-form-item>
          <el-form-item label="复核原因">
            <el-input
              v-model="reviewShortAnswerForm.reviewReason"
              type="textarea"
              :rows="2"
              placeholder="填写复核原因（可选）"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="reviewShortAnswerLoading"
              @click="handleReviewShortAnswer"
            >
              提交复核
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 已批改主观题列表 -->
      <el-card class="action-card full-width" v-loading="gradedAnswersLoading">
        <template #header>
          <div class="card-header">
            <span>已批改主观题列表</span>
            <el-button text type="primary" size="small" @click="loadGradedShortAnswers">
              刷新
            </el-button>
          </div>
        </template>
        <el-table
          :data="gradedShortAnswers"
          stripe
          border
          style="width: 100%"
          empty-text="暂无已批改的主观题"
        >
          <el-table-column prop="studentName" label="学生姓名" width="120" />
          <el-table-column prop="questionId" label="题目ID" width="100" />
          <el-table-column label="题目内容" min-width="200">
            <template #default="{ row }">
              <el-text truncated>{{ row.questionText }}</el-text>
            </template>
          </el-table-column>
          <el-table-column label="学生答案" min-width="200">
            <template #default="{ row }">
              <el-text truncated>{{ row.studentAnswer }}</el-text>
            </template>
          </el-table-column>
          <el-table-column label="原始分数" width="100" align="center">
            <template #default="{ row }">
              <el-text :type="row.isReviewed ? 'info' : 'primary'">
                {{ row.originalScore }}
              </el-text>
            </template>
          </el-table-column>
          <el-table-column label="当前分数" width="100" align="center">
            <template #default="{ row }">
              <el-text :type="row.isReviewed ? 'success' : 'primary'">
                {{ row.currentScore }}
              </el-text>
              <el-tag v-if="row.isReviewed" type="success" size="small" style="margin-left: 8px;">
                已复核
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="满分" width="80" align="center">
            <template #default="{ row }">
              {{ row.maxScore }}
            </template>
          </el-table-column>
          <el-table-column label="复核信息" min-width="200">
            <template #default="{ row }">
              <div v-if="row.isReviewed" class="review-info">
                <div v-if="row.reviewerName">
                  <el-text type="info" size="small">复核人：{{ row.reviewerName }}</el-text>
                </div>
                <div v-if="row.reviewedAt">
                  <el-text type="info" size="small">时间：{{ formatDateTime(row.reviewedAt) }}</el-text>
                </div>
                <div v-if="row.reviewComment">
                  <el-text type="info" size="small">评语：{{ row.reviewComment }}</el-text>
                </div>
                <div v-if="row.reviewReason">
                  <el-text type="info" size="small">原因：{{ row.reviewReason }}</el-text>
                </div>
              </div>
              <el-text v-else type="info" size="small">未复核</el-text>
            </template>
          </el-table-column>
          <el-table-column label="复核历史" width="120" align="center">
            <template #default="{ row }">
              <el-button
                v-if="row.reviewHistory && row.reviewHistory.length > 0"
                type="primary"
                link
                size="small"
                @click="showReviewHistory(row)"
              >
                查看历史 ({{ row.reviewHistory.length }})
              </el-button>
              <el-text v-else type="info" size="small">无</el-text>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <div class="smart-actions-grid">
      <el-card class="action-card">
        <template #header>
          <div class="card-header">
            <span>生成个性化反馈</span>
          </div>
        </template>
        <el-form label-width="90px">
          <el-form-item label="提交记录">
            <el-select
              v-model="feedbackForm.submissionId"
              placeholder="选择提交记录"
              clearable
            >
              <el-option
                v-for="stu in studentOptions"
                :key="`feedback-${stu.submissionId}`"
                :label="`${stu.studentName}（提交ID: ${stu.submissionId}`"
                :value="stu.submissionId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="反馈语气">
            <el-select v-model="feedbackForm.tone">
              <el-option label="鼓励" value="ENCOURAGING" />
              <el-option label="中性" value="NEUTRAL" />
              <el-option label="严格" value="STRICT" />
            </el-select>
          </el-form-item>
          <el-form-item label="附带资源">
            <el-switch v-model="feedbackForm.includeResources" />
          </el-form-item>
          <el-form-item label="学习计划">
            <el-switch v-model="feedbackForm.includePlan" />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="feedbackLoading"
              @click="handleGenerateFeedback"
            >
              生成反馈
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="feedbackPreview" class="feedback-preview">
          <h4>最新生成</h4>
          <p>{{ feedbackPreview.feedbackText }}</p>
          <div v-if="feedbackPreview.learningPlan" class="plan-block">
            <strong>学习计划：</strong>
            <p>{{ feedbackPreview.learningPlan }}</p>
          </div>
          <ul v-if="feedbackPreview.recommendedResources?.length">
            <li
              v-for="res in feedbackPreview.recommendedResources"
              :key="res.resourceId"
            >
              {{ res.title }}（{{ res.type }}）
            </li>
          </ul>
        </div>
      </el-card>

      <el-card class="action-card">
        <template #header>
          <div class="card-header">
            <span>批量推荐学习资料</span>
          </div>
        </template>
        <el-form label-width="90px">
          <el-form-item label="学生ID">
            <el-input
              v-model="recommendForm.studentIdsText"
              placeholder="留空为全部，逗号分隔"
            />
          </el-form-item>
          <el-form-item label="资源类型">
            <el-select
              v-model="recommendForm.resourceTypes"
              multiple
              collapse-tags
              placeholder="选择资源类型"
            >
              <el-option label="视频" value="video" />
              <el-option label="PDF" value="pdf" />
              <el-option label="PPT" value="ppt" />
              <el-option label="文章" value="article" />
              <el-option label="练习" value="exercise" />
              <el-option label="文档" value="document" />
            </el-select>
          </el-form-item>
          <el-form-item label="每人条数">
            <el-input-number v-model="recommendForm.topN" :min="1" :max="10" />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="recommendLoading"
              @click="handleBatchRecommend"
            >
              生成推荐
            </el-button>
          </el-form-item>
        </el-form>
        <div v-if="recommendations.length" class="recommendation-list">
          <div
            class="recommend-item"
            v-for="item in recommendations"
            :key="item.studentId"
          >
            <h4>{{ item.studentName || item.studentId }} 的推荐</h4>
            <ul>
              <li v-for="res in item.resources" :key="res.resourceId">
                {{ res.title }}（{{ res.type }}）
              </li>
            </ul>
          </div>
        </div>
      </el-card>
    </div>

    <el-card class="action-card full-width section-spaced-card">
      <template #header>
        <div class="card-header">
          <span>任务反馈列表</span>
          <div>
            <el-button size="small" @click="loadFeedbackList">刷新</el-button>
          </div>
        </div>
      </template>
      <el-form inline class="feedback-filter">
        <el-form-item label="状态">
          <el-select v-model="feedbackQuery.status" placeholder="全部" style="width: 140px">
            <el-option label="全部" value="" />
            <el-option label="生成中" value="PENDING" />
            <el-option label="已生成" value="GENERATED" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生ID">
          <el-input
            v-model="feedbackQuery.studentId"
            placeholder="输入学生ID"
            style="width: 150px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadFeedbackList">查询</el-button>
          <el-button @click="resetFeedbackFilters">重置</el-button>
        </el-form-item>
      </el-form>
      <el-table
        :data="feedbackList"
        v-loading="feedbackTableLoading"
        size="small"
        stripe
      >
        <el-table-column prop="studentName" label="学生" min-width="120" />
        <el-table-column prop="summary" label="反馈摘要" min-width="240" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'GENERATED'" type="success">完成</el-tag>
            <el-tag v-else-if="row.status === 'PENDING'" type="warning">生成中</el-tag>
            <el-tag v-else type="danger">失败</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="generatedAt" label="生成时间" width="180" />
      </el-table>
      <div class="table-pagination">
        <el-pagination
          layout="prev, pager, next"
          :current-page="feedbackQuery.page"
          :page-size="feedbackQuery.size"
          :total="feedbackResponse ? feedbackResponse.total : 0"
          @current-change="handleFeedbackPageChange"
        />
      </div>
    </el-card>

    <el-card class="action-card full-width section-spaced-card">
      <template #header>
        <div class="card-header">
          <span>导出任务状态</span>
        </div>
      </template>
      <el-form inline>
        <el-form-item label="导出记录ID">
          <el-input
            v-model="exportStatusId"
            placeholder="输入导出记录ID"
            style="width: 180px"
          />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="exportStatusLoading"
            @click="handleCheckExportStatus"
          >
            查询
          </el-button>
        </el-form-item>
      </el-form>
      <el-descriptions
        v-if="exportStatusResult"
        :column="3"
        border
        class="export-descriptions"
      >
        <el-descriptions-item label="状态">
          {{ exportStatusResult.status }}
        </el-descriptions-item>
        <el-descriptions-item label="完成时间">
          {{ exportStatusResult.completedAt || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="文件名">
          {{ exportStatusResult.fileName || '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="下载链接" :span="3">
          <a
            v-if="exportStatusResult.downloadUrl"
            :href="exportStatusResult.downloadUrl"
            target="_blank"
          >
            点击下载
          </a>
          <span v-else>暂不可用</span>
        </el-descriptions-item>
      </el-descriptions>
      <el-empty v-else description="还未查询导出记录" />
    </el-card>

    <el-card shadow="never" class="table-card section-spaced-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span class="card-title">批改详情</span>
        </div>
      </template>
      <el-table
        v-if="resultData && flatRows.length > 0"
        :data="flatRows"
        style="width: 100%"
        :span-method="tableSpanMethod"
        stripe
        border
      >
        <el-table-column prop="studentName" label="学生姓名" width="120" align="center" />
        <el-table-column label="提交文件" min-width="200">
          <template #default="{ row }">
            <div class="file-info">
              <el-icon class="file-icon"><Document /></el-icon>
              <span class="file-name">
                {{ row.fileName
                }}<span v-if="row.fileExtension !== '-'">.{{ row.fileExtension }}</span>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评分" min-width="260">
          <template #default="{ row }">
            <div class="score-info">
              <div class="score-main">
                <span class="label">评分:</span>
                <span class="value primary">{{ row.paperGrade ?? '-' }}</span>
              </div>
              <div class="score-detail" v-if="row.c1 !== undefined || row.c2 !== undefined">
                <span v-if="row.c1 !== undefined">
                  <span class="label">完整性:</span>
                  <span class="value">{{ row.c1 }}</span>
                </span>
                <span v-if="row.c2 !== undefined" style="margin-left: 16px">
                  <span class="label">创新性:</span>
                  <span class="value">{{ row.c2 }}</span>
                </span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="AI评价" min-width="200">
          <template #default="{ row }">
            <div class="ai-summary">
              <el-text v-if="row.aiSummary" type="info" truncated>
                {{ row.aiSummary }}
              </el-text>
              <el-text v-else type="info">暂无评价</el-text>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="!row.hasAiScore" type="info">未批改</el-tag>
            <el-tag v-else-if="row.requiresTeacherReview" type="warning">需复核</el-tag>
            <el-tag v-else type="success">已完成</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.hasAiScore"
              type="primary"
              link
              size="small"
              @click="viewDetailedScore(row.submissionId)"
            >
              查看详情
            </el-button>
            <el-text v-else type="info" size="small">-</el-text>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无批改结果" />
    </el-card>
  </div>
</template>

<style scoped>
.task-ai-score-result-view {
  padding: 20px 24px 24px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  flex-shrink: 0;
}

.page-header h1 {
  margin: 0;
  color: #333;
  font-size: 24px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.task-info {
  margin: 24px 0;
  padding: 20px;
  background: #f5f8ff;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}

.task-title {
  font-size: 1.4rem;
  font-weight: bold;
  color: #303133;
  margin: 0 0 8px 0;
}

.task-description {
  color: #606266;
  margin: 0;
  line-height: 1.6;
}

.statistics-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.smart-actions-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(360px, 1fr));
  gap: 24px;
  margin-bottom: 32px;
}

.action-card {
  border-radius: 10px;
  min-height: 100%;
}

.full-width {
  grid-column: 1 / -1;
}

.criteria-editor {
  background: #f8f9fb;
  border: 1px dashed #e2e6f0;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
}

.questions-container {
  width: 100%;
}

.question-picker-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.question-picker-alert {
  margin: 8px 0 12px 0;
}

.question-item {
  background: #f8f9fb;
  border: 1px solid #e2e6f0;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
}

.question-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e2e6f0;
}

.question-number {
  font-weight: bold;
  font-size: 16px;
  color: #409eff;
}

.question-content {
  background: white;
  padding: 16px;
  border-radius: 6px;
}

.scoring-points-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed #e2e6f0;
}

.section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-weight: 600;
  color: #606266;
}

.scoring-point-item {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
  gap: 8px;
}

.empty-tip {
  color: #909399;
  font-size: 14px;
  text-align: center;
  padding: 20px;
  background: #f5f7fa;
  border-radius: 6px;
}

.form-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.criteria-row {
  display: grid;
  grid-template-columns: 1fr 140px 70px;
  gap: 8px;
  margin-bottom: 8px;
}

.criteria-row:last-child {
  margin-bottom: 0;
}

.action-result {
  background: #f5f8ff;
  border-radius: 8px;
  padding: 12px;
  margin-top: 12px;
  color: #409eff;
  font-size: 14px;
}

.quiz-filter {
  display: flex;
  gap: 12px;
  margin: 12px 0;
}

.quiz-table {
  max-height: 220px;
  overflow: auto;
}

.compact-form :deep(.el-form-item) {
  margin-bottom: 12px;
}

.feedback-preview {
  background: #f9fbff;
  border-radius: 8px;
  padding: 12px;
  margin-top: 12px;
  color: #303133;
  line-height: 1.6;
}

.plan-block {
  background: #fff7e6;
  padding: 10px;
  border-radius: 6px;
  margin-top: 8px;
}

.recommendation-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.recommend-item {
  background: #f5f7fa;
  border-radius: 8px;
  padding: 12px;
}

.feedback-filter {
  margin-bottom: 12px;
}

.table-pagination {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}

.export-descriptions {
  margin-top: 12px;
}

.stat-card {
  border-radius: 8px;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-content {
  text-align: center;
}

.stat-label {
  font-size: 0.9rem;
  color: #909399;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 1.8rem;
  font-weight: bold;
  color: #409eff;
}

.stat-value.success {
  color: #67c23a;
}

.stat-value.warning {
  color: #e6a23c;
}

.table-card {
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 1.1rem;
  font-weight: bold;
  color: #303133;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.file-icon {
  color: #409eff;
  font-size: 1.2rem;
}

.file-name {
  color: #409eff;
  font-weight: 500;
}

.score-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.score-main,
.score-detail {
  display: flex;
  align-items: center;
  gap: 8px;
}

.score-info .label {
  color: #606266;
  font-size: 0.9rem;
}

.score-info .value {
  font-weight: bold;
  font-size: 1.1rem;
  color: #303133;
}

.score-info .value.primary {
  color: #67c23a;
  font-size: 1.3rem;
}

.ai-summary {
  max-width: 100%;
}

:deep(.el-table th.el-table__cell) {
  background-color: #f5f7fa;
  font-weight: bold;
  font-size: 0.95rem;
  color: #303133;
}

:deep(.el-table) {
  font-size: 0.9rem;
}

:deep(.el-table .el-table__row:hover) {
  background-color: #f5f8ff;
}

.review-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.review-info > div {
  line-height: 1.5;
}

.failure-card {
  margin-top: 16px;
  border-left: 4px solid #f56c6c;
}

.failure-card.warn {
  border-left-color: #e6a23c;
}

.failure-card ul {
  margin: 0;
  padding-left: 18px;
  color: #606266;
}

.question-result-table {
  margin-top: 16px;
}

.submission-result {
  margin-top: 12px;
  background: #f8f9fb;
  border-radius: 8px;
  padding: 12px;
}

.submission-scores {
  margin-top: 8px;
  line-height: 1.6;
}

.raw-json {
  background: #1e1e1e;
  color: #dcdcdc;
  padding: 12px;
  border-radius: 6px;
  overflow: auto;
}

/* 教师自主批改样式优化 */
.student-navigation {
  display: flex;
  align-items: center;
  gap: 16px;
  width: 100%;
  padding: 12px;
  background: #f8f9fb;
  border-radius: 8px;
  border: 1px solid #e2e6f0;
}

.student-info {
  flex: 1;
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.student-name {
  font-size: 16px;
  font-weight: 600;
}

.student-index {
  font-size: 14px;
}

.question-content-section {
  margin: 12px 0;
  padding: 12px;
  background: #f8f9fb;
  border-radius: 6px;
  border-left: 3px solid #409eff;
}

.section-label {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 8px;
}

.question-content-box {
  white-space: pre-wrap;
  padding: 10px 12px;
  background: #ffffff;
  border-radius: 4px;
  line-height: 1.6;
  color: #303133;
  border: 1px solid #e2e6f0;
  min-height: 40px;
  font-size: 14px;
}

.score-answer-section {
  margin: 12px 0;
  padding: 12px;
  background: #ffffff;
  border-radius: 6px;
  border: 1px solid #e2e6f0;
}

.score-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: #f0f7ff;
  border-radius: 4px;
  margin-bottom: 12px;
  border: 1px solid #b3d8ff;
}

.score-label {
  font-size: 14px;
  font-weight: 600;
  color: #409eff;
}

.score-value {
  display: flex;
  align-items: baseline;
}

.score-value .el-text {
  font-size: 16px !important;
}

.student-answer-section {
  margin-top: 12px;
}

.answer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.answer-label {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.refresh-btn {
  padding: 2px 8px;
  font-size: 12px;
}

.answer-content {
  min-height: 60px;
  position: relative;
}

.answer-text {
  white-space: pre-wrap;
  padding: 10px 12px;
  background: #f8f9fb;
  border-radius: 4px;
  line-height: 1.6;
  word-break: break-word;
  border: 1px solid #e2e6f0;
  color: #303133;
  font-size: 14px;
  min-height: 50px;
}

.answer-empty {
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  border: 1px dashed #d3d4d6;
  color: #909399;
  text-align: center;
  min-height: 50px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
}

.answer-warning {
  background: #fef0f0;
  border-color: #fbc4c4;
  color: #f56c6c;
}

.submission-query-layout {
  display: grid;
  grid-template-columns: minmax(260px, 320px) minmax(0, 1fr);
  gap: 24px;
  align-items: flex-start;
}

.submission-query-form {
  padding-right: 8px;
  border-right: 1px solid #ebeef5;
}

.submission-query-result {
  min-height: 160px;
}

.review-form-inline {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
  align-items: center;
  margin-bottom: 8px;
}

.review-form-inline :deep(.el-form-item) {
  margin-bottom: 0;
}

.review-detail-panel {
  margin-top: 10px;
  padding: 12px 14px;
  background: #ffffff;
  border-radius: 6px;
  border: 1px solid #ebeef5;
}

.review-adjust-table {
  margin-top: 8px;
  background: #ffffff;
}

.review-result-item {
  flex: 1 1 360px;
}

.review-result-item :deep(.el-select) {
  width: 100%;
}

.section-spaced-card {
  margin-top: 28px;
}

.review-detail-panel {
  margin-top: 16px;
  padding: 16px;
  background: #f8f9fb;
  border-radius: 8px;
  border: 1px solid #e2e6f0;
}

.review-detail-alert {
  margin-bottom: 12px;
}

.review-detail-summary {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  font-size: 13px;
  color: #606266;
}

.review-adjust-table {
  margin-top: 8px;
}

.question-title-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.question-title-text {
  font-weight: 600;
  color: #303133;
}

.question-id-tag {
  width: fit-content;
}

.score-pair {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
  font-size: 13px;
}
</style>
