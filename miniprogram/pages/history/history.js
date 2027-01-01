const { recipes } = require('../../data/recipes')
const { buildCookStats, clearLogs } = require('../../utils/cookLog')

Page({
  data: {
    totalCount: 0,
    cookDayCount: 0,
    dishCount: 0,
    topRecipe: null,
    frequencyList: [],
    recentLogs: []
  },

  onShow() {
    this.refresh()
  },

  refresh() {
    const stats = buildCookStats(recipes)
    this.setData(stats)
  },

  clearAll() {
    wx.showModal({
      title: '清空记录',
      content: '会删除本机保存的所有做菜记录，确定继续吗？',
      confirmText: '清空',
      confirmColor: '#c2410c',
      success: (res) => {
        if (!res.confirm) {
          return
        }

        clearLogs()
        this.refresh()
        wx.showToast({ title: '已清空', icon: 'success' })
      }
    })
  }
})
