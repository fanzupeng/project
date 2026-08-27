<template>
  <div class="chat-input">
    <el-input
      v-model="text"
      type="textarea"
      :autosize="{ minRows: 2, maxRows: 5 }"
      :placeholder="placeholder"
      :disabled="disabled"
      resize="none"
      @compositionstart="composing = true"
      @compositionend="composing = false"
      @keydown.enter.exact="onEnter"
    />
    <el-button
      type="primary"
      class="send-btn"
      :loading="sending"
      :disabled="disabled || sending || !text.trim()"
      @click="doSend"
    >
      发送
    </el-button>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const props = defineProps({
  disabled: Boolean,
  sending: Boolean,
  placeholder: {
    type: String,
    default: '描述您的症状，按 Enter 发送，Shift+Enter 换行'
  }
})
const emit = defineEmits(['send'])

const text = ref('')
let composing = false // 中文输入法合成中（确认键不触发发送）

function onEnter(e) {
  if (composing) return
  e.preventDefault()
  doSend()
}

function doSend() {
  const v = text.value.trim()
  if (!v || props.disabled || props.sending) return
  emit('send', v)
  text.value = ''
}
</script>

<style scoped lang="scss">
.chat-input {
  display: flex;
  gap: 12px;
  align-items: flex-end;
  padding-top: 14px;

  .send-btn {
    flex-shrink: 0;
    height: 40px;
  }
}
</style>
