const JSON_HEADERS = {
  'content-type': 'application/json; charset=utf-8',
  'access-control-allow-origin': '*',
  'access-control-allow-methods': 'GET,POST,DELETE,OPTIONS',
  'access-control-allow-headers': 'authorization,content-type'
}

export default {
  async fetch(request, env) {
    if (request.method === 'OPTIONS') {
      return new Response(null, { headers: JSON_HEADERS })
    }

    const url = new URL(request.url)

    try {
      if (url.pathname === '/health') {
        return json({ ok: true, app: env.APP_NAME || '小饭谱' })
      }

      if (url.pathname === '/api/recipes' && request.method === 'GET') {
        return getRecipes(env)
      }

      if (url.pathname === '/api/today' && request.method === 'GET') {
        return getTodayRecipe(env)
      }

      if (url.pathname === '/api/cook-logs' && request.method === 'GET') {
        assertAuthorized(request, env)
        return getCookLogs(request, env)
      }

      if (url.pathname === '/api/cook-logs' && request.method === 'POST') {
        assertAuthorized(request, env)
        return createCookLog(request, env)
      }

      if (url.pathname === '/api/cook-logs' && request.method === 'DELETE') {
        assertAuthorized(request, env)
        return deleteCookLog(request, env)
      }

      if (url.pathname === '/api/stats' && request.method === 'GET') {
        assertAuthorized(request, env)
        return getStats(env)
      }

      return json({ ok: false, error: 'not_found' }, 404)
    } catch (error) {
      const status = error.status || 500
      return json({ ok: false, error: error.message || 'internal_error' }, status)
    }
  }
}

async function getRecipes(env) {
  const { results } = await env.DB.prepare(
    'SELECT id, name, summary, cook_time AS cookTime, difficulty, tip FROM recipes ORDER BY created_at ASC'
  ).all()

  return json({ ok: true, recipes: results })
}

async function getTodayRecipe(env) {
  const { results } = await env.DB.prepare(
    'SELECT id, name, summary, cook_time AS cookTime, difficulty, tip FROM recipes ORDER BY created_at ASC'
  ).all()

  if (!results.length) {
    return json({ ok: false, error: 'no_recipes' }, 404)
  }

  const now = getChinaDateParts(new Date())
  const recipe = results[now.dayOfYear % results.length]

  return json({ ok: true, date: now.dateKey, recipe })
}

async function getCookLogs(request, env) {
  const url = new URL(request.url)
  const limit = clampLimit(url.searchParams.get('limit'), 100)
  const cursor = url.searchParams.get('cursor')
  let before = []
  if (cursor) {
    try {
      before = JSON.parse(cursor)
    } catch {
      return json({ ok: false, error: 'invalid_cursor' }, 400)
    }
    if (!Array.isArray(before) || before.length !== 3 || !before.every(v => typeof v === 'string')) {
      return json({ ok: false, error: 'invalid_cursor' }, 400)
    }
  }

  // A day can span pages and several dishes can have the same creation timestamp.
  const { results } = await env.DB.prepare(
    `SELECT id, date, recipe_id AS recipeId, recipe_name AS recipeName, status, source, created_at AS createdAt
     FROM cook_logs
     ${cursor ? 'WHERE (date, created_at, id) < (?, ?, ?)' : ''}
     ORDER BY date DESC, created_at DESC, id DESC
     LIMIT ?`
  ).bind(...before, limit + 1).all()

  const logs = results.slice(0, limit)
  const last = logs[logs.length - 1]
  const nextCursor = results.length > limit ? JSON.stringify([last.date, last.createdAt, last.id]) : ''
  return json({ ok: true, logs, nextCursor })
}

async function createCookLog(request, env) {
  const body = await request.json().catch(() => null)

  if (!body || !body.recipeId || !body.recipeName) {
    return json({ ok: false, error: 'recipeId_and_recipeName_required' }, 400)
  }

  const now = getChinaDateParts(new Date())
  const date = normalizeDate(body.date) || now.dateKey
  const id = `${date}-${body.recipeId}-${body.status || 'cooked'}`

  const result = await env.DB.prepare(
    `INSERT OR IGNORE INTO cook_logs
      (id, date, recipe_id, recipe_name, status, source)
     VALUES (?, ?, ?, ?, ?, ?)`
  )
    .bind(
      id,
      date,
      String(body.recipeId),
      String(body.recipeName),
      String(body.status || 'cooked'),
      String(body.source || 'android')
    )
    .run()

  return json({
    ok: true,
    inserted: result.meta.changes > 0,
    log: {
      id,
      date,
      recipeId: String(body.recipeId),
      recipeName: String(body.recipeName),
      status: String(body.status || 'cooked'),
      source: String(body.source || 'android')
    }
  })
}

async function deleteCookLog(request, env) {
  const url = new URL(request.url)
  const recipeId = url.searchParams.get('recipeId')

  if (!recipeId) {
    return json({ ok: false, error: 'recipeId_required' }, 400)
  }

  const now = getChinaDateParts(new Date())
  const date = normalizeDate(url.searchParams.get('date')) || now.dateKey
  const status = String(url.searchParams.get('status') || 'cooked')
  const id = `${date}-${recipeId}-${status}`

  const result = await env.DB.prepare('DELETE FROM cook_logs WHERE id = ?')
    .bind(id)
    .run()

  return json({
    ok: true,
    deleted: result.meta.changes > 0,
    id,
    date,
    recipeId: String(recipeId),
    status
  })
}

async function getStats(env) {
  const summary = await env.DB.prepare(
    `SELECT
       COUNT(*) AS totalCount,
       COUNT(DISTINCT date) AS cookDayCount,
       COUNT(DISTINCT recipe_id) AS dishCount
     FROM cook_logs
     WHERE status = 'cooked'`
  ).first()

  const { results: frequency } = await env.DB.prepare(
    `SELECT
       recipe_id AS recipeId,
       recipe_name AS recipeName,
       COUNT(*) AS count,
       MAX(date) AS lastDate
     FROM cook_logs
     WHERE status = 'cooked'
     GROUP BY recipe_id, recipe_name
     ORDER BY count DESC, lastDate DESC`
  ).all()

  const { results: recent } = await env.DB.prepare(
    `SELECT
       date,
       recipe_id AS recipeId,
       recipe_name AS recipeName,
       status,
       created_at AS createdAt
     FROM cook_logs
     ORDER BY date DESC, created_at DESC
     LIMIT 30`
  ).all()

  return json({
    ok: true,
    totalCount: summary.totalCount || 0,
    cookDayCount: summary.cookDayCount || 0,
    dishCount: summary.dishCount || 0,
    topRecipe: frequency[0] || null,
    frequency,
    recent
  })
}

function assertAuthorized(request, env) {
  if (!env.API_TOKEN?.trim()) {
    const error = new Error('api_token_not_configured')
    error.status = 503
    throw error
  }

  const header = request.headers.get('authorization') || ''
  const expected = `Bearer ${env.API_TOKEN}`

  if (header !== expected) {
    const error = new Error('unauthorized')
    error.status = 401
    throw error
  }
}

function getChinaDateParts(date) {
  const chinaDate = new Date(date.getTime() + 8 * 60 * 60 * 1000)
  const year = chinaDate.getUTCFullYear()
  const month = chinaDate.getUTCMonth() + 1
  const day = chinaDate.getUTCDate()
  const dayStart = Date.UTC(year, 0, 0)
  const today = Date.UTC(year, month - 1, day)

  return {
    dateKey: `${year}-${pad(month)}-${pad(day)}`,
    dayOfYear: Math.floor((today - dayStart) / 86400000)
  }
}

function normalizeDate(value) {
  const text = String(value || '')
  return /^\d{4}-\d{2}-\d{2}$/.test(text) ? text : ''
}

function clampLimit(value, fallback) {
  const limit = Number(value || fallback)

  if (!Number.isFinite(limit)) {
    return fallback
  }

  return Math.max(1, Math.min(Math.floor(limit), 1000))
}

function pad(value) {
  return String(value).padStart(2, '0')
}

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: JSON_HEADERS
  })
}
