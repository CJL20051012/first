<template>
  <div class="geometric-character" :class="[`shape-${shape}`, { 'is-turned': isTurned }]">
    <div class="character-shadow"></div>
    <div class="character-body" :style="bodyStyle">
      <div class="character-shell">
        <div class="face face-front">
          <div class="eyes-container">
            <div class="eye" :class="{ closed: isTurned }">
              <div class="pupil" :style="pupilStyle"></div>
            </div>
            <div class="eye" :class="{ closed: isTurned }">
              <div class="pupil" :style="pupilStyle"></div>
            </div>
          </div>
          <div class="mouth" :class="{ closed: isTurned }"></div>
        </div>

        <div class="face face-back" aria-hidden="true">
          <div class="back-detail"></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'

const props = defineProps({
  shape: {
    type: String,
    required: true,
    validator: (value) =>
      ['purple-rect', 'black-rect', 'orange-semi', 'yellow-round'].includes(value)
  },
  lookX: {
    type: Number,
    default: 0
  },
  lookY: {
    type: Number,
    default: 0
  },
  eyesClosed: {
    type: Boolean,
    default: false
  }
})

const blinking = ref(false)
let blinkTimer = null
let reopenTimer = null

const isTurned = computed(() => props.eyesClosed || blinking.value)

const pupilStyle = computed(() => {
  if (isTurned.value) {
    return undefined
  }

  const x = Math.max(-1, Math.min(1, props.lookX))
  const y = Math.max(-1, Math.min(1, props.lookY))

  return {
    transform: `translate(${(x * 2.7).toFixed(2)}px, ${(y * 2.1).toFixed(2)}px)`
  }
})

const bodyStyle = computed(() => {
  const x = Math.max(-1, Math.min(1, props.lookX))
  const y = Math.max(-1, Math.min(1, props.lookY))
  const tilt = isTurned.value ? x * 3.5 : x * 1.8

  return {
    transform: `translate(${(x * 1.5).toFixed(2)}px, ${(y * 0.9).toFixed(2)}px) rotate(${tilt.toFixed(2)}deg)`
  }
})

function clearBlinkTimers() {
  if (blinkTimer) {
    clearTimeout(blinkTimer)
    blinkTimer = null
  }

  if (reopenTimer) {
    clearTimeout(reopenTimer)
    reopenTimer = null
  }
}

function scheduleBlink() {
  clearBlinkTimers()

  blinkTimer = setTimeout(
    () => {
      blinking.value = true

      reopenTimer = setTimeout(() => {
        blinking.value = false
        scheduleBlink()
      }, 130)
    },
    2400 + Math.random() * 2600
  )
}

watch(
  () => props.eyesClosed,
  (closed) => {
    if (closed) {
      blinking.value = false
      clearBlinkTimers()
      return
    }

    scheduleBlink()
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  clearBlinkTimers()
})
</script>

<style scoped>
.geometric-character {
  position: relative;
  display: inline-flex;
  align-items: flex-end;
  justify-content: center;
  transform-origin: center bottom;
  animation: character-float 3.8s ease-in-out infinite;
}

.shape-purple-rect {
  animation-delay: 0s;
}

.shape-black-rect {
  animation-delay: 0.18s;
}

.shape-orange-semi {
  animation-delay: 0.34s;
}

.shape-yellow-round {
  animation-delay: 0.12s;
}

.character-shadow {
  position: absolute;
  left: 50%;
  bottom: -10px;
  width: 70%;
  height: 16px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.16);
  filter: blur(10px);
  transform: translateX(-50%);
}

.character-body {
  position: relative;
  z-index: 1;
  transition: transform 0.14s ease;
}

.character-shell {
  position: relative;
  transform-style: preserve-3d;
  transition: transform 0.42s cubic-bezier(0.22, 0.88, 0.24, 1);
}

.is-turned .character-shell {
  transform: rotateY(180deg);
}

.face {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  backface-visibility: hidden;
}

.face-front {
  z-index: 2;
}

.face-back {
  z-index: 1;
  transform: rotateY(180deg);
}

.eyes-container {
  display: flex;
  gap: 12px;
  margin-bottom: 10px;
}

.eye {
  position: relative;
  width: 12px;
  height: 12px;
  overflow: hidden;
  border-radius: 50%;
  background: #fff;
  transition:
    transform 0.12s ease,
    opacity 0.16s ease;
}

.eye.closed {
  opacity: 0;
}

.pupil {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #1f2937;
  transition: transform 0.12s ease;
}

.mouth {
  width: 18px;
  height: 4px;
  border-radius: 999px;
  background: #1f2937;
  opacity: 0.92;
}

.mouth.closed {
  opacity: 0;
}

.back-detail {
  opacity: 0.18;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
}

.shape-purple-rect .character-shell {
  width: 92px;
  height: 150px;
}

.shape-purple-rect .face-front,
.shape-purple-rect .face-back {
  border-radius: 2px;
  background: #5b21f3;
  transform-origin: center bottom;
}

.shape-purple-rect .face-front {
  clip-path: polygon(10% 0, 100% 0, 90% 100%, 0 100%);
}

.shape-purple-rect .face-back {
  clip-path: polygon(10% 0, 100% 0, 90% 100%, 0 100%);
}

.shape-purple-rect .eyes-container,
.shape-purple-rect .mouth {
  transform: translateY(10px) skewX(7deg);
}

.shape-purple-rect .back-detail {
  width: 18px;
  height: 18px;
  margin-top: 24px;
}

.shape-black-rect .character-shell {
  width: 68px;
  height: 118px;
}

.shape-black-rect .face-front,
.shape-black-rect .face-back {
  border-radius: 4px;
  background: #111827;
}

.shape-black-rect .back-detail {
  width: 12px;
  height: 12px;
  margin-top: 20px;
}

.shape-orange-semi .character-shell {
  width: 116px;
  height: 68px;
}

.shape-orange-semi .face-front,
.shape-orange-semi .face-back {
  padding-top: 8px;
  border-top-left-radius: 999px;
  border-top-right-radius: 999px;
  border-bottom-left-radius: 0;
  border-bottom-right-radius: 0;
  background: #ff7441;
}

.shape-orange-semi .eyes-container {
  gap: 18px;
  margin-bottom: 8px;
}

.shape-orange-semi .eye {
  width: 10px;
  height: 10px;
}

.shape-orange-semi .pupil {
  top: 2px;
  left: 2px;
  width: 6px;
  height: 6px;
}

.shape-orange-semi .mouth {
  width: 14px;
  height: 3px;
}

.shape-orange-semi .back-detail {
  width: 14px;
  height: 14px;
  margin-top: 12px;
}

.shape-yellow-round .character-shell {
  width: 84px;
  height: 112px;
}

.shape-yellow-round .face-front,
.shape-yellow-round .face-back {
  border-top-left-radius: 32px;
  border-top-right-radius: 32px;
  border-bottom-left-radius: 8px;
  border-bottom-right-radius: 8px;
  background: #d6ca43;
}

.shape-yellow-round .eyes-container {
  gap: 16px;
}

.shape-yellow-round .mouth {
  width: 24px;
  height: 3px;
}

.shape-yellow-round .back-detail {
  width: 24px;
  height: 4px;
  margin-top: 28px;
}

@keyframes character-float {
  0%,
  100% {
    transform: translateY(0);
  }

  50% {
    transform: translateY(-5px);
  }
}
</style>
