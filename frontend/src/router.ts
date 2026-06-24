import { createRouter, createWebHashHistory } from 'vue-router';
import DataPage from './pages/DataPage.vue';
import BetPage from './pages/BetPage.vue';
import RankPage from './pages/RankPage.vue';
import LoginPage from './pages/LoginPage.vue';

export const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', redirect: '/data' },
    { path: '/data', component: DataPage },
    { path: '/bet', component: BetPage },
    { path: '/rank', component: RankPage },
    { path: '/login', component: LoginPage },
    { path: '/:pathMatch(.*)*', redirect: '/data' }
  ],
  scrollBehavior() {
    return { top: 0 };
  }
});
