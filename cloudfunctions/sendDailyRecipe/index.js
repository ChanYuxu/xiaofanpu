const cloud = require('wx-server-sdk')
const fallbackRecipes = require('./recipes')

cloud.init({
  env: cloud.DYNAMIC_CURRENT_ENV
})

const db = cloud.database()
const _ = db.command

const DEFAULT_TEMPLATE_ID = process.env.DAILY_RECIPE_TEMPLATE_ID || ''
const MINIPROGRAM_STATE = process.env.MINIPROGRAM_STATE || 'formal'
const SUBSCRIPTION_MODE = process.env.SUBSCRIPTION_MODE || 'one-time'
const SEND_WINDOW_MINUTES = Number(process.env.SEND_WINDOW_MINUTES || 5)

exports.main = async () => {
  const now = getChinaTimeParts(new Date())
  const subscribers = await loadSubscribers()
  const dueSubscribers = subscribers.filter((subscriber) => {
    return subscriber.enabled !== false && isDueNow(subscriber.mealTime || '08:00', now.minutesOfDay)
  })

  if (!dueSubscribers.length) {
    return {
      ok: true,
      date: now.dateKey,
      due: 0,
      sent: 0,
      failed: 0,
      skipped: subscribers.length
    }
  }

  const recipe = await pickDailyRecipe(now.dateKey)
  const result = {
    ok: true,
    date: now.dateKey,
    recipeId: recipe.id || recipe._id || '',
    due: dueSubscribers.length,
    sent: 0,
    failed: 0,
    skipped: 0
  }

  for (const subscriber of dueSubscribers) {
    const sendResult = await sendToSubscriber(subscriber, recipe, now)
    result[sendResult.status] += 1
  }

  return result
}

async function loadSubscribers() {
  const collection = db.collection('subscribers')
  const all = []
  let skip = 0

  while (true) {
    const batch = await collection.where({ enabled: true }).skip(skip).limit(100).get()
    all.push(...batch.data)

    if (batch.data.length < 100) {
      break
    }

    skip += 100
  }

  return all
}

async function sendToSubscriber(subscriber, recipe, now) {
  const templateId = subscriber.templateId || DEFAULT_TEMPLATE_ID

  if (!templateId) {
    return { openid: subscriber.openid, status: 'skipped', reason: 'missing_template_id' }
  }

  if (SUBSCRIPTION_MODE !== 'long-term' && Number(subscriber.subscriptionGrants || 0) <= 0) {
    return { openid: subscriber.openid, status: 'skipped', reason: 'no_one_time_grant' }
  }

  const dedupeKey = `${now.dateKey}:${subscriber.openid}:${templateId}`
  const existed = await db.collection('pushLogs').where({ dedupeKey, status: 'sent' }).limit(1).get()

  if (existed.data.length) {
    return { openid: subscriber.openid, status: 'skipped', reason: 'already_sent_today' }
  }

  try {
    const response = await cloud.openapi.subscribeMessage.send({
      touser: subscriber.openid,
      templateId,
      page: `pages/detail/detail?id=${recipe.id || recipe._id || ''}`,
      miniprogramState: MINIPROGRAM_STATE,
      lang: 'zh_CN',
      data: buildTemplateData(recipe, now)
    })

    await db.collection('pushLogs').add({
      data: {
        dedupeKey,
        openid: subscriber.openid,
        templateId,
        recipeId: recipe.id || recipe._id || '',
        status: 'sent',
        response,
        createdAt: db.serverDate()
      }
    })

    await updateSubscriberAfterSuccess(subscriber)

    return { openid: subscriber.openid, status: 'sent', response }
  } catch (error) {
    await db.collection('pushLogs').add({
      data: {
        dedupeKey,
        openid: subscriber.openid,
        templateId,
        recipeId: recipe.id || recipe._id || '',
        status: 'failed',
        error: normalizeError(error),
        createdAt: db.serverDate()
      }
    })

    return { openid: subscriber.openid, status: 'failed', error: normalizeError(error) }
  }
}

async function updateSubscriberAfterSuccess(subscriber) {
  const data = {
    lastSentAt: db.serverDate()
  }

  if (SUBSCRIPTION_MODE !== 'long-term') {
    data.subscriptionGrants = _.inc(-1)

    if (Number(subscriber.subscriptionGrants || 0) <= 1) {
      data.enabled = false
    }
  }

  await db.collection('subscribers').doc(subscriber._id).update({ data })
}

async function pickDailyRecipe(dateKey) {
  try {
    const collection = db.collection('recipes')
    const countResult = await collection.count()
    const total = countResult.total || 0

    if (total > 0) {
      const index = positiveHash(dateKey) % total
      const recipeResult = await collection.skip(index).limit(1).get()

      if (recipeResult.data.length) {
        return recipeResult.data[0]
      }
    }
  } catch (error) {
    console.warn('pickDailyRecipe fallback', error)
  }

  return fallbackRecipes[positiveHash(dateKey) % fallbackRecipes.length]
}

function buildTemplateData(recipe, now) {
  // 按你实际申请到的模板关键词调整这些字段名和类型。
  return {
    thing1: { value: truncate(recipe.name, 20) },
    thing2: { value: truncate(recipe.summary || '今日家常菜推荐', 20) },
    time3: { value: now.dateLabel },
    thing4: { value: truncate(recipe.cookTime || '30 分钟内', 20) },
    phrase5: { value: truncate(recipe.difficulty || '家常', 5) }
  }
}

function getChinaTimeParts(date) {
  const chinaDate = new Date(date.getTime() + 8 * 60 * 60 * 1000)
  const year = chinaDate.getUTCFullYear()
  const month = chinaDate.getUTCMonth() + 1
  const day = chinaDate.getUTCDate()
  const hour = chinaDate.getUTCHours()
  const minute = chinaDate.getUTCMinutes()

  return {
    dateKey: `${year}-${pad(month)}-${pad(day)}`,
    dateLabel: `${month}月${day}日`,
    minutesOfDay: hour * 60 + minute
  }
}

function isDueNow(mealTime, minutesOfDay) {
  const target = parseMealTime(mealTime)

  if (target === null) {
    return false
  }

  const diff = minutesOfDay - target
  return diff >= 0 && diff < SEND_WINDOW_MINUTES
}

function parseMealTime(mealTime) {
  const match = String(mealTime || '').match(/^(\d{1,2}):(\d{2})$/)

  if (!match) {
    return null
  }

  const hour = Number(match[1])
  const minute = Number(match[2])

  if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
    return null
  }

  return hour * 60 + minute
}

function truncate(value, maxLength) {
  const text = String(value || '')
  return text.length > maxLength ? text.slice(0, maxLength) : text
}

function positiveHash(value) {
  let hash = 0
  const text = String(value)

  for (let index = 0; index < text.length; index += 1) {
    hash = ((hash << 5) - hash + text.charCodeAt(index)) | 0
  }

  return Math.abs(hash)
}

function normalizeError(error) {
  if (!error) {
    return { message: 'unknown error' }
  }

  return {
    message: error.message || String(error),
    errCode: error.errCode,
    errMsg: error.errMsg
  }
}

function pad(value) {
  return String(value).padStart(2, '0')
}
