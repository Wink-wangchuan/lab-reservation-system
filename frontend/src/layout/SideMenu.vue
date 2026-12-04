<template>
  <el-menu
    ref="menuRef"
    class="side-menu"
    :default-active="active"
    :default-openeds="defaultOpeneds"
    router
    :collapse="collapse"
    background-color="transparent"
    text-color="var(--ink-2)"
    active-text-color="#fff"
  >
    <!-- 菜单较多时按业务分组折叠，避免管理员端一长列铺满屏幕 -->
    <template v-if="groups.length">
      <el-sub-menu v-for="group in groups" :key="group.key" :index="`group:${group.key}`">
        <template #title>
          <el-icon><component :is="group.icon" /></el-icon>
          <span>{{ group.title }}</span>
        </template>
        <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-sub-menu>
    </template>

    <!-- 菜单较少（学生 / 教师）时保持扁平，避免一个分组只装一两项的割裂感 -->
    <template v-else>
      <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
        <el-icon><component :is="item.icon" /></el-icon>
        <span>{{ item.title }}</span>
      </el-menu-item>
    </template>
  </el-menu>
</template>

<script setup>
// 侧边导航（桌面端侧栏与移动端抽屉共用同一份实现，避免菜单两处维护）
import { computed, nextTick, ref, watch } from 'vue'

const props = defineProps({
  menus: { type: Array, default: () => [] },
  /** 分组结构：[{ key, title, icon, items: [{ path, title, icon }] }]，为空时按 menus 扁平渲染 */
  groups: { type: Array, default: () => [] },
  active: { type: String, default: '' },
  collapse: { type: Boolean, default: false }
})

const menuRef = ref()

/** 当前路由所在分组，用于自动展开 */
const activeGroupKey = computed(() => {
  const hit = props.groups.find((g) => g.items.some((i) => i.path === props.active))
  return hit ? `group:${hit.key}` : ''
})

const defaultOpeneds = computed(() => (activeGroupKey.value ? [activeGroupKey.value] : []))

/**
 * 同步分组展开状态：
 * 收起态（图标签航）下调用 open() 会弹出浮层，若在加载时自动调用会凭空多出一块浮层遮住页面，
 * 因此收起态只关闭、不主动打开；展开态则在路由变化时展开当前分组。
 */
function syncOpenedGroups() {
  const menu = menuRef.value
  if (!menu) return
  if (props.collapse) {
    props.groups.forEach((group) => menu.close(`group:${group.key}`))
    return
  }
  if (activeGroupKey.value) menu.open(activeGroupKey.value)
}

watch(
  () => [props.active, props.collapse],
  () => nextTick(syncOpenedGroups),
  { immediate: true }
)
</script>

<style scoped lang="scss">
.side-menu {
  border-right: none !important;
  --el-menu-text-color: var(--ink-2);
  --el-menu-active-color: #fff;
  --el-menu-item-height: 46px;
  --el-menu-sub-item-height: 42px;

  .el-menu-item {
    border-radius: 12px;
    margin: 3px 2px;
    font-weight: 500;

    &.is-active {
      background: var(--accent-gradient);
      box-shadow: 0 6px 16px rgba(91, 140, 255, 0.35);
    }

    // 取消菜单项悬停/聚焦时的背景高光（仅保留当前页选中态高亮）
    &:not(.is-active):hover,
    &:not(.is-active):focus {
      background-color: transparent;
    }
  }

  :deep(.el-sub-menu__title) {
    border-radius: 12px;
    margin: 3px 2px;
    font-weight: 600;
    color: var(--ink-1);

    &:hover {
      background-color: transparent;
    }
  }

  // 分组内的子项缩进，层级更清晰
  :deep(.el-menu--inline .el-menu-item) {
    padding-left: 44px !important;
  }

  // 收起态下分组标题只留图标，居中显示
  &.el-menu--collapse {
    :deep(.el-sub-menu__title) {
      justify-content: center;
    }
  }
}
</style>
