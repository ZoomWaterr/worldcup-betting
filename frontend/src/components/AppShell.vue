<template>
  <div class="arena-shell">
    <header class="sticky top-0 z-30 border-b border-pitch-900/10 bg-paper-50/82 backdrop-blur-xl">
      <div class="mx-auto flex min-h-16 w-[min(1440px,calc(100%-2rem))] items-center justify-between gap-4">
        <a class="font-display text-lg font-extrabold tracking-tight text-pitch-900 no-underline" href="./index.html" aria-label="返回首页">
          worldcup 2026
        </a>

        <nav class="flex items-center gap-1 rounded-full border border-pitch-900/10 bg-white/55 p-1 text-sm shadow-[0_10px_30px_rgba(31,98,52,0.08)]" aria-label="主导航">
          <a class="rounded-full px-4 py-2 text-ink-700 no-underline transition hover:bg-pitch-100 hover:text-pitch-900" href="./index.html">首页</a>
          <RouterLink class="rounded-full px-4 py-2 text-ink-700 no-underline transition hover:bg-pitch-100 hover:text-pitch-900" active-class="bg-pitch-700 text-paper-50 shadow-[0_8px_20px_rgba(31,98,52,0.20)]" to="/data">数据</RouterLink>
          <RouterLink class="rounded-full px-4 py-2 text-ink-700 no-underline transition hover:bg-pitch-100 hover:text-pitch-900" active-class="bg-pitch-700 text-paper-50 shadow-[0_8px_20px_rgba(31,98,52,0.20)]" to="/bet">竞猜</RouterLink>
          <RouterLink class="rounded-full px-4 py-2 text-ink-700 no-underline transition hover:bg-pitch-100 hover:text-pitch-900" active-class="bg-pitch-700 text-paper-50 shadow-[0_8px_20px_rgba(31,98,52,0.20)]" to="/rank">排行</RouterLink>
          <RouterLink class="rounded-full px-4 py-2 text-ink-700 no-underline transition hover:bg-pitch-100 hover:text-pitch-900" active-class="bg-pitch-700 text-paper-50 shadow-[0_8px_20px_rgba(31,98,52,0.20)]" to="/login">登录</RouterLink>
        </nav>

        <div class="hidden items-center gap-2 rounded-full border border-pitch-900/10 bg-white/50 px-3 py-2 font-mono text-xs text-ink-500 md:flex" aria-label="后端网关地址">
          <span class="h-2 w-2 rounded-full bg-pitch-500 shadow-[0_0_0_5px_rgba(63,143,75,0.14)]"></span>
          <span>Gateway 9000</span>
        </div>
      </div>
    </header>

    <main class="mx-auto w-[min(1440px,calc(100%-2rem))] py-8 md:py-12">
      <RouterView />
    </main>
  </div>
</template>
