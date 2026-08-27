<template>
  <div class="msg" :class="message.role">
    <el-avatar :size="32" :class="message.role">
      {{ message.role === 'user' ? '我' : 'AI' }}
    </el-avatar>

    <div class="bubble">
      <!-- 用户消息：纯文本 -->
      <div v-if="message.role === 'user'" class="plain-text">{{ message.content }}</div>

      <!-- AI 流式中：逐字揭示 + 光标 -->
      <div v-else-if="message.streaming" class="typing-text">
        {{ displayText }}<span class="cursor">▍</span>
      </div>

      <!-- AI 已完成：一次性 Markdown 渲染 -->
      <div v-else class="markdown-body" v-html="html"></div>

      <div v-if="message.time" class="bubble-time">{{ message.time }}</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { renderMarkdown } from '@/utils/markdown'

const props = defineProps({
  message: { type: Object, required: true }
})

const displayText = ref(props.message.streaming ? '' : props.message.content)
let raf = 0

function stopReveal() {
  cancelAnimationFrame(raf)
  raf = 0
  displayText.value = props.message.content
}

// 流式中：content 逐 chunk 增长，逐字揭示到最新长度（每帧 +3 字符）
watch(
  () => props.message.content,
  (target) => {
    if (!props.message.streaming) {
      displayText.value = target
      return
    }
    cancelAnimationFrame(raf)
    const tick = () => {
      if (displayText.value.length < target.length) {
        displayText.value = target.slice(0, displayText.value.length + 3)
        raf = requestAnimationFrame(tick)
      } else {
        raf = 0
      }
    }
    raf = requestAnimationFrame(tick)
  }
)

// 完成：停止揭示，切 Markdown 渲染
watch(
  () => props.message.streaming,
  (streaming) => {
    if (!streaming) stopReveal()
  }
)

onBeforeUnmount(() => cancelAnimationFrame(raf))

const html = computed(() =>
  props.message.role === 'assistant' && !props.message.streaming
    ? renderMarkdown(props.message.content)
    : ''
)
</script>

<style scoped lang="scss">
.msg {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;

  &.user {
    flex-direction: row-reverse;
    .bubble {
      background: #409eff;
      color: #fff;
      .bubble-time {
        color: rgba(255, 255, 255, 0.7);
      }
    }
  }

  &.assistant .bubble {
    background: #fff;
  }

  .avatar {
    flex-shrink: 0;
    &.user {
      background: #67c23a;
    }
    &.assistant {
      background: #409eff;
    }
  }

  .bubble {
    max-width: 70%;
    padding: 10px 14px;
    border-radius: 8px;

    .plain-text,
    .typing-text {
      line-height: 1.7;
      font-size: 14px;
      word-break: break-word;
      white-space: pre-wrap;
    }

    .bubble-time {
      margin-top: 4px;
      font-size: 11px;
      color: #c0c4cc;
    }
  }
}
</style>
