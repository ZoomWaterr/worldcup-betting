import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  server: {
    port: 5176,
    host: '127.0.0.1'
  },
  preview: {
    port: 4176,
    host: '127.0.0.1'
  },
  build: {
    rollupOptions: {
      input: {
        app: 'app.html',
        home: 'index.html'
      }
    }
  }
});
