const STORAGE_KEY = 'cookLogs'

function getDateKey(date = new Date()) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function readLogs() {
  const logs = wx.getStorageSync(STORAGE_KEY)
  return Array.isArray(logs) ? logs : []
}

function writeLogs(logs) {
  wx.setStorageSync(STORAGE_KEY, logs)
}

function addCookLog(recipe, date = new Date()) {
  const logs = readLogs()
  const dateKey = getDateKey(date)
  const existed = logs.some((log) => log.dateKey === dateKey && log.recipeId === recipe.id)

  if (existed) {
    return { added: false, reason: 'duplicate', dateKey, logs }
  }

  const log = {
    id: `${dateKey}-${recipe.id}-${Date.now()}`,
    dateKey,
    recipeId: recipe.id,
    recipeName: recipe.name,
    cookTime: recipe.cookTime,
    difficulty: recipe.difficulty,
    createdAt: date.getTime()
  }

  const nextLogs = [log, ...logs]
  writeLogs(nextLogs)

  return { added: true, dateKey, log, logs: nextLogs }
}

function clearLogs() {
  writeLogs([])
}

function buildCookStats(recipes = []) {
  const logs = readLogs()
  const recipeMap = recipes.reduce((map, recipe) => {
    map[recipe.id] = recipe
    return map
  }, {})
  const frequencyMap = logs.reduce((map, log) => {
    const key = log.recipeId
    const recipe = recipeMap[key]

    if (!map[key]) {
      map[key] = {
        recipeId: key,
        recipeName: log.recipeName || (recipe && recipe.name) || '未命名菜谱',
        count: 0,
        lastDate: log.dateKey
      }
    }

    map[key].count += 1

    if (log.dateKey > map[key].lastDate) {
      map[key].lastDate = log.dateKey
    }

    return map
  }, {})

  const frequencyList = Object.keys(frequencyMap)
    .map((key) => frequencyMap[key])
    .sort((left, right) => right.count - left.count || right.lastDate.localeCompare(left.lastDate))

  const cookDayCount = logs.reduce((days, log) => {
    if (log.dateKey) {
      days.add(log.dateKey)
    }

    return days
  }, new Set()).size

  const recentLogs = logs
    .slice()
    .sort((left, right) => right.createdAt - left.createdAt)
    .slice(0, 30)

  return {
    logs,
    recentLogs,
    frequencyList,
    totalCount: logs.length,
    cookDayCount,
    dishCount: frequencyList.length,
    topRecipe: frequencyList[0] || null
  }
}

module.exports = {
  addCookLog,
  buildCookStats,
  clearLogs,
  getDateKey,
  readLogs
}
