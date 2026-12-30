// Exercise the actual Android HTTP client against an isolated in-memory API on an OS-assigned port.
import { spawn } from 'node:child_process'
import { once } from 'node:events'
import { createInterface } from 'node:readline'
import { fileURLToPath } from 'node:url'
import { existsSync } from 'node:fs'

const cwd = fileURLToPath(new URL('..', import.meta.url))
const jar = fileURLToPath(new URL('../../alive-backend/target/alive-backend.jar', import.meta.url))
if (!existsSync(jar)) throw Error('Build alive-backend with Maven first.')
const server = spawn('java', [
  '-jar', jar, '--server.address=127.0.0.1', '--server.port=0',
  '--spring.profiles.active=local', '--spring.datasource.driver-class-name=org.h2.Driver',
  '--spring.datasource.url=jdbc:h2:mem:mobile;MODE=MySQL;DATABASE_TO_LOWER=TRUE',
  '--spring.output.ansi.enabled=never'
], { cwd, windowsHide: true, stdio: ['ignore','pipe','inherit'] })
const lines = createInterface({ input: server.stdout })
const timeout = setTimeout(() => server.kill(), 90000)
try {
  let origin
  for await (const line of lines) {
    const port = line.match(/Tomcat started on port (\d+)/)?.[1]
    if (port) origin = 'http://127.0.0.1:' + port
    if (line.includes(' ERROR ')) console.error(line)
    if (origin && line.includes('Started AliveBackendApplication')) break
  }
  clearTimeout(timeout)
  if (!origin || server.exitCode !== null) throw Error('Test backend could not start')
  server.stdout.resume()
  const windows = process.platform === 'win32'
  const gradle = spawn(windows ? 'cmd.exe' : 'sh',
    windows ? ['/d','/c','gradlew.bat','testDebugUnitTest'] : ['gradlew','testDebugUnitTest'],
    { cwd, windowsHide: true, env: { ...process.env, ALIVE_TEST_ORIGIN: origin }, stdio: 'inherit' })
  const [code] = await once(gradle, 'exit')
  process.exitCode = code ?? 1
} finally {
  clearTimeout(timeout)
  if (server.exitCode === null) server.kill()
}
