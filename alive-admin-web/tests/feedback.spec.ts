import { expect, test } from '@playwright/test'

const url = 'http://127.0.0.1:18081/feedback/index.html#/'

test('guardian feedback supports three languages and records a single result in the console', async ({ page }) => {
  const errors: string[] = []
  page.on('pageerror', error => errors.push(error.message))
  await page.setViewportSize({ width: 375, height: 780 })
  const button = (name: string) => page.getByRole('button', { name, exact: true })
  await page.goto(url + '82b7ed98-40ee-42a7-8503-579118998903')
  await expect(page.getByText('链接已失效', { exact: true })).toBeVisible()
  await button('日本語').click()
  await expect(page.getByRole('heading', { name: 'このリンクは無効です' })).toBeVisible()
  await expect(button('日本語')).toHaveAttribute('aria-pressed', 'true')
  await expect(page.locator('html')).toHaveAttribute('lang', 'ja')
  await page.goto(url + '30c54802-5339-45e5-a209-a1e85e8ac013')
  await expect(page.getByText('陈安', { exact: false }).first()).toBeVisible()
  await expect(page.getByText(/日連続でチェックインがなかったため/)).toBeVisible()
  await button('連絡が取れません').click()
  await expect(page.getByRole('dialog', { name: 'まだ連絡が取れませんか？' })).toBeVisible()
  await button('送信する').click()
  await expect(page.getByRole('heading', { name: '連絡が取れないことを報告しました' })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('heading', { name: '連絡が取れないことを報告しました' })).toBeVisible()
  await expect(button('連絡が取れません')).toHaveCount(0)
  expect(await page.evaluate(() => ({ ...localStorage }))).toEqual({ 'alive.feedback.language': 'ja' })
  await button('無事を確認しました').click()
  await expect(page.getByRole('dialog', { name: 'ご本人の無事を確認できましたか？' })).toBeVisible()
  await button('キャンセル').click()
  await button('English').click()
  await expect(page.getByRole('heading', { name: 'Reported as unreachable' })).toBeVisible()
  await button('Confirmed safe').click()
  await button('Cancel').click()
  await button('简体中文').click()
  await expect(page.getByRole('heading', { name: '已反馈无法联系' })).toBeVisible()
  await button('已确认安全').click()
  await button('确认提交').click()
  await expect(page.getByRole('heading', { name: '已确认安全' })).toBeVisible()
  await button('日本語').click()
  await expect(page.getByRole('heading', { name: '無事を確認しました' })).toBeVisible()
  await expect(page.getByText('対応は完了しています。再度の報告は不要です。')).toBeVisible()
  await button('简体中文').click()
  await page.reload()
  await expect(button('无法联系')).toHaveCount(0)
  await expect(page.getByRole('heading', { name: '已确认安全' })).toBeVisible()
  expect(await page.evaluate(() => document.body.scrollWidth)).toBeLessThanOrEqual(375)
  expect(errors).toEqual([])

  const auth = await page.request.post('/api/v1/admin/auth/login', {
    data: { username: 'admin', password: 'E2E-only-example-123!' },
  })
  const result = await page.request.get('/api/v1/admin/events/1', {
    headers: { Authorization: 'Bearer ' + (await auth.json()).data.accessToken },
  })
  const event = (await result.json()).data
  expect(event.status).toBe('SAFE_CONFIRMED')
  expect(event.notifications[0]).toMatchObject({
    firstViewedAt: expect.any(String), feedbackAt: expect.any(String),
    feedbackStatus: 'SAFE_CONFIRMED', receiverTarget: '139****3333',
  })
})

test.describe('Japanese browser preference', () => {
  test.use({ locale: 'ja-JP', viewport: { width: 320, height: 700 } })

  test('retries a failed read without repeating an uncertain submission', async ({ page }) => {
    let reads = 0
    let submissions = 0
    await page.route(/\/api\/v1\/open\/events\/language-test(\/safe-confirm)?$/, route => {
      if (route.request().method() === 'POST') {
        submissions++
        return route.abort()
      }
      if (++reads === 1) return route.fulfill({ status: 503 })
      return route.fulfill({ json: {
        code: '0',
        data: {
          eventId: 7, displayName: '山田 太郎', mobileMasked: '090****4321', missedDays: 3,
          status: submissions ? 'SAFE_CONFIRMED' : 'NOTIFIED', eventDate: '2026-03-07',
          latestCheckinAt: null, recentCheckins: [],
        },
      } })
    })
    await page.goto(url + 'language-test')
    await expect(page.getByRole('group', { name: '言語を選択' })).toBeVisible()
    await expect(page.getByRole('heading', { name: '読み込めませんでした' })).toBeVisible()
    const retry = page.getByRole('button', { name: '再読み込み' })
    await retry.click()
    await expect(page.getByText('記録なし')).toBeVisible()
    await page.getByRole('button', { name: '無事を確認しました' }).click()
    await page.getByRole('button', { name: '送信する' }).click()
    await expect(page.getByRole('heading', { name: '送信結果を確認できません' })).toBeVisible()
    await retry.click()
    await expect(page.getByRole('heading', { name: '無事を確認しました' })).toBeVisible()
    expect(submissions).toBe(1)
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320)
  })

  test('allows language changes when persistent storage is blocked', async ({ page }) => {
    await page.addInitScript(() => {
      Object.defineProperty(window, 'localStorage', { get() { throw new DOMException('Blocked', 'SecurityError') } })
    })
    await page.goto(url)
    await expect(page.getByRole('heading', { name: 'このリンクは無効です' })).toBeVisible()
    await page.getByRole('button', { name: 'English' }).click()
    await expect(page.getByRole('heading', { name: 'Link unavailable' })).toBeVisible()
  })
})
