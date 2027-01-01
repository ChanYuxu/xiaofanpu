const { cloudEnvId } = require('./config/index')

App({
  globalData: {
    openid: '',
    cloudReady: false
  },

  onLaunch() {
    if (!wx.cloud) {
      console.warn('基础库过低，无法使用云开发能力')
      return
    }

    wx.cloud.init({
      env: cloudEnvId || undefined,
      traceUser: true
    })

    this.globalData.cloudReady = true
  }
})
