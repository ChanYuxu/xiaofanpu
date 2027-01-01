const cloud = require('wx-server-sdk')

cloud.init({
  env: cloud.DYNAMIC_CURRENT_ENV
})

const db = cloud.database()
const _ = db.command

const ACCEPTED_STATUS = ['accept', 'acceptWithAudio', 'acceptWithAlert']

exports.main = async (event = {}) => {
  const wxContext = cloud.getWXContext()
  const openid = wxContext.OPENID

  if (!openid) {
    throw new Error('missing openid')
  }

  const collection = db.collection('subscribers')
  const existing = await collection.where({ openid }).limit(1).get()
  const now = db.serverDate()

  if (event.enabled === false) {
    const payload = {
      openid,
      enabled: false,
      mealTime: event.mealTime || '08:00',
      source: event.source || 'unknown',
      updatedAt: now
    }

    if (existing.data.length) {
      await collection.doc(existing.data[0]._id).update({ data: payload })
    } else {
      await collection.add({
        data: {
          ...payload,
          createdAt: now,
          subscriptionGrants: 0
        }
      })
    }

    return { ok: true, enabled: false }
  }

  const status = event.status || ''

  if (!ACCEPTED_STATUS.includes(status)) {
    return { ok: false, reason: 'subscription_not_accepted', status }
  }

  if (!event.templateId) {
    throw new Error('missing templateId')
  }

  const payload = {
    openid,
    templateId: event.templateId,
    status,
    enabled: true,
    mealTime: event.mealTime || '08:00',
    source: event.source || 'unknown',
    updatedAt: now
  }

  if (existing.data.length) {
    await collection.doc(existing.data[0]._id).update({
      data: {
        ...payload,
        subscriptionGrants: _.inc(1)
      }
    })
  } else {
    await collection.add({
      data: {
        ...payload,
        createdAt: now,
        subscriptionGrants: 1
      }
    })
  }

  return { ok: true, enabled: true, status }
}
