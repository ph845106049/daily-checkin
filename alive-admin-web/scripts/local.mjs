import { spawn } from 'node:child_process'
import { randomBytes, randomUUID } from 'node:crypto'
import { copyFileSync, mkdirSync } from 'node:fs'
import { once } from 'node:events'
import { createServer as portCheck } from 'node:net'
import { setTimeout as sleep } from 'node:timers/promises'
import { createServer } from 'vite'

const demo = process.argv.includes('--demo')
const host = '127.0.0.1'
const demoToken = randomUUID()
const password = randomBytes(15).toString('base64url')

// Another local session may still be running. Keep both its JVM and its temporary data intact.
async function availablePort(preferred) {
  for (let port = preferred; port < preferred + 20; port++) {
    const probe = portCheck().listen(port, host)
    try {
      await once(probe, 'listening')
      probe.close()
      await once(probe, 'close')
      return port
    } catch (error) {
      if (error.code !== 'EADDRINUSE') throw error
    }
  }
  throw new Error('没有空闲的本地端口')
}

const apiPort = await availablePort(8080)
const webPort = await availablePort(5173)
const api = 'http://' + host + ':' + apiPort
// Spring Boot holds the JAR open. Use a separate copy so Maven can repackage while we run.
const runtime = '../.tools/local-' + apiPort + '.jar'
mkdirSync('../.tools', { recursive: true })
copyFileSync('../alive-backend/target/alive-backend.jar', runtime)

process.env.VITE_PROXY_TARGET = api
process.env.VITE_API_BASE = '/api/v1'
const web = await createServer({ server: { host, port: webPort, strictPort: true } })
const backend = spawn('java', [
  '-jar', runtime,
  '--spring.profiles.active=local',
  '--server.address=' + host, '--server.port=' + apiPort,
  '--spring.datasource.url=jdbc:h2:mem:alive_local;MODE=MySQL;DATABASE_TO_LOWER=TRUE',
  '--spring.datasource.driver-class-name=org.h2.Driver',
  '--spring.flyway.locations=classpath:db/migration' + (demo ? ',filesystem:scripts/demo' : ''),
], {
  env: {
    ...process.env,
    ALIVE_ADMIN_USERNAME: 'admin',
    ALIVE_ADMIN_PASSWORD: password,
    SPRING_FLYWAY_PLACEHOLDERS_DEMOTOKEN: demoToken,
  },
  stdio: ['ignore', 'inherit', 'inherit'],
})

let stopping = false
async function stop() {
  if (stopping) return
  stopping = true
  backend.kill()
  await web.close()
  process.stdin.pause()
}

process.once('SIGINT', stop)
process.once('SIGTERM', stop)
backend.once('exit', () => {
  if (!stopping) {
    process.exitCode = 1
    void stop()
  }
})

try {
  for (let attempt = 0; !stopping; attempt++) {
    if (attempt === 120) throw new Error('后端启动超时，请检查日志。')
    const response = await fetch(api + '/api/v1/app/health', { signal: AbortSignal.timeout(1000) })
      .catch(() => null)
    if (response?.ok && (await response.json()).data?.application === 'alive-backend') {
      await web.listen()
      web.printUrls()
      if (process.argv.includes('--open')) web.openBrowser()
      console.log('本次本地会话的管理员为 admin，临时密码为', password)
      if (demo) {
        console.log('已加载演示数据。执行「失联预警」可生成另一条事件。')
        console.log('演示守护人链接', api + '/feedback/index.html#/' + demoToken)
      }
      console.log('按回车停止前后端。H2 内存数据会在停止后清空。')
      process.stdin.once('data', stop)
      break
    }
    await sleep(500)
  }
} catch (error) {
  await stop()
  throw error
}
