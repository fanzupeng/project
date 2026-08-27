<template>
  <div class="session-list">
    <div class="list-header">
      <el-button type="primary" size="small" class="new-btn" @click="$emit('new')">
        <el-icon><Plus /></el-icon>
        新对话
      </el-button>
    </div>

    <div class="list-body slim-scroll" v-loading="loading">
      <el-empty v-if="!loading && sessions.length === 0" description="暂无会话" :image-size="60" />

      <div
        v-for="s in sessions"
        :key="s.id"
        class="item"
        :class="{ active: Number(s.id) === Number(activeId) }"
        @click="$emit('select', s.id)"
      >
        <div class="item-top">
          <span class="title ellipsis">{{ s.symptomDesc || s.sessionCode || '未命名会话' }}</span>
          <el-tag :type="sessionStatusType(s)" size="small">{{ sessionStatusText(s) }}</el-tag>
        </div>
        <div class="item-bottom">
          <span class="code ellipsis">{{ s.sessionCode }}</span>
          <span class="time">{{ formatDateTime(s.startTime) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { formatDateTime } from '@/utils/format'
import { sessionStatusText, sessionStatusType } from '@/utils/session'

defineProps({
  sessions: { type: Array, default: () => [] },
  activeId: { type: [Number, String], default: null },
  loading: Boolean
})
defineEmits(['select', 'new'])
</script>

<style scoped lang="scss">
.session-list {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;

  .list-header {
    padding-bottom: 12px;

    .new-btn {
      width: 100%;
    }
  }

  .list-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .item {
    padding: 10px 12px;
    border-radius: 8px;
    cursor: pointer;
    background: #fff;
    border: 1px solid transparent;
    transition: all 0.15s;

    &:hover {
      background: #ecf5ff;
    }

    &.active {
      background: #ecf5ff;
      border-color: #a0cfff;
    }

    .item-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;

      .title {
        font-size: 14px;
        font-weight: 500;
        flex: 1;
        min-width: 0;
      }
    }

    .item-bottom {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      margin-top: 6px;

      .code {
        font-size: 12px;
        color: #909399;
      }

      .time {
        font-size: 12px;
        color: #c0c4cc;
        flex-shrink: 0;
      }
    }
  }
}
</style>
