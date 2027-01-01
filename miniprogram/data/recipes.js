const recipes = [
  {
    id: 'tomato-egg',
    name: '番茄炒蛋',
    summary: '酸甜开胃，十分钟上桌，适合工作日晚餐。',
    cookTime: '10 分钟',
    difficulty: '入门',
    servings: '2 人份',
    tags: ['快手', '下饭', '少油'],
    ingredients: ['番茄 2 个', '鸡蛋 3 个', '葱花 少许', '盐 2 克', '糖 3 克'],
    steps: [
      '番茄切块，鸡蛋加少许盐打散。',
      '热锅少油，倒入蛋液炒至刚凝固后盛出。',
      '锅中补少许油，下番茄炒出汁，加盐和糖调味。',
      '倒回鸡蛋翻匀，撒葱花出锅。'
    ],
    tip: '想要汤汁多一点，可以在炒番茄时沿锅边加一勺热水。'
  },
  {
    id: 'mapo-tofu-light',
    name: '家常麻婆豆腐',
    summary: '微麻微辣版本，豆腐嫩滑，拌米饭很合适。',
    cookTime: '18 分钟',
    difficulty: '普通',
    servings: '2 人份',
    tags: ['下饭', '豆制品', '热菜'],
    ingredients: ['嫩豆腐 1 盒', '牛肉末或猪肉末 80 克', '郫县豆瓣 1 勺', '花椒粉 少许', '蒜末 1 勺'],
    steps: [
      '豆腐切块，用淡盐水焯 1 分钟后沥出。',
      '热锅下肉末煸香，加入蒜末和豆瓣炒出红油。',
      '加半碗热水，放入豆腐，小火煮 5 分钟。',
      '水淀粉分两次勾芡，出锅前撒花椒粉。'
    ],
    tip: '豆腐下锅后尽量推锅，不要频繁翻炒，成品更完整。'
  },
  {
    id: 'garlic-broccoli',
    name: '蒜蓉西兰花',
    summary: '清爽蔬菜菜，适合搭配荤菜或当作轻晚餐。',
    cookTime: '12 分钟',
    difficulty: '入门',
    servings: '2 人份',
    tags: ['蔬菜', '清淡', '快手'],
    ingredients: ['西兰花 1 颗', '蒜末 2 勺', '盐 2 克', '生抽 半勺', '食用油 适量'],
    steps: [
      '西兰花掰小朵，淡盐水浸泡后洗净。',
      '开水加少许盐和油，焯西兰花 60 秒后捞出。',
      '热锅下油炒香蒜末，倒入西兰花快速翻炒。',
      '加盐和半勺生抽调味，翻匀即可。'
    ],
    tip: '焯水后过一遍凉水，颜色会更翠绿。'
  },
  {
    id: 'cola-chicken-wing',
    name: '可乐鸡翅',
    summary: '甜咸适中，做法稳定，适合周末加菜。',
    cookTime: '28 分钟',
    difficulty: '普通',
    servings: '2 人份',
    tags: ['鸡肉', '孩子爱吃', '炖煮'],
    ingredients: ['鸡翅中 8 个', '可乐 300 毫升', '姜片 3 片', '生抽 1 勺', '老抽 半勺'],
    steps: [
      '鸡翅两面划刀，冷水下锅焯去浮沫。',
      '锅中少油煎鸡翅至两面微黄。',
      '加入姜片、生抽、老抽和可乐，没过鸡翅一半以上。',
      '中小火煮 20 分钟，最后大火收汁。'
    ],
    tip: '收汁阶段要勤翻动，避免糖分糊底。'
  },
  {
    id: 'shredded-potato',
    name: '酸辣土豆丝',
    summary: '脆爽开胃，成本低，适合做日常配菜。',
    cookTime: '15 分钟',
    difficulty: '入门',
    servings: '2 人份',
    tags: ['素菜', '酸辣', '快手'],
    ingredients: ['土豆 2 个', '干辣椒 3 个', '米醋 1 勺', '盐 2 克', '蒜片 少许'],
    steps: [
      '土豆切细丝，清水冲洗两遍去淀粉。',
      '热锅下油，炒香蒜片和干辣椒。',
      '倒入土豆丝大火快炒 1 分钟。',
      '加盐和米醋，继续翻炒至断生。'
    ],
    tip: '想要口感更脆，土豆丝下锅前一定要沥干水。'
  }
]

function getRecipeById(id) {
  return recipes.find((recipe) => recipe.id === id) || recipes[0]
}

function getDailyRecipe(date = new Date()) {
  const start = new Date(date.getFullYear(), 0, 0)
  const day = Math.floor((date - start) / 86400000)
  return recipes[day % recipes.length]
}

module.exports = {
  recipes,
  getRecipeById,
  getDailyRecipe
}
