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
      <el-sub-menu v-for="group in groups" :key="group.key" :index="`group:${group.key}`" popper-class="nav-menu-popover">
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
  border: none !important;
  width: 100%;
  --el-menu-text-color: var(--nav-text);
  --el-menu-active-color: #fff;
  --el-menu-hover-bg-color: var(--nav-hover);
  --el-menu-item-height: 38px;
  --el-menu-sub-item-height: 36px;
  background: transparent;

  .el-menu-item,
  :deep(.el-sub-menu__title) {
    height: 38px;
    line-height: 38px;
    margin: 2px 0;
    border-radius: 8px;
    padding-inline: 12px !important;
    font-weight: 500;
    color: var(--nav-text);
  }

  .el-menu-item:hover,
  :deep(.el-sub-menu__title:hover) {
    background: var(--nav-hover);
    color: #fff;
  }

  // 选中态：柔和蓝色底 + 左侧 2px 标记，不使用渐变和发光
  .el-menu-item.is-active {
    background: var(--nav-active);
    color: #fff;
    font-weight: 600;
    box-shadow: inset 2px 0 var(--nav-mark);
  }

  :deep(.el-sub-menu__title) {
    font-weight: 600;
    color: var(--nav-muted);
  }

  :deep(.el-menu--inline .el-menu-item) { padding-left: 32px !important; }

  &:deep(.el-menu-item:focus-visible),
  &:deep(.el-sub-menu__title:focus-visible) {
    outline: 2px solid var(--nav-mark);
    outline-offset: -2px;
  }

  &.el-menu--collapse {
    :deep(.el-sub-menu__title),
    .el-menu-item { justify-content: center; }

    :deep(.el-sub-menu__title > .el-icon),
    .el-menu-item > .el-icon { margin: 0; }
  }
}

:global(.nav-menu-popover .el-menu--popup) {
  background: var(--nav-2);
  --el-menu-hover-bg-color: var(--nav-hover);
  --el-menu-text-color: var(--nav-text);
  border: 1px solid var(--nav-border);
  border-radius: 10px;
  padding: 6px;
}
</style>
