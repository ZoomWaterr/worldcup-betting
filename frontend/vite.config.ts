import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import tailwindcss from '@tailwindcss/vite';

const gatewayTarget = 'http://localhost:9000';

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  server: {
    port: 5176,
    host: '127.0.0.1',
    proxy: {
      '/user': {
        target: gatewayTarget,
        changeOrigin: true
      },
      '/match': {
        target: gatewayTarget,
        changeOrigin: true
      },
      '/bet': {
        target: gatewayTarget,
        changeOrigin: true
      },
      '/worldcup': {
        target: gatewayTarget,
        changeOrigin: true
      },
      '/sse': {
        target: gatewayTarget,
        changeOrigin: true
      }
    }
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
