<template>
  <section class="grid gap-6 lg:grid-cols-[minmax(0,0.92fr)_minmax(22rem,0.58fr)] lg:items-stretch">
    <div class="relative overflow-hidden rounded-[2rem] bg-night-900 p-7 text-paper-50 shadow-[0_24px_80px_rgba(9,5,12,0.24)] md:p-10">
      <div class="absolute inset-0 bg-[radial-gradient(circle_at_18%_16%,rgba(246,213,111,.24),transparent_18rem),radial-gradient(circle_at_86%_64%,rgba(216,23,58,.22),transparent_22rem)]"></div>
      <div class="relative grid min-h-[30rem] content-between gap-10">
        <div>
          <p class="font-display text-xs font-extrabold uppercase tracking-[0.24em] text-cup-300">Access Pass</p>
          <h1 class="mt-4 max-w-2xl font-display text-5xl font-extrabold leading-[0.96] tracking-tight md:text-7xl">
            {{ mode === 'login' ? '入场通行证' : '创建通行证' }}
          </h1>
          <p class="mt-5 max-w-xl text-base leading-7 text-paper-100/82">
            登录后进入竞猜席位，下注积分、查看记录，并在排行榜里看到实时变化。
          </p>
        </div>

        <div class="grid gap-5 md:grid-cols-[180px_1fr] md:items-end">
          <img class="w-40 rounded-[1.25rem] object-cover shadow-[0_24px_56px_rgba(0,0,0,.34)] ring-1 ring-cup-300/30 md:w-44" src="/assets/fifa-2026-emblem.webp" alt="FIFA 2026 World Cup emblem" />
          <div class="rounded-[1.25rem] border border-white/12 bg-white/8 p-4">
            <span class="font-display text-xs font-extrabold uppercase tracking-[0.18em] text-cup-300">当前状态</span>
            <strong class="mt-2 block truncate font-display text-2xl font-extrabold">{{ currentUser ? currentUser.username : '未登录' }}</strong>
          </div>
        </div>
      </div>
    </div>

    <form class="arena-surface rounded-[2rem] p-6 md:p-7" @submit.prevent="submit">
      <SegmentedControl v-model="mode" :options="modeOptions" />

      <label class="mt-6 grid gap-2">
        <span class="text-sm font-bold text-ink-700">用户名</span>
        <input class="login-input" v-model.trim="username" autocomplete="username" required type="text" />
      </label>

      <label class="mt-4 grid gap-2">
        <span class="text-sm font-bold text-ink-700">密码</span>
        <input class="login-input" v-model="password" autocomplete="current-password" required type="password" />
      </label>

      <button class="mt-6 w-full rounded-full bg-gold px-5 py-3 text-sm font-extrabold text-black shadow-[0_12px_30px_rgba(255,215,0,0.32)] transition hover:bg-[#ffe033] active:translate-y-px disabled:opacity-45" type="submit" :disabled="authMutation.isPending.value">
        {{ authMutation.isPending.value ? '处理中' : (mode === 'login' ? '登录并进入竞猜' : '注册并进入竞猜') }}
      </button>

      <button class="mt-3 w-full rounded-full border border-white/15 bg-white/8 px-5 py-3 text-sm font-bold text-white/60 transition hover:bg-white/12 active:translate-y-px" type="button" @click="logout">清除本地登录状态</button>
      <p class="mt-4 min-h-6 text-sm font-semibold text-pitch-700">{{ message }}</p>
    </form>
  </section>
</template>

<script setup lang="ts">
import { useMutation } from '@tanstack/vue-query';
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { clearSession, getCurrentUser, login, register } from '../api/client';
import SegmentedControl from '../components/SegmentedControl.vue';

const router = useRouter();
const mode = ref<'login' | 'register'>('login');
const username = ref('');
const password = ref('');
const message = ref('');
const currentUser = ref(getCurrentUser());
const modeOptions = [
  { label: '登录', value: 'login' },
  { label: '注册', value: 'register' }
];

const authMutation = useMutation({
  mutationFn: async () => {
    if (!username.value || !password.value) throw new Error('用户名和密码不能为空');
    if (password.value.length < 6) throw new Error('密码至少 6 位');
    if (mode.value === 'register') {
      await register({ username: username.value, password: password.value });
    }
    await login({ username: username.value, password: password.value });
  },
  onSuccess: () => {
    currentUser.value = getCurrentUser();
    message.value = '登录成功';
    router.push('/bet');
  },
  onError: (error) => {
    message.value = error instanceof Error ? error.message : '操作失败';
  }
});

function submit() {
  message.value = '';
  authMutation.mutate();
}

function logout() {
  clearSession();
  currentUser.value = null;
  message.value = '已清除本地登录状态';
}
</script>

<style scoped>
.login-input {
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  background: rgba(255, 255, 255, 0.06);
  padding: 12px 16px;
  color: #ffffff;
  font-size: 15px;
  outline: none;
  transition: border-color 0.2s;
}
.login-input::placeholder {
  color: rgba(255, 255, 255, 0.25);
}
.login-input:focus {
  border-color: rgba(255, 215, 0, 0.5);
}
.bg-gold {
  background: #ffd700;
}
</style>
