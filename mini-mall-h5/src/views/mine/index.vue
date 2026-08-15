<template>
  <div class="mine">
    <!-- Profile -->
    <div class="profile">
      <div class="profile-bg"></div>
      <div class="profile-content">
        <div class="avatar">{{ (store.userInfo.nickname || store.userInfo.username || '?').charAt(0) }}</div>
        <div class="profile-text">
          <div class="profile-name">{{ store.userInfo.nickname || store.userInfo.username || '未登录' }}</div>
          <div class="profile-uid">{{ store.userInfo.phone || '' }}</div>
        </div>
      </div>
    </div>

    <!-- Order -->
    <div class="panel">
      <div class="panel-title" @click="$router.push('/orders')">
        <span>我的订单</span>
        <span class="arrow">全部 →</span>
      </div>
      <van-grid :column-num="5" :border="false">
        <van-grid-item icon="pending-payment" text="待付款" @click="$router.push('/orders')" />
        <van-grid-item icon="logistics" text="已发货" @click="$router.push('/orders')" />
        <van-grid-item icon="comment-o" text="待评价" @click="$router.push('/orders')" />
      </van-grid>
    </div>

    <!-- Services -->
    <div class="panel">
      <van-cell title="我的优惠券" icon="coupon-o" is-link to="/coupons" />
      <van-cell title="限时秒杀" icon="fire-o" is-link to="/seckill" />
    </div>

    <!-- Info -->
    <div class="panel">
      <van-cell title="关于 Mini Mall" icon="info-o" value="v1.0" />
    </div>

    <div class="logout-wrap">
      <van-button type="danger" round block plain @click="handleLogout">退出登录</van-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'

const router = useRouter()
const store = useUserStore()

function handleLogout() {
  store.logout()
  router.push('/login')
}
</script>

<style scoped>
.mine { min-height: 100vh; background: #f7f7f7; }

.profile {
  position: relative;
  padding-bottom: 20px;
}
.profile-bg {
  height: 140px;
  background: linear-gradient(160deg, #2d3436, #434a54);
}
.profile-content {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 0 20px;
  margin-top: -40px;
}
.avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e53e3e, #ed8936);
  color: #fff;
  font-size: 28px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 3px solid #fff;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}
.profile-text {
  padding-top: 36px;
}
.profile-name {
  color: #1a1a1a;
  font-size: 20px;
  font-weight: 700;
}
.profile-uid {
  color: #999;
  font-size: 13px;
  margin-top: 3px;
}

.panel {
  background: #fff;
  margin: 10px 12px;
  border-radius: var(--card-radius);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}
.panel-title {
  display: flex;
  justify-content: space-between;
  padding: 14px 16px 8px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
}
.arrow {
  color: #999;
  font-size: 13px;
  font-weight: 400;
}

.logout-wrap {
  margin: 30px 16px;
}
</style>
