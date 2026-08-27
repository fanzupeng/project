<template>
  <div class="page-container" v-loading="loading">
    <el-card v-if="template" class="form-card">
      <template #header>
        <div class="card-header">
          <h3>{{ template.name }}</h3>
          <span class="desc">{{ template.description }}</span>
        </div>
      </template>

      <el-alert
        title="温馨提示：以下内容仅用于 AI 健康导诊，不能替代线下医生诊断。若出现剧烈疼痛、呼吸困难等紧急情况，请立即拨打 120 或前往急诊。"
        type="warning"
        :closable="false"
        show-icon
        class="tips"
      />

      <el-form ref="formRef" :model="form" label-position="top" class="question-form">
        <el-form-item
          v-for="q in template.questions"
          :key="q.id"
          :label="`${q.required === 1 ? '* ' : ''}${q.questionText}`"
          :prop="'answers.' + q.id"
          :rules="q.required === 1 ? [{ required: true, message: '请回答该问题', trigger: 'change' }] : []"
        >
          <!-- 多选 -->
          <el-checkbox-group v-if="q.questionType === 'CHECKBOX'" v-model="form.answers[q.id]">
            <el-checkbox v-for="opt in q.options" :key="opt" :value="opt">{{ opt }}</el-checkbox>
          </el-checkbox-group>
          <!-- 单选 -->
          <el-radio-group v-else-if="q.questionType === 'RADIO'" v-model="form.answers[q.id]">
            <el-radio v-for="opt in q.options" :key="opt" :value="opt">{{ opt }}</el-radio>
          </el-radio-group>
          <!-- 评分尺 0-10 -->
          <el-slider
            v-else-if="q.questionType === 'SCALE'"
            v-model="form.answers[q.id]"
            :min="0"
            :max="10"
            show-input
            :step="1"
            style="width: 360px"
          />
          <!-- 文本 -->
          <el-input
            v-else
            v-model="form.answers[q.id]"
            type="textarea"
            :rows="3"
            placeholder="请输入内容"
          />
        </el-form-item>

        <el-form-item label="请补充描述您的主要症状（选填）">
          <el-input
            v-model="form.symptomDesc"
            type="textarea"
            :rows="3"
            maxlength="300"
            show-word-limit
            placeholder="例如：持续三天低烧并伴有干咳，乏力明显…"
          />
        </el-form-item>

        <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit">
          提交问诊，生成报告
        </el-button>
      </el-form>
    </el-card>

    <el-empty v-else description="暂未配置启用的问诊问卷" />
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getQuestionnaire, submitQuestionnaire } from '@/api/consultation'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const template = ref(null)
const formRef = ref()

const form = reactive({
  templateId: null,
  symptomDesc: '',
  answers: {} // { questionId: value }
})

onMounted(async () => {
  loading.value = true
  try {
    const data = await getQuestionnaire()
    template.value = data
    form.templateId = data.id
    data.questions.forEach((q) => {
      form.answers[q.id] = q.questionType === 'CHECKBOX' ? [] : ''
    })
  } finally {
    loading.value = false
  }
})

async function handleSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    const answers = template.value.questions.map((q) => ({
      questionId: q.id,
      answer:
        q.questionType === 'CHECKBOX'
          ? JSON.stringify(form.answers[q.id] || [])
          : String(form.answers[q.id] ?? '')
    }))
    const recordId = await submitQuestionnaire({
      templateId: form.templateId,
      symptomDesc: form.symptomDesc,
      answers
    })
    ElMessage.success('提交成功，正在为您生成问诊报告…')
    router.push(`/report/${recordId}`)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.form-card {
  max-width: 820px;
  margin: 0 auto;
  .card-header {
    h3 {
      margin: 0;
    }
    .desc {
      color: #909399;
      font-size: 13px;
    }
  }
  .tips {
    margin-bottom: 20px;
  }
  .question-form {
    :deep(.el-form-item__label) {
      font-weight: 500;
    }
  }
}
</style>
