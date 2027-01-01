#!/usr/bin/env node

const { recipes } = require('../miniprogram/data/recipes')

const TOKEN_URL = 'https://api.weixin.qq.com/cgi-bin/token'
const SEND_URL = 'https://api.weixin.qq.com/cgi-bin/message/template/send'

const args = new Set(process.argv.slice(2))
const isDryRun = args.has('--dry-run')

main().catch((error) => {
  console.error(error.message || error)
  process.exit(1)
})

async function main() {
  const now = getChinaDateParts(new Date())
  const recipe = pickDailyRecipe(now)
  if (isDryRun) {
    const preview = buildMessagePayload('OPENID_FOR_PREVIEW', 'TEMPLATE_ID_FOR_PREVIEW', recipe, now)
    console.log(JSON.stringify({ dryRun: true, date: now.dateKey, recipe, payloads: [preview] }, null, 2))
    return
  }

  assertEnv()
  const openids = parseOpenids(process.env.WECHAT_TEST_OPENIDS || process.env.WECHAT_TEST_OPENID || '')
  const templateId = process.env.WECHAT_TEST_TEMPLATE_ID
  const accessToken = await getAccessToken()
  let sent = 0
  for (const openid of openids) {
    await sendTemplateMessage(accessToken, buildMessagePayload(openid, templateId, recipe, now))
    sent++
  }

  console.log(JSON.stringify({ ok: true, date: now.dateKey, recipe: recipe.name, sent }))
}

function assertEnv() {
  const missing = [
    'WECHAT_TEST_APP_ID',
    'WECHAT_TEST_APP_SECRET',
    'WECHAT_TEST_TEMPLATE_ID'
  ].filter((name) => !process.env[name])

  if (!process.env.WECHAT_TEST_OPENIDS && !process.env.WECHAT_TEST_OPENID) {
    missing.push('WECHAT_TEST_OPENIDS')
  }

  if (missing.length) {
    throw new Error(`Missing environment variable(s): ${missing.join(', ')}`)
  }
}

async function getAccessToken() {
  const url = new URL(TOKEN_URL)
  url.searchParams.set('grant_type', 'client_credential')
  url.searchParams.set('appid', process.env.WECHAT_TEST_APP_ID)
  url.searchParams.set('secret', process.env.WECHAT_TEST_APP_SECRET)

  const data = await fetchJson(url)

  if (!data.access_token) {
    throw new Error(`WeChat token request failed (code ${errorCode(data)})`)
  }

  return data.access_token
}

async function sendTemplateMessage(accessToken, payload) {
  const url = new URL(SEND_URL)
  url.searchParams.set('access_token', accessToken)

  const data = await fetchJson(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  })

  if (data.errcode !== 0) {
    throw new Error(`WeChat delivery failed (code ${errorCode(data)})`)
  }
}

function errorCode(data) {
  return Number.isInteger(data.errcode) ? data.errcode : 'unknown'
}

async function fetchJson(url, options) {
  // Endpoints carry credentials in their query string; never log URLs or response bodies.
  try {
    const response = await fetch(url, options)
    return await response.json()
  } catch {
    throw new Error('WeChat request failed or returned invalid JSON')
  }
}

function buildMessagePayload(openid, templateId, recipe, now) {
  const payload = {
    touser: openid,
    template_id: templateId,
    data: {
      first: {
        value: `今天是 ${now.dateLabel}，给你推荐一道家常菜。`,
        color: '#167a4a'
      },
      recipe: {
        value: recipe.name,
        color: '#2f332f'
      },
      cookTime: {
        value: recipe.cookTime,
        color: '#746f66'
      },
      difficulty: {
        value: recipe.difficulty,
        color: '#746f66'
      },
      summary: {
        value: truncate(recipe.summary, 60),
        color: '#2f332f'
      },
      tip: {
        value: truncate(recipe.tip, 80),
        color: '#65533a'
      },
      remark: {
        value: '打开小饭谱，今天就不用纠结吃什么了。',
        color: '#167a4a'
      }
    }
  }

  if (!isDryRun && process.env.WECHAT_TARGET_URL) {
    payload.url = process.env.WECHAT_TARGET_URL
  }

  return payload
}

function pickDailyRecipe(now) {
  const index = now.dayOfYear % recipes.length
  return recipes[index]
}

function getChinaDateParts(date) {
  const chinaDate = new Date(date.getTime() + 8 * 60 * 60 * 1000)
  const year = chinaDate.getUTCFullYear()
  const month = chinaDate.getUTCMonth() + 1
  const day = chinaDate.getUTCDate()
  const dayStart = Date.UTC(year, 0, 0)
  const today = Date.UTC(year, month - 1, day)
  const dayOfYear = Math.floor((today - dayStart) / 86400000)

  return {
    dateKey: `${year}-${pad(month)}-${pad(day)}`,
    dateLabel: `${month}月${day}日`,
    dayOfYear
  }
}

function parseOpenids(value) {
  return String(value)
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

function truncate(value, maxLength) {
  const text = String(value || '')
  return text.length > maxLength ? text.slice(0, maxLength) : text
}

function pad(value) {
  return String(value).padStart(2, '0')
}
