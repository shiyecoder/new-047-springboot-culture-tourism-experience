# 茶山纪 · 组件规范（components）

> 与 `design-system.md` 配套。所有尺寸均为 CSS 像素，实现时直接落 `styles/global.css`。

## 1. 按钮 Button

| 类型 | 高度 | 内边距 | 底色 | 文字 | 圆角 | 用途 |
| --- | --- | --- | --- | --- | --- | --- |
| 主按钮 | 36px（大号 44px） | 0 16px | `--brand` | `#fff` | 10px | 每屏唯一主操作 |
| 次按钮 | 36px | 0 16px | `#fff` + 1px `--line` | `--t1` | 10px | 取消、返回 |
| 文字按钮 | 28px | 0 6px | 透明 | `--brand` | 8px | 表格行内操作 |
| 危险文字 | 28px | 0 6px | 透明 | `--danger` | 8px | 删除、作废 |
| 行动按钮 | 36px | 0 18px | `--accent` | `#fff` | 10px | 立即认养 / 预约 |

- 同一行最多 1 个主按钮；表格操作列用文字按钮，间距 2px。
- 禁用态：`opacity:.5`，`cursor:not-allowed`。

## 2. 表单 Form

- 标签位置：后台弹窗 `top`，标签字号 12.5px / `--t2`，与输入框间距 4px。
- 输入框高 34px（`size="default"`），内圆角 10px，边框 `--line`，聚焦边框 `--brand`。
- 搜索条：`display:flex; gap:12px; flex-wrap:wrap; margin-bottom:16px`。
  - 下拉宽 **210px**，输入宽 **220px**，日期 240px，日期区间 340px（区间太窄会挤成两个小方框）。
  - 搜索条最后放「查询 / 重置」两个按钮，查询为主按钮。
- 必填项标签前加红色 `*`；校验失败在字段下方 12px 红字。

## 3. 表格 Table

- 表头：底 `#F5F3EC`，字色 `--t2`，字重 600，字号 13px。
- **表头不设固定宽度**，全部按内容自适应；只有「操作」列给 `width` 与 `fixed="right"`。
- 单元格纵向 padding 9px；行 hover 底 `#FAF9F4`。
- 图片列统一 44×34 圆角 6px 缩略图，点击可预览。
- 空状态：居中，48px 上下留白，文案「暂无数据」+ 一行操作引导。
- 分页：表格下方 `display:flex; justify-content:space-between`，左侧「共 N 条」，右侧页码 + 每页条数（10/20/50）。

## 4. 卡片 Card

```
背景 #fff；圆角 14px；阴影 --sh；内边距 20px
卡片头：标题 16.5px/600 + 右侧操作区（flex:1 占位）
卡片间距：14px（栅格）/ 16px（纵向堆叠）
```

- 统计卡：高 84px，左侧 4px 语义色边，内容为「指标名 12.5px / 数值 23px / 环比 11.5px」。

## 5. 标签 Tag / 状态点

- 胶囊标签：`padding:2px 9px; border-radius:999px; font-size:12px`。
- 主色标签：底 `--brand-l`，字 `--brand-d`。
- 行动标签：底 `--accent-l`，字 `--accent`。
- 状态点：6px 圆点 + 6px 右边距 + 文案，颜色按状态语义表。

## 6. 弹窗 Dialog

- 宽 520px（表单）/ 720px（详情）/ 860px（分配菜单、富文本）。
- 头：标题 16px/600，右上关闭；体：padding 20px 24px；脚：右对齐，次按钮在左、主按钮在右。
- 表单弹窗字段两列栅格（`gap:0 16px`），长文本与图片占整行。

## 7. 分页 Pager

- 组件：`el-pagination`，`layout="total, sizes, prev, pager, next, jumper"`。
- 卡片列表（数据量小）用前端切片，但**必须显示页码与每页条数**，不得省略。

## 8. 图片上传 Upload

- 展示态 44×34，圆角 6px；上传成功后立刻回填相对路径 `/uploads/...`。
- 单文件 ≤20MB，仅 jpg/png/webp；上传中显示 loading 遮罩。
- 头像：圆形 64×64 展示，点击可更换，右上角同步刷新。

## 9. 空态与加载

- 列表加载：`v-loading` 骨架，不闪白。
- 空态：图标 40px + 主文案 14px + 辅助文案 12.5px（`--t3`）。
- 操作反馈：成功 `ElMessage.success`，业务失败由拦截器统一 `ElMessage.error`，不在页面重复弹。

## 10. 图表（ECharts）

- 后台首页 6 图，2 行 × 3 列，单图高 ≤ 190px，整页不出现纵向滚动条。
- 配色顺序：`#2F5D3A` `#B4763A` `#4A6E7E` `#8C5A4A` `#7C9A6B` `#C9A66B`。
- 网格线 `#EDEAE1`，坐标轴文字 11.5px `--t3`，不显示网格外框。
- 饼图统一环形（`radius:['52%','72%']`），中心显示总数。
