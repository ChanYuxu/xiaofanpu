const TEMPLATE_CONTENT = `{{first.DATA}}
菜名：{{recipe.DATA}}
用时：{{cookTime.DATA}}
难度：{{difficulty.DATA}}
简介：{{summary.DATA}}
小贴士：{{tip.DATA}}
{{remark.DATA}}`

const SECRETS = `WECHAT_TEST_APP_ID
WECHAT_TEST_APP_SECRET
WECHAT_TEST_OPENIDS
WECHAT_TEST_TEMPLATE_ID`

Page({
  copyTemplate() {
    wx.setClipboardData({
      data: TEMPLATE_CONTENT
    })
  },

  copySecrets() {
    wx.setClipboardData({
      data: SECRETS
    })
  }
})
