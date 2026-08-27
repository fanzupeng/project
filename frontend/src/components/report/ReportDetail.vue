<template>
  <div class="report-detail" v-loading="loading">
    <template v-if="report">
      <div class="report-header">
        <h3>前置问诊报告</h3>
        <div class="header-right">
          <el-tag size="small" class="code">{{ report.sessionCode }}</el-tag>
          <el-tag :type="statusTag.type" size="small">{{ statusTag.text }}</el-tag>
        </div>
      </div>

      <!-- 报告生成中 -->
      <div v-if="report.reportStatus === 1" class="processing">
        <el-result icon="info" title="报告生成中" sub-title="AI 正在分析您的症状，请稍候…">
          <template #extra>
            <el-button type="primary" @click="$emit('refresh')">刷新状态</el-button>
          </template>
        </el-result>
      </div>

      <!-- 报告生成失败 -->
      <el-result v-else-if="report.reportStatus === 3" icon="error" title="报告生成失败" sub-title="请稍后重试">
        <template #extra>
          <el-button type="primary" @click="$emit('regenerate')">重新生成</el-button>
        </template>
      </el-result>

      <!-- 报告 / 会话内容 -->
      <template v-else>
        <el-descriptions :column="3" border class="summary">
          <el-descriptions-item label="风险等级">
            <el-tag :type="riskTag.type">{{ report.riskLevel || '待评估' }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="建议就诊科室">
            {{ report.deptName || '综合门诊' }}
          </el-descriptions-item>
          <el-descriptions-item label="主诉">
            {{ report.symptomDesc || '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="开始时间">
            {{ formatDateTime(report.startTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="结束时间">
            {{ formatDateTime(report.endTime) || '—' }}
          </el-descriptions-item>
        </el-descriptions>

        <!-- AI 报告 -->
        <div v-if="report.summary" class="report-content">
          <h4>AI 分析结论</h4>
          <div class="markdown-body" v-html="renderMarkdown(report.summary)"></div>
        </div>

        <!-- 对话留痕 -->
        <div v-if="report.messages && report.messages.length" class="transcript">
          <h4>问诊对话记录（{{ report.messages.length }} 条）</h4>
          <MessageBubble
            v-for="(m, i) in report.messages"
            :key="i"
            :message="{ role: m.role, content: m.content, time: '', streaming: false }"
          />
        </div>

        <el-alert
          title="本报告由 AI 生成，仅作为就诊前导诊参考，最终诊断请以线下医生为准。"
          type="info"
          :closable="false"
          show-icon
        />
      </template>
    </template>

    <el-empty v-else-if="!loading" description="报告不存在" />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatDateTime } from '@/utils/format'
import { renderMarkdown } from '@/utils/markdown'
import MessageBubble from '@/components/chat/MessageBubble.vue'

const props = defineProps({
  report: { type: Object, default: null },
  loading: Boolean
})
defineEmits(['refresh', 'regenerate'])

const statusTag = computed(() => {
  const r = props.report?.reportStatus
  const s = props.report?.status
  if (r === 1) return { type: 'warning', text: '报告生成中' }
  if (r === 2) return { type: 'success', text: '已完成' }
  if (r === 3) return { type: 'danger', text: '生成失败' }
  if (s === 1) return { type: 'primary', text: '进行中' }
  if (s === 2) return { type: 'info', text: '已结束' }
  return { type: 'info', text: '未知' }
})

const riskTag = computed(() => {
  const map = { 低: 'success', 中: 'warning', 高: 'danger' }
  return { type: map[props.report?.riskLevel] || 'info' }
})
</script>

<style scoped lang="scss">
.report-detail {
  .report-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;

    h3 {
      margin: 0;
    }

    .header-right {
      display: flex;
      gap: 8px;

      .code {
        background: #f0f2f5;
        color: #606266;
        border: none;
      }
    }
  }

  .summary {
    margin-bottom: 24px;
  }

  .report-content {
    background: #f7f8fa;
    border-radius: 8px;
    padding: 20px;
    margin-bottom: 20px;

    h4 {
      margin-bottom: 12px;
    }
  }

  .transcript {
    margin-bottom: 20px;

    h4 {
      margin-bottom: 12px;
    }
  }
}
</style>
