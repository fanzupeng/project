<template>
  <div class="page-container report-page">
    <ReportDetail
      :report="report"
      :loading="loading"
      @refresh="load"
      @regenerate="regenerate"
    />
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getConsultation, regenerateReport } from '@/api/consultation'
import ReportDetail from '@/components/report/ReportDetail.vue'

const route = useRoute()
const report = ref(null)
const loading = ref(false)
let timer = null

onMounted(() => {
  load()
  // 生成中自动轮询
  timer = setInterval(() => {
    if (report.value && report.value.reportStatus === 1) {
      load()
    }
  }, 3000)
})

onBeforeUnmount(() => clearInterval(timer))

async function load() {
  loading.value = true
  try {
    report.value = await getConsultation(route.params.id)
  } finally {
    loading.value = false
  }
}

async function regenerate() {
  await regenerateReport(route.params.id)
  load()
}
</script>

<style scoped lang="scss">
.report-page {
  max-width: 900px;
  margin: 0 auto;

  :deep(.report-detail) {
    background: #fff;
    border-radius: 8px;
    padding: 24px;
  }
}
</style>
