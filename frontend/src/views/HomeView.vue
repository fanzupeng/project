<template>
  <div class="home-page">
    <!-- Hero：平台介绍 + 开始问诊 -->
    <section class="hero">
      <div class="hero-inner">
        <el-icon class="hero-icon" :size="52" color="#409eff"><FirstAidKit /></el-icon>
        <h1>智能健康咨询平台</h1>
        <p class="hero-sub">
          就诊前先完成 AI 前置问诊，描述您的症状，人工智能助手将帮您
          <b>初步分析病情</b>、<b>推荐就诊科室</b>，让就医更高效。
        </p>

        <div class="hero-actions">
          <el-input
            v-model="symptomInput"
            class="symptom-input"
            size="large"
            placeholder="例如：连续三天咳嗽伴有低烧"
            clearable
            @keyup.enter="goChat(symptomInput)"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button
            type="primary"
            size="large"
            class="start-btn"
            :disabled="!symptomInput.trim()"
            @click="goChat(symptomInput)"
          >
            开始问诊
          </el-button>
          <el-button size="large" @click="router.push('/questionnaire')">填写智能问卷</el-button>
        </div>
      </div>
    </section>

    <!-- 常见症状快捷入口 -->
    <section class="section">
      <div class="section-head">
        <h3>常见症状快捷入口</h3>
        <span class="section-sub">点击即可进入 AI 问诊</span>
      </div>

      <el-skeleton v-if="loading" :rows="2" animated class="skeleton" />

      <div v-else class="symptom-chips">
        <el-tag
          v-for="s in symptoms"
          :key="s.id"
          class="chip"
          effect="light"
          size="large"
          @click="goChat(s.symptomName)"
        >
          {{ s.symptomName }}
        </el-tag>
        <el-empty v-if="symptoms.length === 0" description="暂无症状数据" :image-size="60" />
      </div>
    </section>

    <!-- 功能导航 -->
    <section class="section">
      <div class="cards">
        <el-card
          v-for="card in cards"
          :key="card.path"
          class="func-card"
          shadow="hover"
          @click="router.push(card.path)"
        >
          <el-icon :size="36" :color="card.color"><component :is="card.icon" /></el-icon>
          <div>
            <h3>{{ card.title }}</h3>
            <p>{{ card.desc }}</p>
          </div>
          <el-button type="primary" text>前往 →</el-button>
        </el-card>
      </div>
    </section>

    <p class="disclaimer">
      本平台内容由 AI 生成，仅供就诊前导诊参考，不构成医疗诊断，紧急情况请及时就医。
    </p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSymptoms } from '@/api/dict'

const router = useRouter()
const symptoms = ref([])
const loading = ref(true)
const symptomInput = ref('')

const cards = [
  {
    title: '智能问诊',
    desc: '填写标准化问卷，AI 自动生成前置问诊报告与就诊科室建议',
    path: '/questionnaire',
    icon: 'EditPen',
    color: '#409eff'
  },
  {
    title: '在线咨询',
    desc: '与 AI 问诊助手实时对话，追问症状细节，答疑解惑',
    path: '/chat',
    icon: 'ChatDotRound',
    color: '#67c23a'
  },
  {
    title: '问诊记录',
    desc: '查看历史问诊记录与结构化报告，方便就诊时出示给医生',
    path: '/reports',
    icon: 'Document',
    color: '#e6a23c'
  }
]

onMounted(async () => {
  try {
    symptoms.value = (await getSymptoms()).slice(0, 12)
  } catch {
    /* 字典加载失败不阻塞 */
  } finally {
    loading.value = false
  }
})

function goChat(text) {
  const t = (text || '').trim()
  if (!t) return
  router.push({ path: '/chat', query: { symptom: t } })
}
</script>

<style scoped lang="scss">
.home-page {
  max-width: 1080px;
  margin: 0 auto;

  .hero {
    background: linear-gradient(135deg, #ecf5ff 0%, #f0f9ff 60%, #f7fafd 100%);
    border-radius: 12px;
    padding: 48px 32px;
    text-align: center;

    .hero-icon {
      margin-bottom: 12px;
    }

    h1 {
      font-size: 28px;
      margin-bottom: 12px;
    }

    .hero-sub {
      color: #606266;
      font-size: 15px;
      line-height: 1.8;
      max-width: 560px;
      margin: 0 auto 28px;
    }

    .hero-actions {
      display: flex;
      justify-content: center;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;

      .symptom-input {
        max-width: 360px;
        width: 100%;
      }

      .start-btn {
        min-width: 120px;
      }
    }
  }

  .section {
    margin-top: 28px;

    .section-head {
      display: flex;
      align-items: baseline;
      gap: 10px;
      margin-bottom: 16px;

      h3 {
        font-size: 18px;
        margin: 0;
      }

      .section-sub {
        color: #909399;
        font-size: 13px;
      }
    }

    .symptom-chips {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;

      .chip {
        padding: 0 20px;
        height: 36px;
        line-height: 34px;
        cursor: pointer;
        font-size: 14px;
        background: #fff;
        border-color: #d9ecff;
        color: #409eff;

        &:hover {
          background: #ecf5ff;
        }
      }
    }

    .cards {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 16px;

      .func-card {
        cursor: pointer;
        display: flex;
        align-items: center;
        gap: 14px;

        h3 {
          margin: 0 0 6px;
        }

        p {
          color: #909399;
          font-size: 13px;
          margin: 0;
        }
      }
    }
  }

  .disclaimer {
    margin-top: 28px;
    text-align: center;
    color: #c0c4cc;
    font-size: 12px;
  }
}

@media (max-width: 767.98px) {
  .home-page {
    .hero {
      padding: 32px 20px;

      h1 {
        font-size: 22px;
      }
    }

    .section .cards {
      grid-template-columns: 1fr;
    }
  }
}
</style>
