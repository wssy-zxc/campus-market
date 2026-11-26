<template>
  <div class="system-manage">
    <!-- 标题交给布局的面包屑，这里不再重复一遍 -->
    <el-tabs v-model="activeTab" class="system-manage__tabs">
      <el-tab-pane label="轮播图设置" name="banner">
        <BannerPanel />
      </el-tab-pane>
      <el-tab-pane label="公告发布" name="announcement">
        <AnnouncementPanel />
      </el-tab-pane>
      <el-tab-pane label="平台参数" name="setting">
        <SettingPanel />
      </el-tab-pane>
      <el-tab-pane label="消息推送" name="notification">
        <NotificationPanel />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import BannerPanel from './system/BannerPanel.vue'
import AnnouncementPanel from './system/AnnouncementPanel.vue'
import SettingPanel from './system/SettingPanel.vue'
import NotificationPanel from './system/NotificationPanel.vue'

const activeTab = ref('banner')
</script>

<style scoped>
.system-manage__tabs {
  background: var(--color-white);
  padding: var(--spacing-4) var(--spacing-5) var(--spacing-5);
  border-radius: var(--radius-md);
}
</style>
