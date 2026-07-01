<template>
  <div class="arena-shell" :class="pageClass">
    <header class="sticky top-0 z-30 border-b border-cup-500/14 bg-night-900/92 backdrop-blur-xl">
      <div class="mx-auto grid min-h-16 w-[min(1440px,calc(100%_-_2rem))] grid-cols-[auto_1fr_auto] items-center gap-4">
        <a class="flex items-center gap-2 font-display text-lg font-extrabold tracking-tight text-paper-50 no-underline" href="./index.html" aria-label="返回首页">
          <img class="h-9 w-9 rounded-full object-cover ring-1 ring-cup-500/45" src="/assets/fifa-2026-emblem.webp" alt="" />
          <span class="hidden sm:inline">worldcup 2026</span>
        </a>

        <nav class="flex items-center justify-self-center rounded-full border border-cup-500/18 bg-[rgba(255,247,230,0.06)] p-1 text-sm shadow-[0_14px_34px_rgba(0,0,0,0.22)]" aria-label="主导航">
          <a class="rounded-full px-3 py-2 text-ink-700 no-underline transition hover:bg-[rgba(255,215,0,0.12)] hover:text-white md:px-4" href="./index.html">首页</a>
          <RouterLink class="rounded-full px-3 py-2 text-ink-700 no-underline transition hover:bg-[rgba(255,215,0,0.12)] hover:text-white md:px-4" active-class="bg-gold text-black font-bold shadow-[0_8px_22px_rgba(255,215,0,0.22)]" to="/data">数据</RouterLink>
          <RouterLink class="rounded-full px-3 py-2 text-ink-700 no-underline transition hover:bg-[rgba(255,215,0,0.12)] hover:text-white md:px-4" active-class="bg-gold text-black font-bold shadow-[0_8px_22px_rgba(255,215,0,0.22)]" to="/bet">竞猜</RouterLink>
          <RouterLink class="rounded-full px-3 py-2 text-ink-700 no-underline transition hover:bg-[rgba(255,215,0,0.12)] hover:text-white md:px-4" active-class="bg-gold text-black font-bold shadow-[0_8px_22px_rgba(255,215,0,0.22)]" to="/rank">排行</RouterLink>
        </nav>

        <div class="account-area">
          <div v-if="currentUser" class="user-chip" aria-label="当前登录用户">
            <span class="user-avatar">{{ userInitial }}</span>
            <span class="user-copy">
              <strong>{{ currentUser.username }}</strong>
              <small>{{ userPointsLabel }}</small>
            </span>
            <button class="logout-btn" type="button" @click="handleLogout">退出</button>
          </div>
          <RouterLink v-else class="login-btn" to="/login">登录</RouterLink>
        </div>
      </div>
    </header>

    <main class="mx-auto w-[min(1440px,calc(100%_-_2rem))] py-8 md:py-12">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { clearSession, getCurrentUser } from '../api/client';

const route = useRoute();
const router = useRouter();
const currentUser = ref(getCurrentUser());

const pageClass = computed(() => {
  if (route.path.startsWith('/bet')) return 'page-bet';
  if (route.path.startsWith('/rank')) return 'page-rank';
  if (route.path.startsWith('/login')) return 'page-login';
  return 'page-data';
});

const userInitial = computed(() => {
  const username = currentUser.value?.username || 'U';
  return username.trim().slice(0, 1).toUpperCase();
});

const userPointsLabel = computed(() => {
  const points = currentUser.value?.points;
  return typeof points === 'number' ? `${points} pts` : '已登录';
});

function refreshCurrentUser() {
  currentUser.value = getCurrentUser();
}

function handleLogout() {
  clearSession();
  refreshCurrentUser();
  router.push('/login');
}

function handleStorage(event: StorageEvent) {
  if (event.key === 'wc_user' || event.key === 'wc_token') {
    refreshCurrentUser();
  }
}

watch(() => route.fullPath, refreshCurrentUser);

onMounted(() => {
  window.addEventListener('storage', handleStorage);
  refreshCurrentUser();
});

onBeforeUnmount(() => {
  window.removeEventListener('storage', handleStorage);
});
</script>

<style scoped>
.account-area {
  justify-self: end;
  min-width: 0;
}

.login-btn {
  justify-self: end;
  border-radius: 9999px;
  padding: 8px 18px;
  font-size: 14px;
  font-weight: 800;
  color: #ffd700 !important;
  text-decoration: none;
  border: 2px solid #ffd700;
  box-shadow: 0 0 18px rgba(255, 215, 0, 0.5);
  transition: all 0.2s;
}
.login-btn:hover {
  background: #ffd700 !important;
  color: #000 !important;
  box-shadow: 0 0 30px rgba(255, 215, 0, 0.75);
  transform: translateY(-1px);
}
.login-btn:active {
  transform: translateY(0);
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: min(20rem, 36vw);
  border: 1px solid rgba(255, 215, 0, 0.28);
  border-radius: 9999px;
  background: rgba(255, 247, 230, 0.08);
  padding: 6px 8px 6px 6px;
  color: #fff7e6;
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.24);
}

.user-avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex: 0 0 auto;
  border-radius: 9999px;
  background: #ffd700;
  color: #0f0f0f;
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 900;
}

.user-copy {
  display: grid;
  min-width: 0;
  line-height: 1.05;
}

.user-copy strong {
  overflow: hidden;
  max-width: 9rem;
  color: #fff7e6;
  font-size: 13px;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-copy small {
  margin-top: 3px;
  color: #dfcfc4;
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
}

.logout-btn {
  border: 0;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.10);
  color: #dfcfc4;
  padding: 7px 10px;
  font-size: 12px;
  font-weight: 800;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.logout-btn:hover {
  background: rgba(255, 215, 0, 0.18);
  color: #ffffff;
}

.logout-btn:active {
  transform: translateY(1px);
}

@media (max-width: 720px) {
  .user-copy {
    display: none;
  }

  .logout-btn {
    padding-inline: 8px;
  }
}
</style>
