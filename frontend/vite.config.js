import fs from 'node:fs';
import path from 'node:path';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

function resolveBackendPort() {
  if (process.env.SERVER_PORT) return process.env.SERVER_PORT;
  const rootEnv = path.resolve(__dirname, '../.env');
  if (fs.existsSync(rootEnv)) {
    const match = fs.readFileSync(rootEnv, 'utf8').match(/^SERVER_PORT\s*=\s*(\d+)/m);
    if (match) return match[1];
  }
  return '8080';
}

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: `http://localhost:${resolveBackendPort()}`,
        changeOrigin: true,
      },
    },
  },
});
