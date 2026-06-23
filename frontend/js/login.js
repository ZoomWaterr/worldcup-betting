import { clearSession, login, register } from '../api/index.js';
import { $, showToast } from './ui.js';

const form = $('[data-auth-form]');
const modeInput = $('[data-mode]');
const tabs = document.querySelectorAll('[data-auth-tab]');
const title = $('[data-auth-title]');
const subtitle = $('[data-auth-subtitle]');
const submit = $('[data-auth-submit]');
const message = $('[data-auth-message]');

const copy = {
  login: {
    title: '登录竞猜席位',
    subtitle: '进入赛事大厅，使用积分下注并查看你的排名。',
    submit: '登录'
  },
  register: {
    title: '创建竞猜席位',
    subtitle: '注册后会自动登录，初始积分由后端账户服务发放。',
    submit: '注册并登录'
  }
};

function setMode(mode) {
  modeInput.value = mode;
  title.textContent = copy[mode].title;
  subtitle.textContent = copy[mode].subtitle;
  submit.textContent = copy[mode].submit;
  message.textContent = '';
  tabs.forEach((tab) => {
    tab.classList.toggle('is-active', tab.dataset.authTab === mode);
  });
}

function setBusy(isBusy) {
  submit.disabled = isBusy;
  submit.textContent = isBusy ? '处理中...' : copy[modeInput.value].submit;
}

function readCredentials() {
  const username = $('#username').value.trim();
  const password = $('#password').value;
  if (!username || !password) {
    throw new Error('用户名和密码不能为空');
  }
  if (password.length < 6) {
    throw new Error('密码至少 6 位');
  }
  return { username, password };
}

tabs.forEach((tab) => {
  tab.addEventListener('click', () => setMode(tab.dataset.authTab));
});

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  message.textContent = '';
  setBusy(true);

  try {
    const credentials = readCredentials();
    if (modeInput.value === 'register') {
      await register(credentials);
      await login(credentials);
      showToast('注册成功，已登录', 'success');
    } else {
      await login(credentials);
      showToast('登录成功', 'success');
    }
    window.location.href = 'bet.html';
  } catch (error) {
    message.textContent = error.message || '操作失败';
    showToast(message.textContent, 'error');
  } finally {
    setBusy(false);
  }
});

$('[data-logout]')?.addEventListener('click', () => {
  clearSession();
  showToast('已清除本地登录状态');
});

setMode('login');
