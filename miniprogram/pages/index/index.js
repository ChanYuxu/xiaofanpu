const { recipes, getDailyRecipe } = require('../../data/recipes')
const { addCookLog } = require('../../utils/cookLog')

Page({
  data: {
    recipes,
    recipe: getDailyRecipe(),
    todayText: '',
    activeIndex: 0
  },

  onLoad() {
    const now = new Date()
    this.setData({
      todayText: `${now.getMonth() + 1} 月 ${now.getDate()} 日`,
      activeIndex: recipes.findIndex((item) => item.id === getDailyRecipe(now).id)
    })
  },

  openRecipe(event) {
    const { id } = event.currentTarget.dataset
    wx.navigateTo({
      url: `/pages/detail/detail?id=${id}`
    })
  },

  shuffleRecipe() {
    const nextIndex = (this.data.activeIndex + 1) % recipes.length
    this.setData({
      activeIndex: nextIndex,
      recipe: recipes[nextIndex]
    })
  },

  markCooked() {
    const result = addCookLog(this.data.recipe)

    if (!result.added) {
      wx.showToast({ title: '今天已记录过', icon: 'none' })
      return
    }

    wx.showToast({ title: '已记录', icon: 'success' })
  },

  openSettings() {
    wx.switchTab({
      url: '/pages/settings/settings'
    })
  }
})
