'use strict'

const translations = {
  'zh-CN': {
    language: '选择语言',
    notice: '安全守护通知',
    loading: '正在加载…',
    submitting: '正在提交…',
    pending: '请确认对方是否安全',
    reported: '已反馈无法联系',
    waiting: '尚未联系到对方',
    closed: '事件已关闭',
    safe: '已确认安全',
    unreachable: '无法联系',
    reason: days => `触发预警时，已连续 ${days} 天未签到。`,
    date: '预警日期',
    latest: '最近签到',
    none: '暂无记录',
    history: '查看近期签到时间',
    check: '请先尝试联系对方，再根据实际情况反馈。',
    followUp: '此事件仍待跟进。如果之后确认对方安全，可以在这里更新反馈。',
    done: '事件已处理，无需再次提交。',
    questionSafe: '确定对方已经安全？',
    questionUnreachable: '确认仍然无法联系对方？',
    effectSafe: '请在核实对方安全后再提交。提交后，此次预警将结束，无法撤销。',
    effectUnreachable: '系统会记录无法联系的情况，供管理员跟进。之后仍可确认安全。',
    cancel: '取消',
    submit: '确认提交',
    invalid: '链接已失效',
    reopen: '请检查通知链接是否完整或已过期，并从最新通知中重新打开。',
    unavailable: '暂时无法加载',
    network: '请检查网络连接，稍后重新加载。',
    uncertain: '提交结果暂时未知',
    verify: '请重新加载，核对当前事件状态后再操作。',
    reload: '重新加载',
    privacy: '此链接包含个人信息，请勿转发。系统会记录首次查看时间、反馈结果和反馈时间。Alive 不提供紧急救援服务。',
  },
  ja: {
    language: '言語を選択',
    notice: '安否確認のお知らせ',
    loading: '読み込み中…',
    submitting: '送信中…',
    pending: '安否をご確認ください',
    reported: '連絡が取れないことを報告しました',
    waiting: 'まだ連絡が取れていません',
    closed: 'この通知は終了しました',
    safe: '無事を確認しました',
    unreachable: '連絡が取れません',
    reason: days => `${days}日連続でチェックインがなかったため、お知らせしました。`,
    date: '通知日',
    latest: '最終チェックイン',
    none: '記録なし',
    history: '最近のチェックイン履歴',
    check: 'まずご本人に連絡を取り、結果をお知らせください。',
    followUp: '引き続き安否の確認が必要です。無事を確認できたら、こちらから再度ご報告ください。',
    done: '対応は完了しています。再度の報告は不要です。',
    questionSafe: 'ご本人の無事を確認できましたか？',
    questionUnreachable: 'まだ連絡が取れませんか？',
    effectSafe: '無事を確認できた場合のみ送信してください。送信すると今回の安否確認は終了し、取り消せません。',
    effectUnreachable: '管理者が状況を確認できるよう、連絡が取れないことを記録します。後から無事を報告することもできます。',
    cancel: 'キャンセル',
    submit: '送信する',
    invalid: 'このリンクは無効です',
    reopen: 'リンクが不完全か、有効期限が切れています。最新の通知から開き直してください。',
    unavailable: '読み込めませんでした',
    network: '通信環境を確認し、しばらくしてから再読み込みしてください。',
    uncertain: '送信結果を確認できません',
    verify: '再読み込みして、現在の状況を確認してから操作してください。',
    reload: '再読み込み',
    privacy: '個人情報が含まれるため、リンクを転送しないでください。初回の閲覧日時、報告内容と日時が記録されます。Alive は緊急救助サービスを提供していません。',
  },
  en: {
    language: 'Choose language',
    notice: 'Safety alert',
    loading: 'Loading…',
    submitting: 'Submitting…',
    pending: 'Are they safe?',
    reported: 'Reported as unreachable',
    waiting: 'Contact not yet established',
    closed: 'Alert closed',
    safe: 'Confirmed safe',
    unreachable: 'Unable to reach them',
    reason: days => `They missed ${days} consecutive daily check-in${days === 1 ? '' : 's'} before this alert.`,
    date: 'Alert date',
    latest: 'Last check-in',
    none: 'No record',
    history: 'Recent check-in times',
    check: 'Please try to contact them before reporting their status.',
    followUp: 'This alert remains open. You can return here to confirm their safety later.',
    done: 'This alert has been resolved. No further action is needed.',
    questionSafe: 'Have you verified that they are safe?',
    questionUnreachable: 'Still unable to reach them?',
    effectSafe: 'Only submit if you have verified their safety. This will resolve the alert and cannot be undone.',
    effectUnreachable: 'Your report will be recorded for an administrator to follow up. You can still confirm safety later.',
    cancel: 'Cancel',
    submit: 'Submit',
    invalid: 'Link unavailable',
    reopen: 'The link may be incomplete or expired. Please reopen it from the latest notification.',
    unavailable: 'Unable to load the alert',
    network: 'Check your connection and try again.',
    uncertain: 'Submission not verified',
    verify: 'Reload to check the latest status before taking further action.',
    reload: 'Reload',
    privacy: 'This link contains private information. Do not forward it. Your first visit, response and response time are recorded. Alive does not provide emergency response services.',
  },
}

const byId = id => document.getElementById(id)
const dialog = byId('confirmation')
const languageKey = 'alive.feedback.language'
const languageButtons = document.querySelectorAll('#languages button')

function preferredLanguage() {
  try {
    const saved = localStorage.getItem(languageKey)
    if (Object.hasOwn(translations, saved)) return saved
  } catch {
    // Private browsing can block storage. Keep language switching available.
  }
  for (const locale of navigator.languages || [navigator.language]) {
    const code = locale.toLowerCase().split('-')[0]
    if (code === 'zh') return 'zh-CN'
    if (code === 'ja' || code === 'en') return code
  }
  return 'zh-CN'
}

const states = ['PENDING_TRIGGER', 'TRIGGERED', 'NOTIFIED', 'UNREACHABLE', 'SAFE_CONFIRMED', 'CLOSED']
const errors = { invalid: 'reopen', unavailable: 'network', uncertain: 'verify' }
let language = preferredLanguage()
let phase = 'loading'
let detail
let action
let request

// These are local backend times. Parsing as browser-local Date values could shift a calendar day.
const timestamp = value => value.slice(0, 16).replace('T', ' ')

function render() {
  const t = translations[language]
  document.documentElement.lang = language
  document.title = t.notice + ' · Alive'
  byId('languages').setAttribute('aria-label', t.language)
  for (const button of languageButtons) {
    button.setAttribute('aria-pressed', String(button.lang === language))
  }
  for (const element of document.querySelectorAll('[data-text]')) {
    element.textContent = t[element.dataset.text]
  }

  byId('event').hidden = phase !== 'ready'
  byId('retry').hidden = phase !== 'unavailable' && phase !== 'uncertain'
  byId('error').hidden = !errors[phase]
  byId('error').textContent = t[errors[phase]] || ''
  if (phase !== 'ready') {
    document.querySelector('main').dataset.state = phase
    byId('title').textContent = t[phase]
    byId('name').textContent = ''
    byId('mobile').textContent = ''
    byId('reason').textContent = ''
    byId('date').textContent = ''
    byId('latest').textContent = ''
    byId('entries').replaceChildren()
    return
  }

  const safe = detail.status === 'SAFE_CONFIRMED'
  const done = safe || detail.status === 'CLOSED'
  const reported = detail.feedbackStatus === 'UNREACHABLE'
  const unreachable = detail.status === 'UNREACHABLE'
  document.querySelector('main').dataset.state = done ? 'done' : 'waiting'
  byId('title').textContent = done ? (safe ? t.safe : t.closed)
    : reported ? t.reported : unreachable ? t.waiting : t.pending
  byId('name').textContent = detail.displayName
  byId('mobile').textContent = detail.mobileMasked
  byId('reason').textContent = t.reason(detail.missedDays)
  byId('date').textContent = detail.eventDate
  byId('latest').textContent = detail.latestCheckinAt ? timestamp(detail.latestCheckinAt) : t.none
  byId('guidance').textContent = done ? t.done : reported ? t.followUp : t.check
  byId('actions').hidden = done
  byId('unreachable').hidden = reported
  const entries = detail.recentCheckins.map(item => {
    const li = document.createElement('li')
    li.textContent = timestamp(item.checkinTime)
    return li
  })
  byId('history').hidden = entries.length === 0
  byId('entries').replaceChildren(...entries)
}

async function refresh(feedback = '') {
  request?.abort()
  request = null
  if (dialog.open) dialog.close()
  phase = feedback ? 'submitting' : 'loading'
  if (!feedback) detail = null
  render()

  const token = location.hash.slice(1).replace(/^\//, '')
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(token)) {
    phase = 'invalid'
    render()
    return
  }

  const controller = new AbortController()
  request = controller
  const timeout = setTimeout(() => controller.abort(), 15000)
  try {
    const response = await fetch('/api/v1/open/events/' + token + feedback, {
      method: feedback ? 'POST' : 'GET',
      headers: { Accept: 'application/json' },
      signal: controller.signal,
      mode: 'same-origin',
      redirect: 'error',
      credentials: 'omit',
      referrerPolicy: 'no-referrer',
      cache: 'no-store',
    })
    if (request !== controller) return
    if ([400, 403, 404, 410].includes(response.status)) {
      phase = 'invalid'
      detail = null
      return
    }
    if (!response.ok) throw new Error()
    const { code, data } = await response.json()
    if (request !== controller) return
    if (code !== '0' || !states.includes(data?.status)) throw new Error()
    if (feedback) {
      if (data.eventId !== detail.eventId) throw new Error()
      detail.status = data.status
      if (feedback === '/unreachable' && data.status === 'UNREACHABLE') detail.feedbackStatus = data.status
    } else {
      if (typeof data.displayName !== 'string' || typeof data.eventDate !== 'string' ||
          !Number.isInteger(data.missedDays) ||
          (data.latestCheckinAt != null && typeof data.latestCheckinAt !== 'string') ||
          !Array.isArray(data.recentCheckins) ||
          data.recentCheckins.some(item => typeof item?.checkinTime !== 'string')) throw new Error()
      detail = data
    }
    phase = 'ready'
  } catch {
    if (request !== controller) return
    detail = null
    phase = feedback ? 'uncertain' : 'unavailable'
  } finally {
    clearTimeout(timeout)
    if (request === controller) {
      request = null
      render()
      if (feedback) byId('title').focus()
    }
  }
}

function confirmAction(safe) {
  if (phase !== 'ready' || dialog.open || byId('actions').hidden) return
  const t = translations[language]
  action = safe ? '/safe-confirm' : '/unreachable'
  byId('question').textContent = safe ? t.questionSafe : t.questionUnreachable
  byId('consequence').textContent = safe ? t.effectSafe : t.effectUnreachable
  dialog.showModal()
}

for (const button of languageButtons) {
  button.onclick = () => {
    language = button.lang
    try {
      localStorage.setItem(languageKey, language)
    } catch {
      // Retain the in-memory choice if persistence is unavailable.
    }
    render()
  }
}
byId('retry').onclick = () => refresh()
byId('safe').onclick = () => confirmAction(true)
byId('unreachable').onclick = () => confirmAction(false)
byId('cancel').onclick = () => dialog.close()
byId('submit').onclick = () => {
  if (dialog.open && phase === 'ready') refresh(action)
}
window.addEventListener('hashchange', () => refresh())
window.addEventListener('pageshow', event => { if (event.persisted) refresh() })
refresh()
