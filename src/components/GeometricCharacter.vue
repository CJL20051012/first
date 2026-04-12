<template>
  <div
    class="geometric-character"
    :class="[`shape-${shape}`]"
    ref="characterRef"
  >
    <!-- TODO: 动画交互 - 鼠标移动时眼睛跟随效果 (mousemove event → 计算角度 → transform eyes) -->
    <div class="character-body">
      <!-- 眼睛容器 -->
      <div class="eyes-container">
        <!-- TODO: 动画交互 - 输入密码时遮眼动作 (password focus → 添加 .covering class → hands 覆盖眼睛) -->
        <div class="eye eye-left">
          <div class="pupil"></div>
        </div>
        <div class="eye eye-right">
          <div class="pupil"></div>
        </div>
      </div>
      <!-- TODO: 动画交互 - 输入账号时角色打字状态 (username input → 嘴巴切换为打字动画 class) -->
      <!-- TODO: 动画交互 - 登录失败时角色沮丧表情 (login error → 嘴巴切换为 .sad class, 眼睛切换为 .sad class) -->
      <div class="mouth"></div>
    </div>
    <!-- TODO: 动画交互 - 登录成功时 confetti 彩带效果 (login success → 触发 confetti 粒子动画) -->
  </div>
</template>

<script setup>
defineProps({
  shape: {
    type: String,
    required: true,
    validator: (value) =>
      ['purple-rect', 'black-rect', 'orange-semi', 'yellow-round'].includes(value)
  }
})
</script>

<style scoped>
.geometric-character {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.character-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
}

.eyes-container {
  display: flex;
  gap: 12px;
  margin-bottom: 8px;
}

.eye {
  width: 16px;
  height: 16px;
  background: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.pupil {
  width: 8px;
  height: 8px;
  background: #222;
  border-radius: 50%;
  transition: transform 0.15s ease;
}

.mouth {
  width: 16px;
  height: 8px;
  border-bottom-left-radius: 999px;
  border-bottom-right-radius: 999px;
  background: #222;
}

/* ===== purple-rect: 紫色长方形 ===== */
.shape-purple-rect .character-body {
  width: 80px;
  height: 100px;
  background: #7C3AED;
  border-radius: 8px;
}

.shape-purple-rect .eye {
  width: 18px;
  height: 18px;
}

.shape-purple-rect .pupil {
  width: 9px;
  height: 9px;
}

.shape-purple-rect .mouth {
  width: 18px;
  height: 9px;
}

/* ===== black-rect: 黑色长方形 ===== */
.shape-black-rect .character-body {
  width: 80px;
  height: 100px;
  background: #1F2937;
  border-radius: 8px;
}

.shape-black-rect .eye {
  width: 16px;
  height: 16px;
}

.shape-black-rect .pupil {
  width: 8px;
  height: 8px;
}

.shape-black-rect .mouth {
  width: 14px;
  height: 7px;
}

/* ===== orange-semi: 橙色半圆 ===== */
.shape-orange-semi .character-body {
  width: 100px;
  height: 50px;
  background: #F97316;
  border-top-left-radius: 999px;
  border-top-right-radius: 999px;
  border-bottom-left-radius: 0;
  border-bottom-right-radius: 0;
  padding-top: 8px;
}

.shape-orange-semi .eyes-container {
  margin-bottom: 4px;
}

.shape-orange-semi .eye {
  width: 14px;
  height: 14px;
}

.shape-orange-semi .pupil {
  width: 7px;
  height: 7px;
}

.shape-orange-semi .mouth {
  width: 12px;
  height: 6px;
}

/* ===== yellow-round: 黄色圆角矩形 ===== */
.shape-yellow-round .character-body {
  width: 90px;
  height: 80px;
  background: #FACC15;
  border-radius: 24px;
}

.shape-yellow-round .eye {
  width: 16px;
  height: 16px;
}

.shape-yellow-round .pupil {
  width: 8px;
  height: 8px;
}

.shape-yellow-round .mouth {
  width: 16px;
  height: 8px;
}
</style>
