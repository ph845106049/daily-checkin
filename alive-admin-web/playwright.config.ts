import { defineConfig } from '@playwright/test'

const api = 'http://127.0.0.1:18081'
const baseURL = 'http://127.0.0.1:15173'

export default defineConfig({
  testDir: './tests',
  testMatch: '**/*.spec.ts',
  workers: 1,
  use: { baseURL, locale: 'zh-CN', channel: process.env.PLAYWRIGHT_CHANNEL, screenshot: 'only-on-failure' },
  webServer: [
    {
      command: 'java -jar ../alive-backend/target/alive-backend.jar',
      url: api + '/api/v1/app/health',
      env: {
        SPRING_PROFILES_ACTIVE: 'e2e',
        SPRING_DATASOURCE_URL: 'jdbc:h2:mem:console_e2e;MODE=MySQL;DATABASE_TO_LOWER=TRUE',
        SPRING_FLYWAY_LOCATIONS: 'classpath:db/migration,filesystem:scripts/demo',
        SPRING_FLYWAY_PLACEHOLDERS_DEMOTOKEN: '30c54802-5339-45e5-a209-a1e85e8ac013',
        SERVER_ADDRESS: '127.0.0.1',
        SERVER_PORT: '18081',
        ALIVE_ADMIN_USERNAME: 'admin',
        ALIVE_ADMIN_PASSWORD: 'E2E-only-example-123!',
        ALIVE_JOBS_CHECKINREMINDERSCANCRON: '-',
        ALIVE_JOBS_MISSEDCHECKINSCANCRON: '-',
        ALIVE_JOBS_NOTIFICATIONDISPATCHCRON: '-',
      },
    },
    {
      command: 'npm run preview -- --host 127.0.0.1 --port 15173 --strictPort',
      url: baseURL,
      env: { VITE_PROXY_TARGET: api },
    },
  ],
})
