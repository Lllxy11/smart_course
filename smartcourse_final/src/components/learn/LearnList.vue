<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useLearnStore } from '@/stores/learn'
import { useAuthStore } from '@/stores/auth'

// 组件导入
import VideoRecommendationList from '@/components/video/VideoRecommendationList.vue'
import DocumentRecommendationList from '@/components/DocumentRecommendationList.vue'
import KnowledgePointRadar from '@/components/grade/KnowledgePointRadar.vue'

// 服务导入
import { gradeAnalysisService } from '@/services/gradeAnalysis.service'
import type { PersonalAnalysisResponse } from '@/types/grade'

const router = useRouter()
const authStore = useAuthStore()
const learnStore = useLearnStore()
const { user } = storeToRefs(authStore)
const { loading, error, courses } = storeToRefs(learnStore)

// 状态控制
const showRecommendations = ref(false)
const showAnalysis = ref(false)
const studentId = computed(() => user.value?.studentId)

// --- 成绩分析相关状态 ---
const activeTab = ref<'knowledge' | 'personal'>('knowledge')
const loadingPersonalAnalysis = ref(false)
const personalAnalysisData = ref<PersonalAnalysisResponse | null>(null)
const personalAnalysisError = ref<string | null>(null)

// 初始化加载
onMounted(async () => {
  if (user.value?.role === 'student' && user.value.studentId) {
    // 1. 加载课程列表
    await learnStore.getCurrntCourse(user.value.studentId)
    
    // 2. 如果有课程，显示分析和推荐模块
    if (courses.value && courses.value.length > 0) {
      showRecommendations.value = true
      showAnalysis.value = true
      
      // 3. 预加载：如果在个人分析Tab，则加载数据
      if (activeTab.value === 'personal') {
        loadPersonalAnalysis()
      }
    }
  }
})

// 监听 Tab 切换
watch(activeTab, (newTab) => {
  if (newTab === 'personal') {
    loadPersonalAnalysis()
  }
})

// --- 方法：跳转课程详情 ---
const viewCourseDetail = (courseId: number) => {
  router.push(`/learn/${courseId}`)
}

// --- 方法：加载个人分析数据 ---
const loadPersonalAnalysis = async () => {
  if (!studentId.value) return
  if (personalAnalysisData.value) return // 已有数据不重复加载
  
  loadingPersonalAnalysis.value = true
  personalAnalysisError.value = null
  
  try {
    // 调用对应后端 /api/student/analysis/personal 的方法
    const data = await gradeAnalysisService.getPersonalOverallAnalysis(studentId.value)
    personalAnalysisData.value = data
  } catch (err: any) {
    console.error('个人分析加载失败:', err)
    personalAnalysisError.value = '获取分析数据失败，请稍后重试'
  } finally {
    loadingPersonalAnalysis.value = false
  }
}

// --- 方法：雷达图回调 ---
const handleRadarLoaded = (data: any) => {
  console.log('雷达图组件数据就绪')
}
const handleRadarError = (err: any) => {
  console.error('雷达图加载异常', err)
}
</script>

<template>
  <div class="learn-container">
    
    <!-- 第一部分：课程列表 -->
    <div class="course-list-container">
      <div v-if="loading" class="loading-state">
        <div class="spinner"></div>
        <p>课程加载中...</p>
      </div>

      <div v-else-if="error" class="error-state">
        <span class="error-icon">⚠️</span>
        <p>{{ error }}</p>
      </div>

      <div v-else-if="!courses || courses.length === 0" class="empty-state">
        <p>暂无课程数据</p>
      </div>

      <div v-else class="course-list">
        <h2 class="section-title">我的课程</h2>
        <div class="course-grid">
          <div
            v-for="course in courses"
            :key="course.code"
            class="course-card"
            @click="viewCourseDetail(course.courseId)"
          >
            <div class="course-code">{{ course.code }}</div>
            <div class="course-name">{{ course.courseName }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 第二部分：学情分析 (新增整合) -->
    <div v-if="showAnalysis && !loading && !error" class="analysis-section-container">
      <h2 class="section-title">学情分析</h2>
      
      <div class="analysis-box">
        <!-- Tab 导航 -->
        <div class="analysis-tabs">
          <button 
            :class="['tab-btn', { active: activeTab === 'knowledge' }]" 
            @click="activeTab = 'knowledge'"
          >
            🧠 知识点掌握 (全课程)
          </button>
          <button 
            :class="['tab-btn', { active: activeTab === 'personal' }]" 
            @click="activeTab = 'personal'"
          >
            👤 个人综合分析
          </button>
        </div>

        <!-- Tab 内容区 -->
        <div class="tab-content">
          
          <!-- Tab A: 知识点分析 (雷达图) -->
          <div v-show="activeTab === 'knowledge'" class="knowledge-tab">
            <!-- 注意：KnowledgePointRadar 组件内部需要调用 getAllCoursesKnowledgePointRadar 方法 -->
            <!-- 我们传递 studentId，组件内部处理数据获取 -->
            <div class="radar-container">
              <KnowledgePointRadar
                v-if="studentId"
                :studentId="studentId"
                @dataLoaded="handleRadarLoaded"
                @error="handleRadarError"
              />
            </div>
          </div>

          <!-- Tab B: 个人综合分析 -->
          <div v-show="activeTab === 'personal'" class="personal-tab">
            
            <!-- Loading -->
            <div v-if="loadingPersonalAnalysis" class="loading-sub-state">
              <div class="spinner small"></div>
              <p>正在分析您的学习数据...</p>
            </div>

            <!-- Error -->
            <div v-else-if="personalAnalysisError" class="error-sub-state">
              <p>⚠️ {{ personalAnalysisError }}</p>
              <button @click="loadPersonalAnalysis" class="retry-btn">重试</button>
            </div>

            <!-- Data Display -->
            <div v-else-if="personalAnalysisData" class="personal-analysis-content">
              
              <!-- 1. 整体评价 -->
              <div class="analysis-card evaluation-card">
                <h3>🎯 整体评价</h3>
                <div class="evaluation-text">
                  <p>{{ personalAnalysisData.overallEvaluation || '暂无评价信息' }}</p>
                </div>
              </div>

              <!-- 2. 学科表现 -->
              <div class="analysis-card" v-if="personalAnalysisData.subjectPerformances?.length">
                <h3>📚 学科表现</h3>
                <div class="subject-grid">
                  <div 
                    v-for="(subject, idx) in personalAnalysisData.subjectPerformances" 
                    :key="idx" 
                    class="subject-item"
                  >
                    <div class="subject-header">
                      <span class="subject-name">{{ subject.courseName }}</span>
                      <span :class="['subject-tag', `level-${subject.level}`]">{{ subject.level }}</span>
                    </div>
                    <div class="subject-score">{{ subject.score.toFixed(1) }}分</div>
                    <div class="improvement-rate">
                      <span v-if="subject.improvementRate > 0" class="up">↑ {{ subject.improvementRate.toFixed(1) }}%</span>
                      <span v-else-if="subject.improvementRate < 0" class="down">↓ {{ Math.abs(subject.improvementRate).toFixed(1) }}%</span>
                      <span v-else class="flat">→ 持平</span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 3. AI 建议 -->
              <div class="analysis-card" v-if="personalAnalysisData.learningSuggestions?.length">
                <h3>🤖 AI 学习建议</h3>
                <div class="suggestion-grid">
                  <div v-for="(suggestion, idx) in personalAnalysisData.learningSuggestions" :key="idx" class="suggestion-box">
                    <div class="suggestion-icon">💡</div>
                    <div class="suggestion-text">{{ suggestion }}</div>
                  </div>
                </div>
              </div>

              <!-- 4. 详细分析 (如果有) -->
              <div class="analysis-card" v-if="personalAnalysisData.analysisText?.length">
                <h3>📋 详细报告</h3>
                <div class="analysis-text-list">
                  <div v-for="(text, idx) in personalAnalysisData.analysisText" :key="idx" class="analysis-text-item">
                    {{ text }}
                  </div>
                </div>
              </div>

            </div>
            
            <!-- Empty -->
            <div v-else class="empty-sub-state">
              <p>暂无分析数据</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 第三部分：推荐内容 -->
    <div
      v-if="showRecommendations && !loading && !error"
      class="recommendations-section"
    >
      <h2 class="section-title">为您推荐</h2>
      <VideoRecommendationList recommendation-type="personalized" />
      <VideoRecommendationList recommendation-type="replay" />
      <DocumentRecommendationList />
    </div>
  </div>
</template>

<style scoped>
.learn-container {
  display: flex;
  flex-direction: column;
  gap: 40px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
}

.section-title {
  font-size: 1.5rem;
  margin-bottom: 20px;
  color: #2c3e50;
  font-weight: 600;
  border-left: 5px solid #3498db;
  padding-left: 12px;
}

/* --- 1. 课程列表样式 --- */
.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.course-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 1px solid #f0f0f0;
}

.course-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 20px rgba(52, 152, 219, 0.15);
  border-color: #3498db;
}

.course-code {
  font-size: 0.9rem;
  font-weight: 700;
  color: #3498db;
  margin-bottom: 8px;
  background: #e8f6ff;
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
}

.course-name {
  font-size: 1.1rem;
  color: #333;
  font-weight: 500;
}

/* --- 2. 分析模块样式 --- */
.analysis-box {
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.05);
  padding: 24px;
  border: 1px solid #f0f0f0;
}

.analysis-tabs {
  display: flex;
  gap: 30px;
  border-bottom: 1px solid #eee;
  margin-bottom: 24px;
}

.tab-btn {
  background: none;
  border: none;
  padding: 12px 4px;
  font-size: 16px;
  color: #666;
  cursor: pointer;
  font-weight: 500;
  position: relative;
  transition: color 0.3s;
}

.tab-btn.active {
  color: #3498db;
  font-weight: 600;
}

.tab-btn.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 2px;
  background-color: #3498db;
}

/* 雷达图 */
.radar-container {
  min-height: 400px;
  display: flex;
  justify-content: center;
  align-items: center;
}

/* 个人分析内容 */
.personal-analysis-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.analysis-card h3 {
  font-size: 1.1rem;
  margin: 0 0 16px 0;
  color: #444;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 整体评价 */
.evaluation-text {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 20px;
  border-radius: 10px;
  line-height: 1.6;
  box-shadow: 0 4px 10px rgba(118, 75, 162, 0.2);
}

/* 学科表现 */
.subject-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.subject-item {
  background: #f9fafb;
  border-radius: 8px;
  padding: 16px;
  border: 1px solid #eaeaea;
  transition: transform 0.2s;
}

.subject-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(0,0,0,0.05);
}

.subject-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.subject-name { font-weight: 600; color: #333; }

.subject-tag {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}

.level-优秀 { background: #e1f8e9; color: #2e7d32; }
.level-良好 { background: #e3f2fd; color: #1565c0; }
.level-中等 { background: #fff8e1; color: #f57f17; }
.level-及格 { background: #ffebee; color: #c62828; }
.level-不及格 { background: #ffebee; color: #c62828; }

.subject-score {
  font-size: 22px;
  font-weight: 700;
  color: #3498db;
  margin-bottom: 4px;
}

.improvement-rate { font-size: 13px; }
.up { color: #2e7d32; }
.down { color: #c62828; }
.flat { color: #757575; }

/* AI 建议 */
.suggestion-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}

.suggestion-box {
  display: flex;
  gap: 12px;
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  padding: 16px;
  border-radius: 8px;
}

.suggestion-icon { font-size: 20px; }
.suggestion-text { color: #0c4a6e; font-size: 14px; line-height: 1.5; }

/* 详细报告 */
.analysis-text-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.analysis-text-item {
  padding: 12px 16px;
  background: #f8f9fa;
  border-left: 4px solid #409eff;
  border-radius: 0 8px 8px 0;
  color: #555;
  font-size: 14px;
  line-height: 1.6;
}

/* Loading & States */
.loading-state, .empty-state, .error-state {
  text-align: center;
  padding: 40px;
  color: #666;
}

.loading-sub-state, .error-sub-state {
  text-align: center;
  padding: 40px;
  color: #888;
}

.spinner {
  border: 4px solid #f3f3f3;
  border-top: 4px solid #3498db;
  border-radius: 50%;
  width: 40px;
  height: 40px;
  animation: spin 1s linear infinite;
  margin: 0 auto 15px;
}
.spinner.small { width: 30px; height: 30px; }

@keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }

.retry-btn {
  margin-top: 10px;
  padding: 6px 16px;
  background: #3498db;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

@media (max-width: 768px) {
  .analysis-tabs { overflow-x: auto; }
  .suggestion-grid, .subject-grid { grid-template-columns: 1fr; }
}
</style>