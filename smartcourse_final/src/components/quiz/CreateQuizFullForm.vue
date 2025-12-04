<template>
  <div class="modal-overlay" @click="handleOverlayClick">
    <div class="modal-content" @click.stop>
      <div class="modal-header">
        <h3>创建试卷</h3>
        <button @click="$emit('close')" class="close-btn">&times;</button>
      </div>
      
      <!-- 组卷模式切换 -->
      <div class="mode-tabs">
        <div 
          :class="['mode-tab', { active: quizMode === 'manual' }]"
          @click="quizMode = 'manual'"
        >
          <el-icon><Edit /></el-icon>
          手动选题
        </div>
        <div 
          :class="['mode-tab', { active: quizMode === 'intelligent' }]"
          @click="quizMode = 'intelligent'"
        >
          <el-icon><MagicStick /></el-icon>
          智能组卷
        </div>
      </div>

      <div class="modal-body">
        <!-- 基本信息 -->
        <form class="quiz-form">
          <div class="form-group">
            <label>试卷标题 *</label>
            <input
              v-model="formData.title"
              required
              class="form-control"
              placeholder="请输入试卷标题"
            />
          </div>
          
          <div class="form-row">
            <div class="form-group" style="flex: 1;">
              <label>课程 *</label>
              <el-select
                v-model="formData.courseId"
                filterable
                placeholder="请选择课程"
                style="width: 100%"
                @change="onCourseChange"
              >
                <el-option
                  v-for="c in courseList"
                  :key="c.courseId"
                  :label="c.name"
                  :value="c.courseId"
                />
              </el-select>
            </div>
            
            <div class="form-group" style="width: 150px;">
              <label>考试时长(分钟) *</label>
              <el-input-number
                v-model="formData.duration"
                :min="10"
                :max="300"
                style="width: 100%"
              />
            </div>
          </div>

          <!-- 手动选题模式 -->
          <template v-if="quizMode === 'manual'">
            <div class="form-group">
              <label>选择题目 *</label>
              <el-select
                v-model="selectedQuestionIds"
                multiple
                filterable
                remote
                :remote-method="searchQuestions"
                :loading="loadingQuestions"
                placeholder="搜索并选择题目"
                style="width: 100%"
                @change="onQuestionSelect"
              >
                <el-option v-for="q in questionOptions" :key="q.id" :label="q.stem" :value="q.id">
                  <div style="display: flex; flex-direction: column">
                    <span>{{ q.stem }}</span>
                    <span style="color: #999; font-size: 12px">
                      难度: {{ q.difficulty }} | ID: {{ q.id }}
                    </span>
                  </div>
                </el-option>
              </el-select>
            </div>

            <!-- 已选题目列表 -->
            <div v-if="selectedQuestions.length" class="selected-questions-section">
              <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
                <h4 style="margin: 0;">已选题目 ({{ selectedQuestions.length }}道)</h4>
                <el-button size="small" @click="autoAssignScores">自动分配分数</el-button>
              </div>
              <el-table :data="selectedQuestions" border style="width: 100%">
                <el-table-column label="#" type="index" width="50" />
                <el-table-column label="题干" prop="stem" min-width="200" />
                <el-table-column label="难度" width="80" align="center">
                  <template #default="{ row }">
                    <el-tag :type="getDifficultyColor(row.difficulty)" size="small">
                      {{ row.difficulty }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="分数" width="120">
                  <template #default="{ row }">
                    <el-input-number v-model="row.score" :min="0.5" :max="100" :step="0.5" size="small" />
                  </template>
                </el-table-column>
                <el-table-column label="顺序" width="100">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.orderIndex"
                      :min="1"
                      :max="selectedQuestions.length"
                      size="small"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="100" align="center">
                  <template #default="{ row }">
                    <el-button type="danger" size="small" @click="removeQuestion(row.id)">
                      移除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div style="margin-top: 12px; text-align: right;">
                <span style="font-weight: bold; color: #409eff; font-size: 16px;">
                  总分：{{ totalPoints }} 分
                </span>
              </div>
            </div>
          </template>

          <!-- 智能组卷模式 -->
          <template v-else-if="quizMode === 'intelligent'">
            <div class="intelligent-config">
              <!-- 知识点选择 -->
              <div class="form-group">
                <label>知识点 *</label>
                <el-select
                  v-model="intelligentConfig.knowledgePointIds"
                  multiple
                  filterable
                  placeholder="请选择知识点"
                  style="width: 100%"
                  :disabled="!formData.courseId"
                >
                  <el-option
                    v-for="kp in knowledgePoints"
                    :key="kp.id"
                    :label="kp.name"
                    :value="kp.id"
                  />
                </el-select>
                <span class="form-tip">选择试卷要覆盖的知识点范围</span>
              </div>

              <!-- 题目总数和总分 -->
              <div class="form-row">
                <div class="form-group" style="flex: 1;">
                  <label>题目总数 *</label>
                  <el-input-number
                    v-model="intelligentConfig.totalQuestions"
                    :min="5"
                    :max="100"
                    style="width: 100%"
                  />
                </div>
                <div class="form-group" style="flex: 1;">
                  <label>试卷总分 *</label>
                  <el-input-number
                    v-model="formData.totalScore"
                    :min="10"
                    :max="200"
                    style="width: 100%"
                  />
                </div>
              </div>

              <!-- 题型比例 -->
              <div class="form-group">
                <label>题型比例 (总和应为100%)</label>
                <div class="ratio-inputs">
                  <div class="ratio-item">
                    <span>单选题</span>
                    <el-input-number
                      v-model="typeRatioPercent.single_choice"
                      :min="0"
                      :max="100"
                      size="small"
                      @change="normalizeRatios"
                    />
                    <span>%</span>
                  </div>
                  <div class="ratio-item">
                    <span>多选题</span>
                    <el-input-number
                      v-model="typeRatioPercent.multiple_choice"
                      :min="0"
                      :max="100"
                      size="small"
                      @change="normalizeRatios"
                    />
                    <span>%</span>
                  </div>
                  <div class="ratio-item">
                    <span>填空题</span>
                    <el-input-number
                      v-model="typeRatioPercent.fill_blank"
                      :min="0"
                      :max="100"
                      size="small"
                      @change="normalizeRatios"
                    />
                    <span>%</span>
                  </div>
                  <div class="ratio-item">
                    <span>简答题</span>
                    <el-input-number
                      v-model="typeRatioPercent.essay"
                      :min="0"
                      :max="100"
                      size="small"
                      @change="normalizeRatios"
                    />
                    <span>%</span>
                  </div>
                </div>
                <div class="ratio-total" :class="{ valid: ratioTotal === 100 }">
                  当前总和: {{ ratioTotal }}%
                </div>
              </div>

              <!-- 难度分布 -->
              <div class="form-group">
                <label>难度分布 (总和应为100%)</label>
                <div class="difficulty-sliders">
                  <div class="difficulty-item">
                    <span class="difficulty-label">难度1</span>
                    <el-slider
                      v-model="difficultyLevel1"
                      :min="0"
                      :max="100"
                      :show-tooltip="true"
                    />
                    <span class="difficulty-value">{{ difficultyLevel1 }}%</span>
                  </div>
                  <div class="difficulty-item">
                    <span class="difficulty-label">难度2</span>
                    <el-slider
                      v-model="difficultyLevel2"
                      :min="0"
                      :max="100"
                      :show-tooltip="true"
                    />
                    <span class="difficulty-value">{{ difficultyLevel2 }}%</span>
                  </div>
                  <div class="difficulty-item">
                    <span class="difficulty-label">难度3</span>
                    <el-slider
                      v-model="difficultyLevel3"
                      :min="0"
                      :max="100"
                      :show-tooltip="true"
                    />
                    <span class="difficulty-value">{{ difficultyLevel3 }}%</span>
                  </div>
                  <div class="difficulty-item">
                    <span class="difficulty-label">难度4</span>
                    <el-slider
                      v-model="difficultyLevel4"
                      :min="0"
                      :max="100"
                      :show-tooltip="true"
                    />
                    <span class="difficulty-value">{{ difficultyLevel4 }}%</span>
                  </div>
                  <div class="difficulty-item">
                    <span class="difficulty-label">难度5</span>
                    <el-slider
                      v-model="difficultyLevel5"
                      :min="0"
                      :max="100"
                      :show-tooltip="true"
                    />
                    <span class="difficulty-value">{{ difficultyLevel5 }}%</span>
                  </div>
                </div>
                <div class="ratio-total" :class="{ valid: difficultyTotal === 100 }">
                  当前总和: {{ difficultyTotal }}%
                </div>
              </div>

              <!-- 预览按钮 -->
              <div style="text-align: center; margin-top: 20px;">
                <el-button 
                  type="primary" 
                  :icon="View"
                  @click="previewIntelligentQuiz"
                  :loading="previewing"
                  :disabled="!canPreview"
                >
                  预览组卷结果
                </el-button>
              </div>

              <!-- 预览结果 -->
              <div v-if="previewResult" class="preview-result">
                <h4>
                  <el-icon><View /></el-icon>
                  预览结果
                </h4>
                <div class="preview-stats">
                  <div class="stat-item">
                    <span class="stat-label">题目总数</span>
                    <span class="stat-value">{{ previewResult.totalQuestions }} 道</span>
                  </div>
                  <div class="stat-item">
                    <span class="stat-label">试卷总分</span>
                    <span class="stat-value">{{ previewResult.totalScore }} 分</span>
                  </div>
                  <div class="stat-item">
                    <span class="stat-label">预估时长</span>
                    <span class="stat-value">{{ previewResult.estimatedDuration }} 分钟</span>
                  </div>
                </div>

                <!-- 题型分布 -->
                <div class="distribution-section">
                  <h5>题型分布</h5>
                  <el-table :data="previewResult.questionDistribution" size="small">
                    <el-table-column label="题型" prop="type" width="120">
                      <template #default="{ row }">
                        {{ getTypeLabel(row.type) }}
                      </template>
                    </el-table-column>
                    <el-table-column label="数量" prop="count" width="80" align="center" />
                    <el-table-column label="总分" prop="totalScore" width="80" align="center" />
                    <el-table-column label="平均分" prop="avgScore" width="80" align="center" />
                  </el-table>
                </div>

                <!-- 难度分布 -->
                <div class="distribution-section">
                  <h5>难度分布</h5>
                  <div class="difficulty-chart">
                    <div 
                      v-for="item in previewResult.difficultyDistribution" 
                      :key="item.level"
                      class="difficulty-bar"
                    >
                      <span class="bar-label">难度{{ item.level }}</span>
                      <div class="bar-wrapper">
                        <div 
                          class="bar-fill" 
                          :style="{ width: item.percentage + '%' }"
                        ></div>
                      </div>
                      <span class="bar-value">{{ item.count }}题 ({{ item.percentage }}%)</span>
                    </div>
                  </div>
                </div>

                <!-- 警告信息 -->
                <el-alert
                  v-if="previewResult.warnings && previewResult.warnings.length"
                  type="warning"
                  :closable="false"
                  style="margin-top: 12px;"
                >
                  <template #title>
                    <div v-for="(warning, idx) in previewResult.warnings" :key="idx">
                      {{ warning }}
                    </div>
                  </template>
                </el-alert>
              </div>
            </div>
          </template>
        </form>
      </div>

      <div class="modal-footer">
        <button @click="$emit('close')" class="btn btn-secondary">取消</button>
        <button 
          @click="handleSubmit" 
          class="btn btn-primary"
          :disabled="isSubmitting || (quizMode === 'intelligent' && !previewResult)"
        >
          {{ isSubmitting ? '创建中...' : '创建试卷' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
// @ts-ignore - Element Plus 类型定义问题
import { ElMessage } from 'element-plus'
import { Edit, MagicStick, View } from '@element-plus/icons-vue'
import * as courseService from '../../services/course.service'
import { questionBankService } from '../../services/questionBank.service'
import { quizService } from '../../services/quiz.service'
import { getCoursesByCurrentUser } from '../../services/course.service' // 注意这里的解构导入
import { getTeacherId } from '@/config/teacher' // ✅ 导入getTeacherId
import { knowledgePointService } from '../../services/knowledgePoint.service' // ✅ 导入知识点服务
import type { QuestionResponse } from '../../types/question'
import type { Course } from '../../types/course'
import type { IntelligentQuizPreviewResponse } from '../../types/quiz'

const props = defineProps<{ presetQuestionIds?: number[] }>()
const emit = defineEmits(['close', 'success'])

// 组卷模式
const quizMode = ref<'manual' | 'intelligent'>('manual')

// 基本表单数据
const formData = reactive({
  title: '',
  courseId: null as number | null,
  duration: 90,
  totalScore: 100,
})

// 手动选题相关
const courseList = ref<Course[]>([])
const questionOptions = ref<(QuestionResponse & { stem: string })[]>([])
const selectedQuestionIds = ref<number[]>(props.presetQuestionIds || [])
const selectedQuestions = ref<SelectedQuizQuestion[]>([])
const loadingQuestions = ref(false)
const isSubmitting = ref(false)

interface SelectedQuizQuestion {
  id: number
  stem: string
  score: number
  orderIndex: number
  difficulty: number
}

// 智能组卷相关
const knowledgePoints = ref<any[]>([])
const intelligentConfig = reactive({
  knowledgePointIds: [] as number[],
  totalQuestions: 20,
  typeRatio: {
    single_choice: 0.4,
    multiple_choice: 0.3,
    fill_blank: 0.2,
    essay: 0.1,
  },
  difficultyDistribution: {
    level1: 0.2,
    level2: 0.3,
    level3: 0.3,
    level4: 0.15,
    level5: 0.05,
  },
})

// 百分比形式（便于UI显示）
const typeRatioPercent = reactive({
  single_choice: 40,
  multiple_choice: 30,
  fill_blank: 20,
  essay: 10,
})

const difficultyPercent = reactive({
  level1: 20,
  level2: 30,
  level3: 30,
  level4: 15,
  level5: 5,
})

const previewing = ref(false)
const previewResult = ref<IntelligentQuizPreviewResponse | null>(null)

// 计算属性
const totalPoints = computed(() =>
  selectedQuestions.value.reduce((sum, q) => sum + (Number(q.score) || 0), 0),
)

const ratioTotal = computed(() => {
  return Object.values(typeRatioPercent).reduce((sum, val) => sum + val, 0)
})

const difficultyTotal = computed(() => {
  return Object.values(difficultyPercent).reduce((sum, val) => sum + val, 0)
})

// ✅ 为每个难度级别创建计算属性，用于v-model绑定
const difficultyLevel1 = computed({
  get: () => difficultyPercent.level1,
  set: (val: number) => {
    difficultyPercent.level1 = Math.max(0, Math.min(100, val)) // 限制范围
    // 延迟归一化，避免循环更新
    nextTick(() => normalizeDifficulty())
  }
})

const difficultyLevel2 = computed({
  get: () => difficultyPercent.level2,
  set: (val: number) => {
    difficultyPercent.level2 = Math.max(0, Math.min(100, val))
    nextTick(() => normalizeDifficulty())
  }
})

const difficultyLevel3 = computed({
  get: () => difficultyPercent.level3,
  set: (val: number) => {
    difficultyPercent.level3 = Math.max(0, Math.min(100, val))
    nextTick(() => normalizeDifficulty())
  }
})

const difficultyLevel4 = computed({
  get: () => difficultyPercent.level4,
  set: (val: number) => {
    difficultyPercent.level4 = Math.max(0, Math.min(100, val))
    nextTick(() => normalizeDifficulty())
  }
})

const difficultyLevel5 = computed({
  get: () => difficultyPercent.level5,
  set: (val: number) => {
    difficultyPercent.level5 = Math.max(0, Math.min(100, val))
    nextTick(() => normalizeDifficulty())
  }
})

// ✅ 移除difficultyLevels数组，直接在模板中使用计算属性

const canPreview = computed(() => {
  return (
    formData.courseId &&
    intelligentConfig.knowledgePointIds.length > 0 &&
    intelligentConfig.totalQuestions > 0 &&
    formData.totalScore > 0 &&
    ratioTotal.value === 100 &&
    difficultyTotal.value === 100
  )
})

// 初始化
onMounted(async () => {
  try {
    const res = await getCoursesByCurrentUser() // ✅ 修正调用
    courseList.value = res || []
  } catch {
    courseList.value = []
  }
})

// 课程变化
const onCourseChange = async () => {
  selectedQuestionIds.value = []
  selectedQuestions.value = []
  intelligentConfig.knowledgePointIds = []
  previewResult.value = null
  
  if (formData.courseId) {
    await Promise.all([
      loadAllQuestionsForCourse(),
      loadKnowledgePoints(),
    ])
  }
}

// 加载知识点
const loadKnowledgePoints = async () => {
  if (!formData.courseId) return
  try {
    // ✅ 修复：使用实际的API加载知识点，而不是mock数据
    const res = await knowledgePointService.getKnowledgePointsByCourse(formData.courseId)
    knowledgePoints.value = (res?.data || res || []).map((kp: any) => ({
      id: kp.id,
      name: kp.name || kp.description || `知识点${kp.id}`
    }))
    console.log('[知识点加载]', knowledgePoints.value)
  } catch (e) {
    console.error('加载知识点失败:', e)
    ElMessage.error('加载知识点失败，请重试')
    knowledgePoints.value = []
  }
}

// 加载题目
const loadAllQuestionsForCourse = async () => {
  if (!formData.courseId) return
  loadingQuestions.value = true
  try {
    const res = await questionBankService.getQuestionsByCourse({
      courseId: formData.courseId,
    })
    questionOptions.value = (res || []).map((q) => {
      let stem = ''
      try {
        stem = JSON.parse(q.body).stem || ''
      } catch {
        stem = q.body
      }
      return { ...q, stem }
    })
  } finally {
    loadingQuestions.value = false
  }
}

const searchQuestions = async (keyword: string) => {
  if (!formData.courseId) return
  loadingQuestions.value = true
  try {
    if (!keyword) {
      await loadAllQuestionsForCourse()
      return
    }
    const res = await questionBankService.searchQuestions({
      data: {
        courseId: formData.courseId,
        page: 0,
        size: 100,
      },
    })
    questionOptions.value = (res.content || [])
      .map((q) => {
        let stem = ''
        try {
          stem = JSON.parse(q.body).stem || ''
        } catch {
          stem = q.body
        }
        return { ...q, stem }
      })
      .filter((q) => q.stem.includes(keyword))
  } finally {
    loadingQuestions.value = false
  }
}

const onQuestionSelect = () => {
  selectedQuestions.value = selectedQuestionIds.value.map((id, idx) => {
    const q = questionOptions.value.find((item) => item.id === id)
    const old = selectedQuestions.value.find((item) => item.id === id)
    return {
      id: q?.id || 0,
      stem: q?.stem || '',
      score: old?.score || 10,
      orderIndex: idx + 1,
      difficulty: q?.difficulty || 3,
    }
  })
}

const removeQuestion = (id: number) => {
  selectedQuestionIds.value = selectedQuestionIds.value.filter((qid) => qid !== id)
  selectedQuestions.value = selectedQuestions.value.filter((q) => q.id !== id)
}

watch(selectedQuestionIds, onQuestionSelect)

// 自动分配分数
const autoAssignScores = () => {
  if (selectedQuestions.value.length === 0) return
  const avgScore = Math.floor(100 / selectedQuestions.value.length)
  const remainder = 100 - avgScore * selectedQuestions.value.length
  selectedQuestions.value.forEach((q, idx) => {
    q.score = avgScore + (idx < remainder ? 1 : 0)
  })
  ElMessage.success('已自动分配分数')
}

// 在顶部或其他合适的位置定义 QuestionTypeKey
type QuestionTypeKey = keyof typeof intelligentConfig.typeRatio;

// 题型比例归一化
const normalizeRatios = () => {
  const total = ratioTotal.value
  if (total > 0) {
    // 使用 Object.keys 确保 key 是 QuestionTypeKey 类型
    (Object.keys(typeRatioPercent) as QuestionTypeKey[]).forEach((key) => {
      // 现在 key 是 QuestionTypeKey 类型，可以安全访问
      intelligentConfig.typeRatio[key] = typeRatioPercent[key] / 100
    })
  }
}

// 难度分布归一化
let isNormalizing = false // ✅ 防止循环更新
const normalizeDifficulty = () => {
  if (isNormalizing) return // 如果正在归一化，直接返回
  isNormalizing = true
  
  const total = difficultyTotal.value
  type DifficultyKey = keyof typeof difficultyPercent // 定义难度键类型
  
  // ✅ 修复：如果总和超过100%，自动归一化
  if (total > 100) {
    (Object.keys(difficultyPercent) as DifficultyKey[]).forEach((key) => {
      difficultyPercent[key] = Math.round((difficultyPercent[key] / total) * 100)
    })
  }
  
  // 更新智能组卷配置
  if (difficultyTotal.value > 0) {
    (Object.keys(difficultyPercent) as DifficultyKey[]).forEach((key) => {
      intelligentConfig.difficultyDistribution[key] = difficultyPercent[key] / 100
    })
  }
  
  isNormalizing = false
}

// ✅ 将难度分布从比例转换为数量（后端期望格式）
const convertDifficultyDistribution = (): Record<number, number> => {
  const distribution: Record<number, number> = {}
  const totalQuestions = intelligentConfig.totalQuestions || 0

  type DifficultyKey = keyof typeof intelligentConfig.difficultyDistribution
  const ratios: Array<{ level: number; ratio: number }> = []
  
  // 先收集所有难度级别的比例
  Object.keys(intelligentConfig.difficultyDistribution).forEach((key) => {
    const level = parseInt(key.replace('level', '')) // level1 -> 1
    const ratio = intelligentConfig.difficultyDistribution[key as DifficultyKey]
    if (ratio > 0) {
      ratios.push({ level, ratio })
    }
  })
  
  // ✅ 按比例分配题目数量，确保总和等于总题数
  let remaining = totalQuestions
  ratios.forEach((item, index) => {
    if (index === ratios.length - 1) {
      // 最后一个级别，分配剩余的所有题目
      distribution[item.level] = remaining
    } else {
      const count = Math.round(totalQuestions * item.ratio)
      distribution[item.level] = count
      remaining -= count
    }
  })

  return distribution
}

// ✅ 将题型比例转换为数量（后端期望格式）
const convertTypeRatio = (): Record<string, number> => {
  const typeCountMap: Record<string, number> = {}
  const totalQuestions = intelligentConfig.totalQuestions || 0

  // ✅ 题型名称映射：前端格式 -> 后端枚举格式
  const typeMapping: Record<string, string> = {
    'single_choice': 'SINGLE_CHOICE',
    'multiple_choice': 'MULTI_CHOICE', // ✅ 修复：后端是MULTI_CHOICE，不是MULTIPLE_CHOICE
    'fill_blank': 'FILL_IN_BLANK', // ✅ 修复：后端是FILL_IN_BLANK，不是FILL_BLANK
    'essay': 'SHORT_ANSWER' // ✅ 修复：后端是SHORT_ANSWER，不是ESSAY
  }

  type TypeKey = keyof typeof intelligentConfig.typeRatio
  const typeRatios: Array<{ type: string; ratio: number; backendType: string }> = []
  
  // 先收集所有题型的比例和映射
  Object.keys(intelligentConfig.typeRatio).forEach((type) => {
    const ratio = intelligentConfig.typeRatio[type as TypeKey]
    if (ratio > 0) {
      const backendType = typeMapping[type] || type.toUpperCase()
      typeRatios.push({ type, ratio, backendType })
    }
  })
  
  // ✅ 按比例分配题目数量，确保总和等于总题数
  let remaining = totalQuestions
  typeRatios.forEach((item, index) => {
    if (index === typeRatios.length - 1) {
      // 最后一个题型，分配剩余的所有题目
      typeCountMap[item.backendType] = remaining
    } else {
      const count = Math.round(totalQuestions * item.ratio)
      typeCountMap[item.backendType] = count
      remaining -= count
    }
  })

  return typeCountMap
}

// 预览智能组卷
const previewIntelligentQuiz = async () => {
  if (!canPreview.value) {
    ElMessage.warning('请完善智能组卷配置')
    return
  }
  
  previewing.value = true
  try {
    normalizeRatios()
    normalizeDifficulty()
    
    // ✅ 题型名称映射
    const typeMapping: Record<string, string> = {
      'single_choice': 'SINGLE_CHOICE',
      'multiple_choice': 'MULTI_CHOICE',
      'fill_blank': 'FILL_IN_BLANK',
      'essay': 'SHORT_ANSWER'
    }
    
    // ✅ 构建符合后端期望的预览请求体（QuizAdvancedRequest.AutoGenerateQuizRequest）
    const previewRequest = {
      courseId: formData.courseId!,
      knowledgePointIds: intelligentConfig.knowledgePointIds || [],
      // ✅ 修复：使用映射表转换题型名称
      typeList: intelligentConfig.typeRatio 
        ? Object.keys(intelligentConfig.typeRatio)
            .map(t => typeMapping[t] || t.toUpperCase())
            .filter(t => t)
        : [],
      totalQuestions: intelligentConfig.totalQuestions,
      totalPoints: formData.totalScore,
      quizTitle: formData.title,
      // ✅ 转换后的难度分布（数量格式）：{ 1: 3, 2: 5, ... }
      difficultyDistribution: convertDifficultyDistribution(),
      // ✅ 转换后的题型数量：{ "SINGLE_CHOICE": 8, "MULTI_CHOICE": 6, ... }
      typeCountMap: convertTypeRatio(),
      enableDeduplication: true,
      similarityThreshold: 0.7,
      randomGenerate: false,
    }
    
    console.log('[预览请求]', previewRequest)
    
    const res = await quizService.previewIntelligentQuiz(previewRequest)
    // ✅ 类型转换：后端返回的数据结构可能与类型定义不完全一致
    previewResult.value = res as any
    ElMessage.success('预览生成成功')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || e.response?.data?.error || '预览失败')
    previewResult.value = null
  } finally {
    previewing.value = false
  }
}

// 提交创建
const handleSubmit = async () => {
  if (!formData.title || !formData.courseId) {
    ElMessage.error('请填写完整信息')
    return
  }

  if (quizMode.value === 'manual' && selectedQuestions.value.length === 0) {
    ElMessage.error('请选择题目')
    return
  }

  if (quizMode.value === 'intelligent' && !previewResult.value) {
    ElMessage.error('请先预览智能组卷结果')
    return
  }

  isSubmitting.value = true
  try {
    if (quizMode.value === 'manual') {
      // 手动选题模式
      // ✅ 验证课程ID
      if (!formData.courseId) {
        ElMessage.warning('请选择课程')
        return
      }
      
      // ✅ 修复：先创建试卷（不包含题目）
      console.log('[开始创建试卷]', {
        title: formData.title,
        creatorId: getTeacherId(),
        courseId: formData.courseId,
        totalPoints: totalPoints.value,
      })
      
      const createdQuizResponse = await quizService.createQuiz({
        title: formData.title,
        creatorId: getTeacherId(),
        courseId: formData.courseId,
        totalPoints: totalPoints.value,
      })
      
      console.log('[创建试卷响应]', createdQuizResponse)
      
      // ✅ 修复：正确提取响应数据
      let createdQuiz
      if (createdQuizResponse && createdQuizResponse.data) {
        createdQuiz = createdQuizResponse.data
      } else if (createdQuizResponse && createdQuizResponse.id) {
        createdQuiz = createdQuizResponse
      } else {
        throw new Error('创建试卷失败：响应格式错误，无法获取试卷ID')
      }
      
      // ✅ 验证试卷ID
      if (!createdQuiz || !createdQuiz.id) {
        console.error('[创建试卷失败] 响应数据:', createdQuizResponse)
        throw new Error('创建试卷失败：无法获取试卷ID')
      }
      
      console.log('[创建试卷成功] 试卷ID:', createdQuiz.id)
      
      // ✅ 修复：然后逐个添加题目
      console.log('[开始添加题目] 题目数量:', selectedQuestions.value.length)
      
      for (let i = 0; i < selectedQuestions.value.length; i++) {
        const question = selectedQuestions.value[i]
        try {
          await quizService.addQuestionToQuiz({
            quizId: createdQuiz.id,
            data: {
              questionId: question.id,
              score: question.score || 10, // 默认分数
              orderIndex: question.orderIndex || (i + 1), // 默认顺序
            },
          })
          console.log(`[题目 ${i + 1}/${selectedQuestions.value.length} 添加成功]`, question.id)
        } catch (error: any) {
          console.error(`[题目 ${i + 1} 添加失败]`, question, error)
          const errorMsg = error.message || error.response?.data?.message || '未知错误'
          throw new Error(`添加题目 "${question.body || question.id}" 失败：${errorMsg}`)
        }
      }
      
      console.log('[所有题目添加成功]')
    } else {
      // 智能组卷模式
      normalizeRatios()
      normalizeDifficulty()
      
      // ✅ 构建符合后端期望的请求体（QuizAdvancedRequest.AutoGenerateQuizRequest）
      // ✅ 题型名称映射
      const typeMapping: Record<string, string> = {
        'single_choice': 'SINGLE_CHOICE',
        'multiple_choice': 'MULTI_CHOICE',
        'fill_blank': 'FILL_IN_BLANK',
        'essay': 'SHORT_ANSWER'
      }
      
      const intelligentConfigForBackend = {
        courseId: formData.courseId,
        knowledgePointIds: intelligentConfig.knowledgePointIds || [],
        // ✅ 修复：使用映射表转换题型名称
        typeList: intelligentConfig.typeRatio 
          ? Object.keys(intelligentConfig.typeRatio)
              .map(t => typeMapping[t] || t.toUpperCase())
              .filter(t => t) // 过滤掉无效的题型
          : [],
        totalQuestions: intelligentConfig.totalQuestions,
        totalPoints: formData.totalScore,
        quizTitle: formData.title,
        // ✅ 转换后的难度分布（数量格式）：{ 1: 3, 2: 5, ... }
        difficultyDistribution: convertDifficultyDistribution(),
        // ✅ 转换后的题型数量：{ "SINGLE_CHOICE": 8, "MULTI_CHOICE": 6, ... }
        typeCountMap: convertTypeRatio(),
        // 可选参数
        enableDeduplication: true,
        similarityThreshold: 0.7,
        randomGenerate: false,
      }
      
      // ✅ 验证数据：确保题型数量总和等于总题数
      const typeCountMap = convertTypeRatio()
      const difficultyDist = convertDifficultyDistribution()
      const typeCountSum = Object.values(typeCountMap).reduce((sum, count) => sum + count, 0)
      const difficultySum = Object.values(difficultyDist).reduce((sum, count) => sum + count, 0)
      
      console.log('[智能组卷请求]', intelligentConfigForBackend)
      console.log('[数据验证]', {
        totalQuestions: intelligentConfig.totalQuestions,
        typeCountSum,
        difficultySum,
        typeCountMap,
        difficultyDistribution: difficultyDist
      })
      
      // ✅ 如果题型数量总和与总题数不匹配，使用题型数量总和
      if (typeCountSum > 0 && typeCountSum !== intelligentConfig.totalQuestions) {
        console.warn(`题型数量总和(${typeCountSum})与总题数(${intelligentConfig.totalQuestions})不匹配，使用题型数量总和`)
        intelligentConfigForBackend.totalQuestions = typeCountSum
      }
      
      // ✅ 如果难度分布总和与总题数不匹配，使用难度分布总和
      if (difficultySum > 0 && difficultySum !== intelligentConfig.totalQuestions) {
        console.warn(`难度分布总和(${difficultySum})与总题数(${intelligentConfig.totalQuestions})不匹配，使用难度分布总和`)
        intelligentConfigForBackend.totalQuestions = difficultySum
      }

      await quizService.generateIntelligentQuiz(intelligentConfigForBackend)
    }
    
    ElMessage.success('试卷创建成功')
    // ✅ 修复：延迟关闭和触发success事件，确保后端数据已保存
    await new Promise(resolve => setTimeout(resolve, 500))
    emit('success')
    emit('close')
  } catch (error: any) {
    console.error('创建试卷失败:', error)
    // ✅ 改进：显示更详细的错误信息
    const errorMessage = error.message || error.response?.data?.message || error.response?.data?.error || '创建失败'
    ElMessage.error(`创建失败: ${errorMessage}`)
    // ✅ 在控制台输出完整错误信息以便调试
    if (error.response?.data) {
      console.error('后端错误详情:', error.response.data)
    }
  } finally {
    isSubmitting.value = false
  }
}

const handleOverlayClick = () => {
  emit('close')
}

// 辅助函数，用于安全地访问 difficultyPercent
const getDifficultyLevelPercent = (level: number): number => {
    const key = `level${level}` as keyof typeof difficultyPercent
    return difficultyPercent[key]
}

// 辅助函数，用于设置 difficultyPercent
const setDifficultyLevelPercent = (level: number, value: number) => {
    const key = `level${level}` as keyof typeof difficultyPercent
    difficultyPercent[key] = value
}

// 辅助函数
const getDifficultyColor = (difficulty: number) => {
  const colors = ['', 'success', 'info', 'warning', 'danger']
  return colors[difficulty] || 'info'
}

const getTypeLabel = (type: string) => {
  const labels: Record<string, string> = {
    single_choice: '单选题',
    multiple_choice: '多选题',
    fill_blank: '填空题',
    essay: '简答题',
  }
  return labels[type] || type
}
</script>

<style scoped>
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 8px;
  width: 95%;
  max-width: 1000px;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #e8e8e8;
}

.modal-header h3 {
  margin: 0;
  color: #333;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #999;
}

.mode-tabs {
  display: flex;
  border-bottom: 1px solid #e8e8e8;
}

.mode-tab {
  flex: 1;
  padding: 12px;
  text-align: center;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.mode-tab:hover {
  background: #f5f7fa;
}

.mode-tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: 500;
}

.modal-body {
  padding: 20px;
  overflow-y: auto;
  flex: 1;
}

.quiz-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-group label {
  font-weight: 500;
  color: #333;
}

.form-control {
  padding: 8px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  font-size: 14px;
}

.form-control:focus {
  outline: none;
  border-color: #409eff;
}

.form-tip {
  font-size: 12px;
  color: #909399;
}

.selected-questions-section {
  margin-top: 8px;
}

.ratio-inputs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.ratio-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ratio-item span:first-child {
  min-width: 60px;
}

.ratio-total {
  margin-top: 8px;
  text-align: right;
  font-weight: 500;
  color: #f56c6c;
}

.ratio-total.valid {
  color: #67c23a;
}

.difficulty-sliders {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.difficulty-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.difficulty-label {
  min-width: 60px;
  font-size: 14px;
}

.difficulty-value {
  min-width: 50px;
  text-align: right;
  font-size: 14px;
}

.preview-result {
  margin-top: 24px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  border: 1px solid #dcdfe6;
}

.preview-result h4 {
  margin: 0 0 16px 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #409eff;
}

.preview-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.stat-item {
  background: white;
  padding: 12px;
  border-radius: 4px;
  text-align: center;
}

.stat-label {
  display: block;
  font-size: 13px;
  color: #909399;
  margin-bottom: 4px;
}

.stat-value {
  display: block;
  font-size: 18px;
  font-weight: bold;
  color: #409eff;
}

.distribution-section {
  margin-top: 16px;
}

.distribution-section h5 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #606266;
}

.difficulty-chart {
  background: white;
  padding: 12px;
  border-radius: 4px;
}

.difficulty-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.difficulty-bar:last-child {
  margin-bottom: 0;
}

.bar-label {
  min-width: 60px;
  font-size: 13px;
  color: #606266;
}

.bar-wrapper {
  flex: 1;
  height: 20px;
  background: #e4e7ed;
  border-radius: 10px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #409eff, #66b1ff);
  border-radius: 10px;
  transition: width 0.3s;
}

.bar-value {
  min-width: 100px;
  text-align: right;
  font-size: 13px;
  color: #606266;
}

.modal-footer {
  padding: 12px 20px;
  border-top: 1px solid #e8e8e8;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.btn-secondary {
  background: #f5f7fa;
  color: #606266;
}

.btn-secondary:hover {
  background: #e4e7ed;
}

.btn-primary {
  background: #409eff;
  color: white;
}

.btn-primary:hover {
  background: #66b1ff;
}

.btn-primary:disabled {
  background: #a0cfff;
  cursor: not-allowed;
}
</style>