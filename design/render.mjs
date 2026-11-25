/**
 * design 阶段：把 design/mocks/*.html 渲染成 design/pages/*.png 设计稿。
 *
 * 注意：脚本必须放在 frontend/ 下执行（ESM 只按脚本所在目录解析 node_modules），
 * 由 tools/render_design.sh 负责 copy → run → 删除。
 * 参数：BASE_URL（静态服务地址）OUT_DIR（输出目录）
 */
import puppeteer from 'puppeteer-core'
import fs from 'fs'
import path from 'path'

const BASE = process.env.BASE_URL || 'http://127.0.0.1:8899'
const OUT = process.env.OUT_DIR || path.resolve('..', 'design', 'pages')
const CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe'

const PAGES = [
  ['login.html', '01-login'],
  ['admin-dashboard.html', '02-admin-dashboard'],
  ['admin-plots.html', '03-admin-plots'],
  ['admin-adoptions.html', '04-admin-adoptions'],
  ['farmer-workbench.html', '05-farmer-workbench'],
  ['portal-home.html', '06-portal-home'],
  ['portal-packages.html', '07-portal-packages'],
  ['portal-my-adoption.html', '08-portal-my-adoption']
]

fs.mkdirSync(OUT, { recursive: true })

const browser = await puppeteer.launch({
  executablePath: CHROME,
  headless: 'new',
  args: ['--no-sandbox', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1']
})

for (const [file, name] of PAGES) {
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1 })
  const url = `${BASE}/${file}`
  await page.goto(url, { waitUntil: 'networkidle2', timeout: 30000 })
  await new Promise(r => setTimeout(r, 400))
  const out = path.join(OUT, name + '.png')
  await page.screenshot({ path: out, fullPage: true })
  console.log('rendered', name, fs.statSync(out).size)
  await page.close()
}

await browser.close()
