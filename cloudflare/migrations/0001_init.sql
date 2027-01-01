CREATE TABLE IF NOT EXISTS recipes (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  summary TEXT NOT NULL,
  cook_time TEXT NOT NULL,
  difficulty TEXT NOT NULL,
  tip TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cook_logs (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  recipe_id TEXT NOT NULL,
  recipe_name TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'cooked',
  source TEXT NOT NULL DEFAULT 'android',
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_cook_logs_date ON cook_logs(date DESC);
CREATE INDEX IF NOT EXISTS idx_cook_logs_recipe ON cook_logs(recipe_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_cook_logs_one_recipe_per_day
  ON cook_logs(date, recipe_id, status);

INSERT OR IGNORE INTO recipes (id, name, summary, cook_time, difficulty, tip) VALUES
  ('tomato-egg', '番茄炒蛋', '酸甜开胃，十分钟上桌，适合工作日晚餐。', '10 分钟', '入门', '想要汤汁多一点，可以在炒番茄时沿锅边加一勺热水。'),
  ('mapo-tofu-light', '家常麻婆豆腐', '微麻微辣版本，豆腐嫩滑，拌米饭很合适。', '18 分钟', '普通', '豆腐下锅后尽量推锅，不要频繁翻炒，成品更完整。'),
  ('garlic-broccoli', '蒜蓉西兰花', '清爽蔬菜菜，适合搭配荤菜或当作轻晚餐。', '12 分钟', '入门', '焯水后过一遍凉水，颜色会更翠绿。'),
  ('cola-chicken-wing', '可乐鸡翅', '甜咸适中，做法稳定，适合周末加菜。', '28 分钟', '普通', '收汁阶段要勤翻动，避免糖分糊底。'),
  ('shredded-potato', '酸辣土豆丝', '脆爽开胃，成本低，适合做日常配菜。', '15 分钟', '入门', '想要口感更脆，土豆丝下锅前一定要沥干水。');
