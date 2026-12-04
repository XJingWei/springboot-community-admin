const lookup = selector => document.querySelector(selector)
const filter = lookup('#filter')
const queue = lookup('#queue')
const more = lookup('#more')
const feedback = lookup('#feedback')
const newReport = lookup('#new-report')
const review = lookup('#review')
const labels = { PENDING: '待处理', RESOLVED: '已处理', DISMISSED: '已驳回' }
let selected = null
let cursor = null
let queueRevision = 0
let detailRevision = 0

async function api(path, body) {
  const response = await fetch('/api/reports' + path, body ? {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  } : undefined)
  if (response.ok) return response.json()
  const problem = await response.json().catch(() => ({}))
  const error = new Error(response.status === 409 ? '该举报已被处理，请查看最新结果。' : problem.detail || '请求失败')
  error.status = response.status
  throw error
}

function message(text, error = false) {
  feedback.textContent = text
  feedback.classList.toggle('error', error)
}

function updateSelection() {
  for (const button of queue.querySelectorAll('button')) {
    button.setAttribute('aria-pressed', String(Number(button.dataset.id) === selected?.id))
  }
}

async function loadQueue(reset = true) {
  const revision = ++queueRevision
  const params = new URLSearchParams({ limit: '12' })
  if (filter.value) params.set('state', filter.value)
  if (!reset && cursor) params.set('before', cursor)
  more.disabled = true
  try {
    const page = await api('?' + params)
    if (revision !== queueRevision) return
    if (reset) queue.replaceChildren()
    for (const report of page.items) {
      const item = document.createElement('li')
      const button = document.createElement('button')
      button.type = 'button'
      button.dataset.id = report.id
      button.textContent = report.subject + ' · ' + labels[report.state]
      button.addEventListener('click', () => loadReport(report.id))
      item.append(button)
      queue.append(item)
    }
    cursor = page.nextCursor
    more.hidden = !cursor
    lookup('#empty-queue').hidden = queue.children.length !== 0
    updateSelection()
  } catch (error) {
    if (revision === queueRevision) message(error.message, true)
  } finally {
    if (revision === queueRevision) more.disabled = false
  }
}

async function loadReport(id) {
  const revision = ++detailRevision
  try {
    const [report, history] = await Promise.all([api('/' + id), api('/' + id + '/history')])
    if (revision !== detailRevision) return
    if (selected?.id !== id) review.reset()
    selected = report
    lookup('#subject').textContent = report.subject
    lookup('#summary').textContent = report.sourceRef + ' · ' + labels[report.state]
    lookup('#reason').textContent = report.reason
    lookup('#empty-detail').hidden = true
    lookup('#detail').hidden = false
    review.hidden = report.state !== 'PENDING'
    lookup('#empty-history').hidden = history.length > 0
    lookup('#history').replaceChildren(...history.map(event => {
      const item = document.createElement('li')
      item.textContent = event.reviewer + ' · ' + labels[event.newState] + ' · ' +
        new Date(event.occurredAt).toLocaleString() + '\n' + event.note
      return item
    }))
    updateSelection()
  } catch (error) {
    if (revision === detailRevision) message(error.message, true)
  }
}

async function submit(form, operation) {
  const button = form.querySelector('button[type="submit"]')
  if (button.disabled) return
  button.disabled = true
  message('')
  try {
    const fields = Object.fromEntries(new FormData(form))
    await operation(fields)
  } catch (error) {
    message(error.message, true)
  } finally { button.disabled = false }
}

newReport.addEventListener('submit', event => {
  event.preventDefault()
  submit(newReport, async fields => {
    const report = await api('', fields)
    newReport.reset()
    filter.value = 'PENDING'
    await Promise.all([loadQueue(), loadReport(report.id)])
    message('举报已录入。')
  })
})

review.addEventListener('submit', event => {
  event.preventDefault()
  if (!selected) return
  const { id, version } = selected
  submit(review, async fields => {
    try { await api('/' + id + '/decisions', { ...fields, version }) }
    catch (error) {
      if (error.status === 409) await Promise.all([loadReport(id), loadQueue()])
      throw error
    }
    await Promise.all([loadReport(id), loadQueue()])
    message('审核结果和记录已保存。')
  })
})

filter.addEventListener('change', () => loadQueue())
more.addEventListener('click', () => loadQueue(false))
loadQueue()
