import { test } from 'node:test'
import assert from 'node:assert/strict'
import { formatDate, formatDateTime } from '../src/utils/format.ts'
import { safeRedirect, readAdminProfile, readAdminToken, writeAdminSession } from '../src/utils/session.ts'

test('return only to internal console routes', () => {
  for (const value of ['//other.test', '/login', '/events/../login', ['invalid'], undefined, '/events/0']) {
    assert.equal(safeRedirect(value), '/dashboard')
  }
  assert.equal(safeRedirect('/events/5?status=ACTIVE'), '/events/5?status=ACTIVE')
})

test('display the original calendar day and minute', () => {
  assert.equal(formatDate('2026-03-01'), '2026-03-01')
  assert.equal(formatDateTime('2026-03-01T00:01:02.345'), '2026-03-01 00:01')
  assert.equal(formatDateTime(null), '-')
})

test('discard corrupt and expired sessions', () => {
  let value = 'not json'
  Object.defineProperty(globalThis, 'sessionStorage', { configurable: true, value: {
    getItem: () => value,
    setItem: (_, v) => { value = v },
    removeItem: () => { value = null },
  } })
  assert.equal(readAdminProfile(), null)
  assert.equal(value, null)
  const session = exp => ({
    adminId: 3, username: 'admin', displayName: '测试',
    accessToken: 'header.' + btoa(JSON.stringify({ exp })) + '.signature',
  })
  writeAdminSession(session(0))
  assert.equal(readAdminToken(), '')
  const valid = session(Date.now() / 1000 + 100)
  writeAdminSession(valid)
  assert.deepEqual(readAdminProfile(), valid)
})
