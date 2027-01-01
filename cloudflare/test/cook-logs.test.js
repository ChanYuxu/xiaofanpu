import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { DatabaseSync } from 'node:sqlite'
import worker from '../src/worker.js'

test('private records require a configured token and a matching request', async () => {
  for (const [path, method] of [['cook-logs', 'GET'], ['cook-logs', 'POST'], ['cook-logs', 'DELETE'], ['stats', 'GET']]) {
    const request = new Request('https://example.test/api/' + path, { method })
    for (const env of [{}, { API_TOKEN: '  ' }]) {
      assert.equal((await worker.fetch(request, env)).status, 503)
    }
    assert.equal((await worker.fetch(request, { API_TOKEN: 'local-test' })).status, 401)
  }
})

test('cook log pages keep all records across a timestamp tie and a concurrent insert', async () => {
  const db = new DatabaseSync(':memory:')
  try {
    db.exec(readFileSync(new URL('../migrations/0001_init.sql', import.meta.url), 'utf8'))
    const add = db.prepare(`INSERT INTO cook_logs (id, date, recipe_id, recipe_name, created_at)
                            VALUES (?, ?, ?, '菜品', '2026-12-30 11:59:00')`)
    for (let i = 0; i < 1017; i++) {
      const id = 'recipe ' + i
      add.run(id, i < 16 ? '2026-12-29' : '2026-12-30', id)
    }
    const env = {
      API_TOKEN: 'local-test',
      DB: {
        prepare: sql => ({
          bind: (...args) => ({ all: async () => ({ results: db.prepare(sql).all(...args) }) })
        })
      }
    }
    async function page(cursor = '') {
      const url = new URL('https://example.test/api/cook-logs?limit=1000')
      if (cursor) url.searchParams.set('cursor', cursor)
      return worker.fetch(new Request(url, { headers: { Authorization: 'Bearer local-test' } }), env)
    }
    const first = await (await page()).json()
    assert.equal(first.logs.length, 1000)
    assert.ok(first.nextCursor)
    add.run('later', '2027-01-01', 'new')
    const second = await (await page(first.nextCursor)).json()
    assert.equal(second.nextCursor, '')
    assert.equal(second.logs.length, 17)
    const ids = [...first.logs, ...second.logs].map(row => row.id)
    assert.equal(new Set(ids).size, 1017)
    assert.ok(!ids.includes('later'))
    assert.equal((await page('not JSON')).status, 400)
    assert.equal((await page('["only one"]')).status, 400)
  } finally {
    db.close()
  }
})
