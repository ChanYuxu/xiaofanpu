const { getRecipeById } = require('../../data/recipes')
const { addCookLog } = require('../../utils/cookLog')

Page({
  data: {
    recipe: getRecipeById()
  },

  onLoad(query) {
    this.setData({
      recipe: getRecipeById(query.id)
    })
  },

  markCooked() {
    const result = addCookLog(this.data.recipe)

    if (!result.added) {
      wx.showToast({ title: '今天已记录过', icon: 'none' })
      return
    }

    wx.showToast({ title: '已记录', icon: 'success' })
  }
})
