<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading, MagicStick, Check, Close } from '@element-plus/icons-vue'

const props = defineProps<{ 
  visible: boolean
  taskId?: number 
}>()
const emit = defineEmits(['close', 'refresh'])

// 数据状态
const ungradedList = ref<any[]>([])
const loading = ref(false)
const gradeDialogVisible = ref(false)
const currentItem = ref<any>(null)
const gradeScore = ref(0)
const gradeFeedback = ref('')
const gradeLoading = ref(false)

// 新增：AI批改相关状态
const aiGrading = ref(false)
const aiGradingProgress = ref(0)
const selectedRows = ref<any[]>([])
const showAIResult = ref(false)
const aiGradeResult = ref<any>(null)

// 新增：批改模式
const gradeMode = ref<'manual' | 'ai'>('manual')

// 计算属性
const hasSelected = computed(() => selectedRows.value.length > 0)
const allSelected = computed(() => 
  ungradedList.value.length > 0 && 
  selectedRows.value.length === ungradedList.value.length
)

// 监听弹窗显示
watch(() => props.visible, (val) => {
  if (val) {
    fetchUngradedList()
    selectedRows.value = []
  }
})

// 获取未批改列表
async function fetchUngradedList() {
  loading.value = true
  try {
    console.log('[批改简答题弹窗] 当前taskId:', props.taskId)
    const res = await axios.get(`/api/correct/quiz/ungraded-short-answers/${props.taskId || 0}`)
    console.log('[批改简答题弹窗] 后端返回的未批改简答题:', res.data)
    ungradedList.value = res.data || []
  } catch (e) {
    ElMessage.error('获取未批改简答题失败')
    ungradedList.value = []
  } finally {
    loading.value = false
  }
}

// 打开批改对话框（手动模式）
function openGradeDialog(row: any) {
  currentItem.value = row
  gradeScore.value = 0
  gradeFeedback.value = ''
  gradeMode.value = 'manual'
  showAIResult.value = false
  gradeDialogVisible.value = true
}

// 新增：AI智能批改单个题目
async function openAIGradeDialog(row: any) {
  currentItem.value = row
  gradeMode.value = 'ai'
  gradeDialogVisible.value = true
  
  // 调用AI批改
  await performAIGrade(row)
}

// 新增：执行AI批改
async function performAIGrade(item: any) {
  aiGrading.value = true
  showAIResult.value = false
  try {
    const res = await axios.post('/api/course-task/submission/ai-grade', {
      submissionId: item.submissionId,
      questionId: item.questionId,
      questionContent: getStem(item),
      standardAnswer: getAnswer(item),
      studentAnswer: getStudentAnswer(item),
      maxScore: getMaxScore(item)
    })
    
    aiGradeResult.value = res.data
    showAIResult.value = true
    
    // 自动填充AI建议的分数和评语
    gradeScore.value = aiGradeResult.value.suggestedScore || 0
    gradeFeedback.value = aiGradeResult.value.feedback || ''
    
    ElMessage.success('AI批改完成')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || 'AI批改失败')
    showAIResult.value = false
  } finally {
    aiGrading.value = false
  }
}

// 新增：批量AI批改
async function batchAIGrade() {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先选择要批改的题目')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确定要对选中的 ${selectedRows.value.length} 道题目进行AI智能批改吗？`,
      '批量AI批改',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
  } catch {
    return
  }
  
  aiGrading.value = true
  aiGradingProgress.value = 0
  
  const total = selectedRows.value.length
  let success = 0
  let failed = 0
  
  for (let i = 0; i < selectedRows.value.length; i++) {
    const item = selectedRows.value[i]
    try {
      await axios.post('/api/course-task/submission/ai-grade-and-submit', {
        submissionId: item.submissionId,
        questionId: item.questionId,
        questionContent: getStem(item),
        standardAnswer: getAnswer(item),
        studentAnswer: getStudentAnswer(item),
        maxScore: getMaxScore(item)
      })
      success++
    } catch (e) {
      console.error('批改失败:', item, e)
      failed++
    }
    
    aiGradingProgress.value = Math.round(((i + 1) / total) * 100)
  }
  
  aiGrading.value = false
  aiGradingProgress.value = 0
  
  ElMessage({
    type: success > 0 ? 'success' : 'warning',
    message: `批改完成！成功: ${success}, 失败: ${failed}`,
    duration: 3000
  })
  
  // 刷新列表
  fetchUngradedList()
  emit('refresh')
}

// 提交批改
async function submitGrade() {
  if (!currentItem.value) return
  
  if (gradeScore.value < 0 || gradeScore.value > getMaxScore(currentItem.value)) {
    ElMessage.warning(`分数应在 0 到 ${getMaxScore(currentItem.value)} 之间`)
    return
  }
  
  gradeLoading.value = true
  try {
    await axios.post('/api/correct/quiz/grade-short-answer', {
      submissionId: currentItem.value.submissionId,
      questionId: currentItem.value.questionId,
      score: gradeScore.value,
      feedback: gradeFeedback.value,
      gradedBy: gradeMode.value // 标记批改方式
    })
    ElMessage.success('批改成功')
    gradeDialogVisible.value = false
    fetchUngradedList()
    emit('refresh')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || '批改失败')
  } finally {
    gradeLoading.value = false
  }
}

// 新增：选择/取消选择
function handleSelectionChange(selection: any[]) {
  selectedRows.value = selection
}

// 新增：全选/取消全选
function toggleSelectAll() {
  if (allSelected.value) {
    selectedRows.value = []
  } else {
    selectedRows.value = [...ungradedList.value]
  }
}

// 辅助函数：获取题干
function getStem(questionData: any) {
  try {
    const content = questionData.questionContent || questionData.questionTitle || questionData
    const obj = typeof content === 'string' ? JSON.parse(content) : content
    return obj.stem || obj.content || content
  } catch {
    return questionData.questionContent || questionData.questionTitle || '题目内容解析失败'
  }
}

// 辅助函数：获取标准答案
function getAnswer(questionData: any) {
  try {
    const content = questionData.questionContent || questionData.questionTitle || questionData
    const obj = typeof content === 'string' ? JSON.parse(content) : content
    return obj.answer || obj.correctAnswer || ''
  } catch {
    return ''
  }
}

// 辅助函数：获取学生答案
function getStudentAnswer(row: any) {
  return row.studentAnswer || row.answer || '无答案'
}

// 辅助函数：获取最大分数
function getMaxScore(row: any) {
  return row.maxScore || row.score || 10
}
</script>

<template>
  <el-dialog 
    :model-value="visible" 
    title="批改简答题" 
    width="900px" 
    @close="$emit('close')"
  >
    <!-- 加载状态 -->
    <div v-if="loading" style="text-align:center;padding:40px 0;">
      <el-icon class="is-loading"><Loading /></el-icon>
      <div style="margin-top:10px;">加载中...</div>
    </div>
    
    <!-- 主内容 -->
    <div v-else>
      <!-- 批量操作工具栏 -->
      <div style="margin-bottom:16px;display:flex;justify-content:space-between;align-items:center;">
        <div>
          <el-checkbox 
            :model-value="allSelected" 
            @change="toggleSelectAll"
            style="margin-right:12px;"
          >
            全选
          </el-checkbox>
          <span style="color:#606266;font-size:14px;">
            已选择 {{ selectedRows.length }} / {{ ungradedList.length }} 道题目
          </span>
        </div>
        <div>
          <el-button 
            type="primary" 
            :icon="MagicStick"
            :disabled="!hasSelected"
            :loading="aiGrading"
            @click="batchAIGrade"
          >
            批量AI批改
          </el-button>
        </div>
      </div>
      
      <!-- AI批改进度条 -->
      <div v-if="aiGrading" style="margin-bottom:16px;">
        <el-progress 
          :percentage="aiGradingProgress" 
          :status="aiGradingProgress === 100 ? 'success' : undefined"
        >
          <span>正在批改 {{ aiGradingProgress }}%</span>
        </el-progress>
      </div>
      
      <!-- 题目列表 -->
      <el-table 
        :data="ungradedList" 
        style="width:100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        
        <el-table-column prop="studentName" label="学生" width="100" />
        
        <el-table-column label="题目" min-width="200">
          <template #default="{ row }">
            <div style="max-height:60px;overflow:hidden;text-overflow:ellipsis;">
              {{ getStem(row) }}
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="学生答案" min-width="180">
          <template #default="{ row }">
            <div style="max-height:60px;overflow:hidden;text-overflow:ellipsis;">
              {{ getStudentAnswer(row) }}
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="满分" width="80" align="center">
          <template #default="{ row }">
            {{ getMaxScore(row) }}
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="180" align="center">
          <template #default="{ row }">
            <el-button 
              size="small" 
              type="primary" 
              @click="openGradeDialog(row)"
            >
              手动批改
            </el-button>
            <el-button 
              size="small" 
              type="success"
              :icon="MagicStick"
              @click="openAIGradeDialog(row)"
            >
              AI批改
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 空状态 -->
      <div 
        v-if="ungradedList.length === 0" 
        style="text-align:center;padding:30px;color:#909399;"
      >
        <el-icon :size="48" style="margin-bottom:12px;"><Check /></el-icon>
        <div>暂无待批改简答题</div>
      </div>
    </div>
    
    <!-- 批改对话框 -->
    <el-dialog 
      v-model="gradeDialogVisible" 
      :title="gradeMode === 'ai' ? 'AI智能批改' : '手动批改简答题'"
      width="600px" 
      append-to-body
    >
      <div v-if="currentItem">
        <!-- AI批改加载状态 -->
        <div v-if="aiGrading" style="text-align:center;padding:40px 0;">
          <el-icon class="is-loading" :size="32"><Loading /></el-icon>
          <div style="margin-top:16px;color:#606266;">AI正在分析答案，请稍候...</div>
        </div>
        
        <!-- 批改内容 -->
        <div v-else>
          <!-- 题目信息 -->
          <div style="background:#f5f7fa;padding:12px;border-radius:4px;margin-bottom:16px;">
            <div style="margin-bottom:8px;">
              <b>题目：</b>
              <span>{{ getStem(currentItem) }}</span>
            </div>
            <div style="margin-bottom:8px;">
              <b>标准答案：</b>
              <span style="color:#67c23a;">{{ getAnswer(currentItem) }}</span>
            </div>
            <div>
              <b>学生答案：</b>
              <span>{{ getStudentAnswer(currentItem) }}</span>
            </div>
          </div>
          
          <!-- AI批改结果 -->
          <div 
            v-if="showAIResult && aiGradeResult" 
            style="background:#e1f3d8;padding:12px;border-radius:4px;margin-bottom:16px;border-left:3px solid #67c23a;"
          >
            <div style="font-weight:bold;margin-bottom:8px;color:#67c23a;">
              <el-icon><MagicStick /></el-icon> AI分析结果
            </div>
            <div style="margin-bottom:8px;">
              <b>建议得分：</b>
              <span style="color:#409eff;font-size:18px;font-weight:bold;">
                {{ aiGradeResult.suggestedScore }}
              </span> / {{ getMaxScore(currentItem) }}
            </div>
            <div style="margin-bottom:8px;">
              <b>置信度：</b>
              <el-progress 
                :percentage="Math.round(aiGradeResult.confidence * 100)" 
                :color="aiGradeResult.confidence > 0.8 ? '#67c23a' : '#e6a23c'"
                style="width:200px;display:inline-block;margin-left:8px;"
              />
            </div>
            <div>
              <b>AI评语：</b>
              <div style="color:#606266;margin-top:4px;line-height:1.6;">
                {{ aiGradeResult.feedback }}
              </div>
            </div>
          </div>
          
          <!-- 批改表单 -->
          <el-form label-width="80px">
            <el-form-item label="得分">
              <el-input-number 
                v-model="gradeScore" 
                :min="0" 
                :max="getMaxScore(currentItem)"
                :step="0.5"
              />
              <span style="margin-left:8px;color:#909399;">
                / {{ getMaxScore(currentItem) }}
              </span>
            </el-form-item>
            
            <el-form-item label="评语">
              <el-input 
                v-model="gradeFeedback" 
                type="textarea" 
                :autosize="{ minRows: 3, maxRows: 6 }"
                placeholder="请输入批改评语..."
              />
            </el-form-item>
            
            <!-- AI建议提示 -->
            <el-alert
              v-if="gradeMode === 'ai' && showAIResult"
              title="您可以直接使用AI的建议，也可以根据实际情况调整分数和评语"
              type="info"
              :closable="false"
              show-icon
            />
          </el-form>
        </div>
      </div>
      
      <template #footer>
        <el-button @click="gradeDialogVisible = false">取消</el-button>
        <el-button 
          v-if="gradeMode === 'ai' && !showAIResult"
          type="primary" 
          :loading="aiGrading"
          @click="performAIGrade(currentItem)"
        >
          重新AI批改
        </el-button>
        <el-button 
          type="primary" 
          @click="submitGrade" 
          :loading="gradeLoading"
          :disabled="aiGrading"
        >
          提交批改
        </el-button>
      </template>
    </el-dialog>
    
    <template #footer>
      <el-button @click="$emit('close')">关闭</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.is-loading {
  animation: rotating 2s linear infinite;
}

@keyframes rotating {
  0% {
    transform: rotate(0deg);
  }
  100% {
    transform: rotate(360deg);
  }
}
</style>