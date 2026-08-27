<template>
  <div class="page-container reports-page">
    <div class="head">
      <h3>我的问诊记录</h3>
      <span class="sub">共 {{ records.length }} 条</span>
    </div>

    <div class="records" v-loading="loading">
      <el-empty
        v-if="!loading && records.length === 0"
        description="暂无问诊记录，去「智能问诊」或「AI 问诊」体验一下吧"
      />

      <el-card v-for="r in records" :key="r.id" class="record-card" shadow="hover" @click="openDetail(r)">
        <div class="record-main">
          <div class="record-title">
            <span class="symptom ellipsis">{{ r.symptomDesc || '未命名问诊' }}</span>
            <el-tag :type="sessionStatusType(r)" size="small">{{ sessionStatusText(r) }}</el-tag>
          </div>
          <div class="record-meta">
            <span class="code">{{ r.sessionCode }}</span>
            <span v-if="r.deptName" class="dept">推荐科室：{{ r.deptName }}</span>
            <span v-if="r.riskLevel" class="risk">
              <el-tag :type="riskType(r.riskLevel)" size="small" effect="plain">{{ r.riskLevel }}</el-tag>
            </span>
          </div>
        </div>
        <div class="record-side">
          <span class="time">{{ formatDateTime(r.startTime) }}</span>
          <div class="actions">
            <el-button type="primary" link @click.stop="openDetail(r)">查看详情</el-button>
            <el-button
              v-if="Number(r.status) === 1"
              type="success"
              link
              @click.stop="continueChat(r)"
            >
              继续对话
            </el-button>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      size="860px"
      direction="rtl"
      :with-header="true"
      title="问诊详情"
      destroy-on-close
    >
      <ReportDetail
        :report="detail"
        :loading="detailLoading"
        @refresh="loadDetail"
        @regenerate="regenerateDetail"
      />
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getConsultation, getConsultationList, regenerateReport } from '@/api/consultation'
import { formatDateTime } from '@/utils/format'
import { sessionStatusText, sessionStatusType, riskType } from '@/utils/session'
import ReportDetail from '@/components/report/ReportDetail.vue'

const router = useRouter()
const loading = ref(false)
const records = ref([])

const drawerVisible = ref(false)
const detail = ref(null)
const detailLoading = ref(false)

onMounted(load)

async function load() {
  loading.value = true
  try {
    records.value = await getConsultationList()
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  drawerVisible.value = true
  loadDetail(row.id)
}

async function loadDetail(id = detail.value?.id) {
  if (!id) return
  detailLoading.value = true
  try {
    detail.value = await getConsultation(id)
  } finally {
    detailLoading.value = false
  }
}

async function regenerateDetail() {
  if (!detail.value?.id) return
  await regenerateReport(detail.value.id)
  loadDetail()
}

function continueChat(row) {
  router.push({ path: '/chat', query: { sessionId: row.id } })
}
</script>

<style scoped lang="scss">
.reports-page {
  max-width: 960px;
  margin: 0 auto;

  .head {
    display: flex;
    align-items: baseline;
    gap: 10px;
    margin-bottom: 16px;

    h3 {
      margin: 0;
    }

    .sub {
      color: #909399;
      font-size: 13px;
    }
  }

  .records {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .record-card {
      cursor: pointer;

      :deep(.el-card__body) {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 16px;
      }

      .record-main {
        flex: 1;
        min-width: 0;

        .record-title {
          display: flex;
          align-items: center;
          gap: 10px;

          .symptom {
            font-size: 15px;
            font-weight: 500;
            max-width: 380px;
          }
        }

        .record-meta {
          display: flex;
          align-items: center;
          gap: 16px;
          margin-top: 8px;
          font-size: 12px;
          color: #909399;

          .code {
            color: #c0c4cc;
          }
        }
      }

      .record-side {
        display: flex;
        flex-direction: column;
        align-items: flex-end;
        gap: 6px;
        flex-shrink: 0;

        .time {
          font-size: 12px;
          color: #c0c4cc;
        }
      }
    }
  }
}

@media (max-width: 767.98px) {
  .records .record-card {
    :deep(.el-card__body) {
      flex-direction: column;
      align-items: flex-start;
    }

    .record-side {
      flex-direction: row;
      align-items: center;
      justify-content: space-between;
      width: 100%;
    }
  }
}
</style>
