<template>
  <section class="grid gap-6 lg:grid-cols-[minmax(0,0.95fr)_minmax(22rem,0.58fr)] lg:items-start">
    <div class="arena-surface rounded-[2rem] p-7 md:p-10">
      <p class="font-display text-xs font-extrabold uppercase tracking-[0.24em] text-pitch-700">Access Pass</p>
      <h1 class="mt-3 font-display text-5xl font-extrabold leading-[0.96] tracking-tight text-ink-900 md:text-7xl">{{ mode === 'login' ? '入场通行证' : '创建通行证' }}</h1>
      <p class="mt-5 max-w-xl text-base leading-7 text-ink-700">
        进入赛事控制室，使用积分下注，查看实时排行。登录状态继续保存到旧版兼容的 wc_token 和 wc_user。
      </p>

      <div class="mt-8 rounded-2xl border border-pitch-900/10 bg-white/65 p-5">
        <span class="font-display text-xs font-extrabold uppercase tracking-[0.18em] text-ink-500">当前状态</span>
        <strong class="mt-2 block font-display text-2xl font-extrabold text-pitch-900">{{ currentUser ? currentUser.username : '未登录' }}</strong>
      </div>
    </div>

    <form class="arena-surface rounded-[2rem] p-6 md:p-7" @submit.prevent="submit">
      <SegmentedControl v-model="mode" :options="modeOptions" />

      <label class="mt-6 grid gap-2">
        <span class="text-sm font-bold text-ink-700">用户名</span>
        <input class="rounded-2xl border border-pitch-900/10 bg-white/75 px-4 py-3 text-ink-900 outline-none transition focus:border-pitch-700/40 focus:ring-4 focus:ring-pitch-700/10" v-model.trim="username" autocomplete="username" required type="text">
      </label>

      <label class="mt-4 grid gap-2">
        <span class="text-sm font-bold text-ink-700">密码</span>
        <input class="rounded-2xl border border-pitch-900/10 bg-white/75 px-4 py-3 text-ink-900 outline-none transition focus:border-pitch-700/40 focus:ring-4 focus:ring-pitch-700/10" v-model="password" autocomplete="current-password" required type="password">
      </label>

      <button class="mt-6 w-full rounded-full bg-pitch-700 px-5 py-3 text-sm font-extrabold text-paper-50 shadow-[0_12px_30px_rgba(31,98,52,0.20)] transition hover:bg-pitch-500 active:translate-y-px disabled:opacity-45" type="submit" :disabled="authMutation.isPending.value">
        {{ authMutation.isPending.value ? '处理中' : (mode === 'login' ? '登录' : '注册并登录') }}
      </button>

      <button class="mt-3 w-full rounded-full border border-pitch-700/20 bg-white/65 px-5 py-3 text-sm font-bold text-pitch-700 transition hover:bg-pitch-100 active:translate-y-px" type="button" @click="logout">清除本地登录状态</button>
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
