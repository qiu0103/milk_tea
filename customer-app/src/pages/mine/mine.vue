<template>
  <view class="page">
    <view class="hero">
      <text class="greet">你好，{{ username }}</text>
      <text class="sub points">积分：{{ totalPoints }}</text>
      <text class="sub">奶茶日历根据已支付订单点亮当天</text>
    </view>

    <view class="card cal">
      <view class="cal-head">
        <text :class="['chev', !canPrev ? 'off' : '']" @click="prevMonth">‹</text>
        <text class="ym">{{ yearMonthLabel }}</text>
        <text :class="['chev', !canNext ? 'off' : '']" @click="nextMonth">›</text>
      </view>
      <text class="stat" v-if="litCount">本月已喝 {{ litCount }} 天奶茶</text>
      <text class="stat faint" v-else>本月暂无已支付订单</text>

      <view class="week-row">
        <text v-for="w in weekLabels" :key="w" class="week-cell">{{ w }}</text>
      </view>
      <view class="grid">
        <view
          v-for="(c, i) in cells"
          :key="i"
          :class="['cell', c.empty ? 'is-empty' : '', c.lit ? 'is-lit' : '']"
        >
          <text v-if="!c.empty" class="day">{{ c.day }}</text>
        </view>
      </view>
      <text class="foot-note">最多查看最近 6 个月（含本月）</text>
    </view>

    <view class="card menu">
      <view class="row" @click="goOrders">
        <text class="label">我的订单</text>
        <text class="chev-r">›</text>
      </view>
      <view class="row" @click="goPointsMall">
        <text class="label">积分商城</text>
        <text class="chev-r">›</text>
      </view>
      <view class="row" @click="goMyCoupons">
        <text class="label">我的优惠券</text>
        <text class="chev-r">›</text>
      </view>
      <view class="row danger" @click="logout">
        <text class="label">退出登录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request, clearAuth } from '../../utils/request'

const username = ref('顾客')
const totalPoints = ref(0)
const viewYear = ref(0)
const viewMonth = ref(1)
const litDays = ref(new Set())

const weekLabels = ['日', '一', '二', '三', '四', '五', '六']

const yearMonthLabel = computed(() => {
  if (!viewYear.value) return ''
  return `${viewYear.value}年${viewMonth.value}月`
})

/** 处理 ymToInt 逻辑。 */
function ymToInt(y, m) {
  return y * 12 + m
}

const bounds = computed(() => {
  const now = new Date()
  const maxY = now.getFullYear()
  const maxM = now.getMonth() + 1
  const minD = new Date(now.getFullYear(), now.getMonth() - 5, 1)
  const minY = minD.getFullYear()
  const minM = minD.getMonth() + 1
  return {
    minN: ymToInt(minY, minM),
    maxN: ymToInt(maxY, maxM),
  }
})

const viewN = computed(() => ymToInt(viewYear.value, viewMonth.value))

const canPrev = computed(() => viewN.value > bounds.value.minN)
const canNext = computed(() => viewN.value < bounds.value.maxN)

const litCount = computed(() => litDays.value.size)

const cells = computed(() => {
  if (!viewYear.value) return []
  const first = new Date(viewYear.value, viewMonth.value - 1, 1)
  const pad = first.getDay()
  const lastDay = new Date(viewYear.value, viewMonth.value, 0).getDate()
  const lit = litDays.value
  const out = []
  for (let i = 0; i < pad; i++) out.push({ empty: true, lit: false, day: 0 })
  for (let d = 1; d <= lastDay; d++) {
    out.push({ empty: false, day: d, lit: lit.has(d) })
  }
  return out
})

/** 确保视图月份。 */
function ensureViewMonth() {
  if (!viewYear.value) {
    const d = new Date()
    viewYear.value = d.getFullYear()
    viewMonth.value = d.getMonth() + 1
  }
}

/** 加载my积分。 */
async function loadMyPoints() {
  try {
    const data = await request({ url: '/customer/me' })
    if (typeof data.points === 'number') {
      totalPoints.value = data.points
    } else {
      uni.showToast({ title: '积分数据异常', icon: 'none' })
    }
  } catch (e) {
    uni.showToast({ title: e.message || '积分加载失败', icon: 'none' })
  }
}

/** 加载日历。 */
async function loadCalendar() {
  ensureViewMonth()
  try {
    const data = await request({
      url: `/orders/tea-calendar?year=${viewYear.value}&month=${viewMonth.value}`,
    })
    litDays.value = new Set(data.days || [])
  } catch (e) {
    uni.showToast({ title: e.message || '日历加载失败', icon: 'none' })
  }
}

/** 处理 prevMonth 逻辑。 */
function prevMonth() {
  if (!canPrev.value) return
  if (viewMonth.value <= 1) {
    viewYear.value -= 1
    viewMonth.value = 12
  } else {
    viewMonth.value -= 1
  }
  loadCalendar()
}

/** 生成下一个月份。 */
function nextMonth() {
  if (!canNext.value) return
  if (viewMonth.value >= 12) {
    viewYear.value += 1
    viewMonth.value = 1
  } else {
    viewMonth.value += 1
  }
  loadCalendar()
}

/** 处理 goOrders 逻辑。 */
function goOrders() {
  uni.navigateTo({ url: '/pages/orders/orders' })
}

/** 处理 goPointsMall 逻辑。 */
function goPointsMall() {
  uni.navigateTo({ url: '/pages/points-mall/points-mall' })
}

/** 处理 goMyCoupons 逻辑。 */
function goMyCoupons() {
  uni.navigateTo({ url: '/pages/my-coupons/my-coupons' })
}

/** 处理 logout 逻辑。 */
function logout() {
  clearAuth()
  uni.reLaunch({ url: '/pages/login/login' })
}

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  const raw = uni.getStorageSync('mt_user')
  if (raw) {
    try {
      const u = JSON.parse(raw)
      if (u.username) username.value = u.username
    } catch {
      /* ignore */
    }
  }
  ensureViewMonth()
  await Promise.all([loadMyPoints(), loadCalendar()])
})
</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}
.hero {
  margin-bottom: 24rpx;
}
.greet {
  display: block;
  font-size: 40rpx;
  font-weight: 600;
  color: #333;
}
.sub {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #888;
}
.sub.points {
  color: #c97a3c;
  font-weight: 600;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
}
.cal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}
.ym {
  font-size: 32rpx;
  font-weight: 600;
  color: #333;
}
.chev {
  font-size: 48rpx;
  color: #c97a3c;
  padding: 0 20rpx;
  line-height: 1;
}
.chev.off {
  color: #ddd;
}
.stat {
  display: block;
  font-size: 26rpx;
  color: #c97a3c;
  margin-bottom: 20rpx;
}
.stat.faint {
  color: #999;
}
.week-row {
  display: flex;
  margin-bottom: 12rpx;
}
.week-cell {
  flex: 1;
  text-align: center;
  font-size: 24rpx;
  color: #999;
}
.grid {
  display: flex;
  flex-wrap: wrap;
}
.cell {
  width: 14.285%;
  aspect-ratio: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  padding: 4rpx;
}
.cell.is-empty {
  pointer-events: none;
}
.day {
  font-size: 26rpx;
  color: #444;
  width: 64rpx;
  height: 64rpx;
  line-height: 64rpx;
  text-align: center;
  border-radius: 999rpx;
}
.cell.is-lit .day {
  background: linear-gradient(145deg, #ffd4a8, #c97a3c);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 4rpx 12rpx rgba(201, 122, 60, 0.35);
}
.foot-note {
  display: block;
  margin-top: 20rpx;
  font-size: 22rpx;
  color: #bbb;
  text-align: center;
}
.menu .row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f0f0f0;
}
.menu .row:last-child {
  border-bottom: none;
}
.label {
  font-size: 30rpx;
  color: #333;
}
.chev-r {
  font-size: 36rpx;
  color: #ccc;
}
.menu .danger .label {
  color: #c45c4a;
}
</style>
