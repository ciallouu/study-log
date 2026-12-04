# -*- coding: utf-8 -*-
"""生成《Web 后端开发》大作业答辩 PPT（10 页，16:9）。
运行：<venv>\Scripts\python.exe build_ppt.py
"""
import os
from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE
from pptx.oxml.ns import qn

HERE = os.path.dirname(os.path.abspath(__file__))
FIG = os.path.join(HERE, 'figs')
OUT = os.path.join(HERE, '项目大作业_答辩PPT_小组X.pptx')

# ---------- 配色 ----------
NAVY = RGBColor(0x0F, 0x1B, 0x33)
PRIMARY = RGBColor(0x25, 0x63, 0xEB)
DARK = RGBColor(0x1F, 0x29, 0x37)
MUTED = RGBColor(0x6B, 0x72, 0x80)
LIGHT = RGBColor(0xF5, 0xF7, 0xFA)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
ACCENT = RGBColor(0xF5, 0x9E, 0x0B)
OKGREEN = RGBColor(0x05, 0x96, 0x69)
RED = RGBColor(0xDC, 0x26, 0x26)

FONT = '微软雅黑'


def set_font(run, size=18, bold=False, color=DARK, name=FONT):
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = color
    run.font.name = name
    rPr = run._r.get_or_add_rPr()
    for tag in ('a:latin', 'a:ea', 'a:cs'):
        el = rPr.find(qn(tag))
        if el is None:
            el = rPr.makeelement(qn(tag), {})
            rPr.append(el)
        el.set('typeface', name)


def box(slide, x, y, w, h, text='', size=18, bold=False, color=DARK,
        align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, line_spacing=1.25, space_after=6):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = anchor
    lines = text.split('\n') if text else ['']
    for i, line in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        p.line_spacing = line_spacing
        p.space_after = Pt(space_after)
        set_font(p.add_run(), size=size, bold=bold, color=color)
        p.runs[0].text = line
    return tb


def rect(slide, x, y, w, h, fill=None, line=None, shape=MSO_SHAPE.RECTANGLE, line_w=1.25):
    s = slide.shapes.add_shape(shape, Inches(x), Inches(y), Inches(w), Inches(h))
    if fill is None:
        s.fill.background()
    else:
        s.fill.solid()
        s.fill.fore_color.rgb = fill
    if line is None:
        s.line.fill.background()
    else:
        s.line.color.rgb = line
        s.line.width = Pt(line_w)
    s.shadow.inherit = False
    return s


def chip(slide, x, y, w, h, text, fill, textcolor=WHITE, size=13, bold=True):
    s = rect(slide, x, y, w, h, fill=fill, shape=MSO_SHAPE.ROUNDED_RECTANGLE)
    s.adjustments[0] = 0.22
    tf = s.text_frame
    tf.word_wrap = True
    tf.margin_left = tf.margin_right = Emu(45720)
    p = tf.paragraphs[0]
    p.alignment = PP_ALIGN.CENTER
    set_font(p.add_run(), size=size, bold=bold, color=textcolor)
    p.runs[0].text = text
    return s


def blank(prs):
    return prs.slides.add_slide(prs.slide_layouts[6])


def notes(slide, text):
    slide.notes_slide.notes_text_frame.text = text


def header(slide, no, title, subtitle=''):
    """内容页统一头：左侧色条 + 标题 + 右上页码"""
    rect(slide, 0, 0, 13.333, 0.06, fill=PRIMARY)
    rect(slide, 0.7, 0.52, 0.09, 0.52, fill=PRIMARY)
    box(slide, 0.95, 0.44, 9.4, 0.66, title, size=27, bold=True, color=DARK)
    if subtitle:
        box(slide, 0.95, 1.06, 11.4, 0.4, subtitle, size=13, color=MUTED)
    box(slide, 11.3, 0.5, 1.3, 0.4, '小组 X  ·  %02d' % no, size=11, color=MUTED, align=PP_ALIGN.RIGHT)


def bullets(slide, x, y, w, items, size=17, gap=0.62, dot_color=PRIMARY):
    """带圆点的要点列表；items 每项 (粗体前缀, 说明)"""
    for i, (head, desc) in enumerate(items):
        top = y + i * gap
        rect(slide, x, top + 0.13, 0.14, 0.14, fill=dot_color, shape=MSO_SHAPE.OVAL)
        tb = slide.shapes.add_textbox(Inches(x + 0.3), Inches(top - 0.04), Inches(w), Inches(gap))
        tf = tb.text_frame
        tf.word_wrap = True
        p = tf.paragraphs[0]
        p.line_spacing = 1.3
        r1 = p.add_run()
        r1.text = head + '  '
        set_font(r1, size=size, bold=True, color=DARK)
        r2 = p.add_run()
        r2.text = desc
        set_font(r2, size=size, color=MUTED)


def table(slide, x, y, w, h, rows, col_w, head_fill=PRIMARY, size=12, head_size=12):
    shp = slide.shapes.add_table(len(rows), len(rows[0]), Inches(x), Inches(y), Inches(w), Inches(h))
    tbl = shp.table
    tbl.first_row = True
    for j, cw in enumerate(col_w):
        tbl.columns[j].width = Inches(cw)
    for i, row in enumerate(rows):
        for j, val in enumerate(row):
            cell = tbl.cell(i, j)
            cell.margin_left = cell.margin_right = Emu(54864)
            cell.margin_top = cell.margin_bottom = Emu(27432)
            cell.vertical_anchor = MSO_ANCHOR.MIDDLE
            tf = cell.text_frame
            tf.word_wrap = True
            p = tf.paragraphs[0]
            p.alignment = PP_ALIGN.CENTER if (i == 0 or j == 0) else PP_ALIGN.LEFT
            set_font(p.add_run(), size=(head_size if i == 0 else size),
                     bold=(i == 0), color=(WHITE if i == 0 else DARK))
            p.runs[0].text = str(val)
            cell.fill.solid()
            cell.fill.fore_color.rgb = head_fill if i == 0 else (WHITE if i % 2 else LIGHT)
    return tbl


prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)

# ============ P1 封面 ============
s = blank(prs)
rect(s, 0, 0, 13.333, 7.5, fill=NAVY)
rect(s, 0, 0, 0.18, 7.5, fill=PRIMARY)
box(s, 1.1, 1.15, 10.5, 0.5, '《Web 后端开发》项目实践答辩', size=15, color=RGBColor(0x93, 0xC5, 0xFD))
box(s, 1.1, 1.75, 11.0, 1.5, '校园课程资料共享平台', size=48, bold=True, color=WHITE)
box(s, 1.1, 2.85, 11.0, 0.6, 'campus-doc  ·  Spring Boot + MyBatis + Redis + JWT  ·  已部署公网', size=16, color=RGBColor(0xC7, 0xD2, 0xFE))
rect(s, 1.1, 3.75, 2.2, 0.05, fill=ACCENT)
box(s, 1.1, 4.05, 6.0, 1.6,
    '组长：姓名（学号）\n成员：姓名（学号）  ·  姓名（学号）  ·  姓名（学号）\n指导教师：XXX        2026 年 12 月',
    size=14, color=RGBColor(0x9C, 0xA3, 0xAF), line_spacing=1.6)
box(s, 1.1, 6.5, 11.0, 0.4, 'http://49.234.200.131   （浏览器直接打开，无需 :8080）', size=13, color=ACCENT)
notes(s, '开场 15 秒：\n"我们的项目是校园课程资料共享平台，解决的是班级资料分散在群文件、找不到、过期失效的问题。'
         '技术上用 Spring Boot 单体架构，已经部署在云服务器上，公网可直接访问。"\n\n'
         '注意：先说"解决什么问题"，再说技术——老师先听价值，再听实现。')

# ============ P2 选题背景与目标 ============
s = blank(prs)
header(s, 2, '选题背景与目标', '从真实场景出发，而不是为了用技术而用技术')
bullets(s, 0.95, 1.7, 5.6, [
    ('资料分散', '群文件 7 天过期、命名混乱、重复上传'),
    ('找不到', '没有分类与检索，只能凭记忆翻聊天记录'),
    ('不透明', '不知道谁传的、传了几次、是否还有效'),
    ('无权限概念', '谁都能删、谁都能看（真实班级痛点）'),
], size=16, gap=0.78)
rect(s, 7.0, 1.65, 5.55, 4.6, fill=LIGHT, line=RGBColor(0xE3, 0xE8, 0xEF))
box(s, 7.35, 1.85, 5.0, 0.45, '系统目标（一句话）', size=15, bold=True, color=PRIMARY)
box(s, 7.35, 2.3, 4.9, 1.0,
    '把"资料"这件事做成闭环：\n注册登录 → 上传 → 检索 → 下载 → 统计', size=15, color=DARK, line_spacing=1.5)
box(s, 7.35, 3.45, 5.0, 0.45, '本项目明确不做（控制范围）', size=15, bold=True, color=PRIMARY)
box(s, 7.35, 3.9, 4.9, 2.2,
    '① 在线预览（要转码服务）\n② 评论互动（要内容审核）\n③ 全文检索（要 ES）\n④ 移动端原生 App（要双端开发）\n'
    '→ 用响应式布局覆盖移动端', size=14, color=MUTED, line_spacing=1.45)
notes(s, '20 秒：\n"痛点四个：资料分散、找不到、不透明、没有权限概念。目标是做成闭环。"\n\n'
         '"我们还明确列了不做的四件事——不是做不到，是这四周做不完。'
         '老师如果问范围控制，这一页就是答案。"')

# ============ P3 需求分析 ============
s = blank(prs)
header(s, 3, '需求分析与功能结构', '两个角色、8 个接口、4 个页面')
img = os.path.join(FIG, 'fig2-1-功能结构图.png')
if os.path.exists(img):
    s.shapes.add_picture(img, Inches(0.75), Inches(1.55), width=Inches(7.5))
table(s, 8.6, 1.62, 4.0, 1.5, [
    ['角色', '可做什么'],
    ['普通用户', '登录、上传、检索、下载'],
    ['管理员', '额外查看全部用户'],
], [1.3, 2.7], size=11.5, head_size=11.5)
box(s, 8.6, 3.35, 4.0, 0.4, '验收口径（节选）', size=14, bold=True, color=PRIMARY)
box(s, 8.6, 3.75, 3.95, 2.9,
    '· 8 个接口全部有状态码约定\n· 越界/非法输入不出现 500\n'
    '· 上传四道校验全部在落盘前\n· 下载文件名中文不乱码\n'
    '· 权限不足返回 403 而非 401', size=12.5, color=MUTED, line_spacing=1.5)
notes(s, '20 秒：\n"两个角色，权限是 RBAC 的简化版：role=1 普通用户、role=2 管理员，'
         '通过注解 @RequireRole 在接口粒度声明。"\n\n'
         '"功能结构图分四个模块，正好对应四个人分工。"（指图）')

# ============ P4 架构与技术选型 ============
s = blank(prs)
header(s, 4, '系统架构与技术选型', '为什么是这套组合——每条都有代价')
img = os.path.join(FIG, 'fig3-1-整体架构图.png')
if os.path.exists(img):
    s.shapes.add_picture(img, Inches(0.6), Inches(1.5), width=Inches(6.3))
table(s, 7.15, 1.55, 5.4, 3.05, [
    ['技术', '选择理由', '代价'],
    ['Spring Boot 4.2', '约定优于配置、内嵌容器', '内存占用'],
    ['MyBatis', 'SQL 可控、动态条件', '要手写 XML'],
    ['Redis', '热点读缓存、降 DB 压力', '一致性成本'],
    ['JWT + 自研拦截器', '无状态、语义可控', '不能主动注销'],
    ['Nginx', '静态与 API 分离', '多一层排查'],
], [1.45, 2.2, 1.75], size=11, head_size=11)
box(s, 7.15, 4.75, 5.4, 1.35,
    '取舍原则：单机 2C2G、日活几十 →\n单体 + 单库 + 单 Redis，不做微服务', size=13, color=PRIMARY, line_spacing=1.45)
notes(s, '25 秒：\n"架构分四层：Nginx 承担静态与反代（不占 Tomcat 线程），'
         '拦截器统一鉴权，Controller-Service-Mapper 三层，MySQL 与 Redis 旁挂。"\n\n'
         '关键句：**"每选一个技术我都能说出它的代价"** —— 老师问选型时，说代价比说优点加分。')

# ============ P5 认证与授权 ============
s = blank(prs)
header(s, 5, '认证与授权（组长）', '三关 + 一张表：每一关都有独立的错误语义')
flow = [('浏览器', 'Authorization:\nBearer <token>'), ('JwtInterceptor\npreHandle', '①查头 ②验签/过期 ③注入身份 ④角色校验'),
        ('Controller', '@RequestAttribute\nctx.userId'), ('Mapper', '按身份查数据')]
for i, (t, d) in enumerate(flow):
    x = 0.95 + i * 3.15
    chip(s, x, 1.65, 1.85, 0.62, t, PRIMARY if i == 1 else RGBColor(0xE0, 0xE7, 0xFF), WHITE if i == 1 else DARK, 12)
    box(s, x, 2.35, 1.9, 0.9, d, size=10.5, color=MUTED, line_spacing=1.3)
    if i < 3:
        box(s, x + 1.88, 1.75, 1.2, 0.4, '→', size=18, bold=True, color=RGBColor(0x93, 0xC5, 0xFD), align=PP_ALIGN.CENTER)
table(s, 0.95, 3.45, 7.4, 2.35, [
    ['场景', '状态码', 'message（本项目真实返回）'],
    ['没带票 / 不是 Bearer', '401', '未登录或凭证缺失'],
    ['票被改 / 已过期', '401', '凭证无效或已过期'],
    ['已登录但角色不足', '403', '权限不足'],
    ['资源不存在', '404', '资料不存在'],
], [2.6, 1.0, 3.8], size=11.5, head_size=11.5)
rect(s, 8.7, 3.45, 3.85, 2.9, fill=LIGHT, line=RGBColor(0xE3, 0xE8, 0xEF))
box(s, 8.95, 3.62, 3.4, 0.4, '两个安全细节', size=13, bold=True, color=PRIMARY)
box(s, 8.95, 4.0, 3.45, 2.25,
    '· 登录失败文案统一（防账号枚举）\n· BCrypt cost=10 慢哈希 + 随机盐\n'
    '· 密钥走 application-local.properties，\n  被 .gitignore 忽略，不进 git\n'
    '· 生产：密钥应放环境变量', size=11.5, color=MUTED, line_spacing=1.5)
notes(s, '35 秒：\n"一次请求过四道关：查头、验签与过期、把身份写进 request、按注解判断角色。"\n\n'
         '"重点是错误语义分层——401 有两种，403 一种，前端和运维能凭 message 直接定位在哪一关挂了。"\n\n'
         '（这是组长要讲透的一块）')

# ============ P6 上传与校验 ============
s = blank(prs)
header(s, 6, '上传与校验（成员 A）', '四道校验全在落盘之前，安全来自"不信任客户端"')
steps = [('空文件', 'isEmpty()'), ('标题', 'trim 后非空\n≤128 字符'), ('扩展名', '白名单\npdf/doc/txt/md…'), ('大小', '≤10MB\n(Spring 12MB)')]
for i, (t, d) in enumerate(steps):
    x = 0.95 + i * 2.15
    chip(s, x, 1.62, 1.75, 0.5, '①②③④'[i] + '  ' + t, PRIMARY, WHITE, 12.5)
    box(s, x, 2.2, 1.8, 0.8, d, size=10.5, color=MUTED, line_spacing=1.3)
box(s, 0.95, 3.15, 6.1, 0.4, '落盘规则', size=14, bold=True, color=PRIMARY)
box(s, 0.95, 3.55, 6.2, 1.5,
    '· 重命名 UUID（防覆盖、防猜路径）\n· 按 年/月/日 分目录（单目录文件数可控）\n'
    '· 原始文件名只存数据库，下载时还原\n· 数据库存相对路径，不存绝对路径', size=12.5, color=MUTED, line_spacing=1.5)
box(s, 7.6, 3.15, 4.9, 0.4, '为什么先落盘、后写库', size=14, bold=True, color=PRIMARY)
box(s, 7.6, 3.55, 4.95, 1.6,
    '失败时坏状态的形状不同：\n\n· 先写库 → "库有记录、磁盘没文件"\n  = 用户可见故障（点下载就报错）\n'
    '· 先落盘 → "磁盘有文件、库无记录"\n  = 不可见垃圾，可事后清理',
    size=12.5, color=MUTED, line_spacing=1.45)
rect(s, 0.95, 5.4, 6.2, 1.2, fill=RGBColor(0xFE, 0xF3, 0xC7), line=ACCENT)
box(s, 1.2, 5.55, 5.8, 0.95,
    '补偿动作：写库抛异常时，catch 里删掉刚落的文件再抛出去\n（否则磁盘会留下"没人认领"的文件）',
    size=12, color=RGBColor(0x92, 0x40, 0x0E), line_spacing=1.45)
notes(s, '30 秒：\n"四道校验全部在落盘之前；校验顺序按代价从低到高排，避免无效 IO。"\n\n'
         '"顺序上先落盘后写库——失败时的坏状态一个是用户可见故障，一个是可清理的垃圾。"\n\n'
         '"写库失败会删掉已落盘文件，这是补偿。"')

# ============ P7 查询与缓存 ============
s = blank(prs)
header(s, 7, '查询与缓存（成员 B）', '三个决定：动态条件、稳定分页、Cache-Aside')
box(s, 0.95, 1.55, 5.9, 0.4, '① 动态条件与稳定分页', size=14, bold=True, color=PRIMARY)
box(s, 0.95, 1.95, 5.95, 1.75,
    '· WHERE 1=1 + <if> 动态拼条件，参数按位置绑定\n'
    '· count 与 list 共用同一段条件（否则总数与列表对不上）\n'
    '· ORDER BY created_at DESC, id DESC —— created_at 不唯一，\n'
    '  只按时间排序翻页会重复/遗漏', size=12, color=MUTED, line_spacing=1.45)
box(s, 0.95, 3.85, 5.9, 0.4, '② 缓存策略（Cache-Aside）', size=14, bold=True, color=PRIMARY)
box(s, 0.95, 4.25, 5.95, 1.7,
    '· 读：先查 Redis，未命中查库回填\n· 写：下载计数后 evict 详情缓存（删而不是改）\n'
    '· TTL：分类 10min、详情 5min\n· 全异常降级：Redis 挂了只降速，不 500',
    size=12, color=MUTED, line_spacing=1.45)
table(s, 7.15, 1.62, 5.4, 1.95, [
    ['指标', '缓存关', '缓存开'],
    ['300 次请求 SELECT 次数', '301', '1'],
    ['20 并发吞吐（RPS）', '1505', '1846'],
    ['Redis 命中数', '0', '300'],
], [2.4, 1.4, 1.4], size=11.5, head_size=11.5)
rect(s, 7.15, 3.75, 5.4, 2.2, fill=LIGHT, line=RGBColor(0xE3, 0xE8, 0xEF))
box(s, 7.4, 3.92, 4.9, 0.4, '怎么读这组数字', size=13, bold=True, color=PRIMARY)
box(s, 7.4, 4.3, 4.95, 1.6,
    '· 单次延迟差 2ms 在噪声里（客户端开销占大头），\n  不能当结论\n'
    '· 干净证据是"数据库少挨了多少次打"：301 → 1\n· 吞吐 +22.6% 来自并发下不再抢连接池',
    size=11.5, color=MUTED, line_spacing=1.45)
notes(s, '30 秒：\n"持久层用 MyBatis，动态条件 + 同一套条件算总数，避免总数与列表不一致。"\n\n'
         '"分页加了 id 兜底排序，否则同秒记录翻页会重复。"\n\n'
         '"缓存用 Cache-Aside，写后删缓存。压测看的是数据库访问次数 301→1，不是延迟。"')

# ============ P8 下载与部署 ============
s = blank(prs)
header(s, 8, '下载与部署（成员 C）', '流式输出 + 原子计数 + systemd 自启')
box(s, 0.95, 1.55, 5.9, 0.4, '下载三个要点', size=14, bold=True, color=PRIMARY)
box(s, 0.95, 1.95, 5.95, 2.2,
    '· ResponseEntity<Resource> 流式输出（4KB 缓冲），\n  不把整个文件读成 byte[]（否则并发下 OOM）\n'
    '· 文件名 URLEncoder 编码 + Content-Disposition\n  （中文不乱码；inline 可在浏览器内预览）\n'
    '· 计数用 SQL 原子自增，先查后写会丢更新', size=12, color=MUTED, line_spacing=1.45)
box(s, 0.95, 4.25, 5.9, 0.4, '部署拓扑（单机四进程）', size=14, bold=True, color=PRIMARY)
box(s, 0.95, 4.65, 5.95, 2.0,
    '浏览器 → Nginx:80（静态 + /api 反代）\n'
    '        → Spring Boot:8080（仅回环，systemd 托管）\n'
    '        → MySQL 8.0:3306   /   Redis 7.0:6379\n'
    '公网只开 80 一个端口；后端 -Xmx512m', size=12, color=MUTED, line_spacing=1.5)
img = os.path.join(FIG, 'fig3-3-ER图.png')
if os.path.exists(img):
    s.shapes.add_picture(img, Inches(7.15), Inches(1.62), width=Inches(5.45))
box(s, 7.15, 5.1, 5.4, 1.5,
    '验收标准：sudo reboot 后\nsystemctl 显示 active(running) + enabled\n再跑一遍公网冒烟（401/404/200/8 条接口）',
    size=11.5, color=PRIMARY, line_spacing=1.45)
notes(s, '30 秒：\n"下载用流式输出，避免整文件进内存；文件名编码解决中文乱码；计数在 SQL 里原子自增。"\n\n'
         '"部署是单机四进程，后端只监听回环、公网只开 80。systemd 托管，重启后自动恢复——'
         '验收不是看命令执行成功，是看重启后能不能自己起来。"')

# ============ P9 难点与踩坑 ============
s = blank(prs)
header(s, 9, '难点与踩坑', '三类问题，都来自"以为改了"')
table(s, 0.95, 1.62, 11.5, 2.55, [
    ['现象', '根因', '解决'],
    ['改了代码，页面还是旧的', '没 Stop→Start，跑的是旧字节码', '固定用重启验证，不用保存验证'],
    ['换了 jar，接口还是旧的', '只 mv 了文件，没 systemctl restart', '先 restart 再冒烟，看 Main PID'],
    ['删了路由，/hello 还活着', 'Maven 增量编译不删 target 里的 .class', '必须 clean package'],
    ['Swagger 页面全白', '静态资源正则抢走了 /swagger-ui/*.js', '代理前缀加 ^~'],
    ['库里 804 条假数据', '早期实验造的数据没清理，混在真数据里', '按 original_name 为空筛出、备份后删'],
], [3.4, 4.5, 3.6], size=11.5, head_size=11.5)
rect(s, 0.95, 4.45, 11.5, 1.85, fill=LIGHT, line=RGBColor(0xE3, 0xE8, 0xEF))
box(s, 1.2, 4.62, 11.0, 0.45, '归纳成一句话', size=14, bold=True, color=PRIMARY)
box(s, 1.2, 5.02, 11.0, 1.1,
    '"部署完成"只能由冒烟数字定义，不能由"我执行了命令"定义。\n'
    '凡是两处各自记录同一件事（源码 vs 字节码、磁盘 jar vs 进程、库 vs 磁盘文件），就必须有一个检查点。',
    size=13, color=DARK, line_spacing=1.5)
notes(s, '35 秒：\n"四类问题看着不同，根因是同一个：以为改了，实际运行的还是旧的。"\n\n'
         '"所以我们的结论是：完成由冒烟数字定义，不由命令定义。"\n\n'
         '（这页最能体现工程素养，讲慢一点）')

# ============ P10 总结与展望 ============
s = blank(prs)
header(s, 10, '总结与展望', '做完了什么、还差什么、接下来怎么走')
nums = [('8', '个接口'), ('4', '张表'), ('4', '个页面'), ('2', '类角色')]
for i, (n, t) in enumerate(nums):
    x = 0.95 + i * 2.0
    rect(s, x, 1.6, 1.75, 1.15, fill=LIGHT, line=RGBColor(0xE3, 0xE8, 0xEF))
    box(s, x, 1.7, 1.75, 0.55, n, size=30, bold=True, color=PRIMARY, align=PP_ALIGN.CENTER)
    box(s, x, 2.2, 1.75, 0.4, t, size=12, color=MUTED, align=PP_ALIGN.CENTER)
box(s, 0.95, 3.05, 5.9, 0.4, '已完成', size=14, bold=True, color=OKGREEN)
box(s, 0.95, 3.45, 5.95, 1.9,
    '· 认证授权 / 上传校验 / 检索分页 / 下载统计全闭环\n· MyBatis + Redis + 压测数字\n'
    '· 公网部署 + systemd 自启 + Nginx 前后端分离\n· 移动端响应式适配', size=12, color=MUTED, line_spacing=1.5)
box(s, 7.15, 3.05, 5.4, 0.4, '已知缺口（诚实清单）', size=14, bold=True, color=RED)
box(s, 7.15, 3.45, 5.45, 1.9,
    '· JWT 不能主动注销（需黑名单/refresh token）\n· 标题模糊查询未走索引（数据量大再上全文检索）\n'
    '· 上传未做 normalize 后的路径前缀校验\n· 无监控与告警', size=12, color=MUTED, line_spacing=1.5)
rect(s, 0.95, 5.5, 11.65, 1.15, fill=RGBColor(0xE0, 0xE7, 0xFF), line=PRIMARY)
box(s, 1.2, 5.62, 11.2, 0.95,
    '展望：①AI 辅助检索（RAG，把资料库做成可问答）②对象存储替代本地磁盘 ③监控告警与灰度发布',
    size=12.5, color=DARK, line_spacing=1.5)
box(s, 0.95, 6.85, 11.6, 0.4, '谢谢，请老师提问。', size=14, bold=True, color=PRIMARY)
notes(s, '20 秒：\n"总结三句：闭环做完了、数字是真的、缺口是清楚的。"\n\n'
         '"展望里第一条是 AI 检索——这是我们下一步真正想做的方向。"\n\n'
         '收尾：把话筒交回去，"谢谢老师，请提问"。')

prs.save(OUT)
print('OK ->', OUT)
print('slides:', len(prs.slides.__iter__.__self__._sldIdLst))
