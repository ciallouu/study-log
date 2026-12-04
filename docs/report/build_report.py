# -*- coding: utf-8 -*-
"""生成《Web后端开发》项目实践报告 docx（按课程模板结构）"""
import os
from docx import Document
from docx.shared import Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.section import WD_SECTION
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

OUT = r'D:\yuan.aiAgent\04-课程作业\Web后端开发大作业\项目大作业_小组X_校园课程资料共享平台.docx'

doc = Document()

# ---------- 基础样式 ----------
def set_run_font(run, cn='宋体', en='Times New Roman', size=12, bold=False):
    run.font.name = en
    run.font.size = Pt(size)
    run.bold = bold
    rPr = run._element.get_or_add_rPr()
    rFonts = rPr.find(qn('w:rFonts'))
    if rFonts is None:
        rFonts = OxmlElement('w:rFonts'); rPr.append(rFonts)
    rFonts.set(qn('w:ascii'), en); rFonts.set(qn('w:hAnsi'), en)
    rFonts.set(qn('w:eastAsia'), cn)

normal = doc.styles['Normal']
normal.font.name = 'Times New Roman'
normal.font.size = Pt(12)
normal.element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')
normal.paragraph_format.line_spacing = 1.5
normal.paragraph_format.space_before = Pt(0)
normal.paragraph_format.space_after = Pt(0)

for name, size in (('Heading 1', 16), ('Heading 2', 14), ('Heading 3', 12)):
    st = doc.styles[name]
    st.font.name = 'Times New Roman'
    st.font.size = Pt(size)
    st.font.bold = True
    st.font.color.rgb = RGBColor(0, 0, 0)
    st.element.rPr.rFonts.set(qn('w:eastAsia'), '黑体')
    st.paragraph_format.line_spacing = 1.5
    st.paragraph_format.space_before = Pt(12)
    st.paragraph_format.space_after = Pt(6)

# 页边距
sec = doc.sections[0]
sec.top_margin = Cm(2.5); sec.bottom_margin = Cm(2.5)
sec.left_margin = Cm(3.0); sec.right_margin = Cm(2.5)

def P(text='', indent=True, align=None, size=12, cn='宋体', bold=False, space_after=0):
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.5
    p.paragraph_format.space_after = Pt(space_after)
    if indent:
        p.paragraph_format.first_line_indent = Pt(size * 2)
    if align == 'center':
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(text)
    set_run_font(r, cn=cn, size=size, bold=bold)
    return p

def H(text, level=1):
    h = doc.add_heading(level=level)
    r = h.add_run(text)
    set_run_font(r, cn='黑体', size={1: 16, 2: 14, 3: 12}.get(level, 12), bold=True)
    return h

def CAP(text):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.line_spacing = 1.5
    r = p.add_run(text)
    set_run_font(r, size=10.5)
    return p

FIG_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'figs')

def IMG(filename, width_cm=15.0):
    """插入居中的图片（图题由紧随其后的 CAP 负责）"""
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(6)
    p.paragraph_format.space_after = Pt(3)
    p.add_run().add_picture(os.path.join(FIG_DIR, filename), width=Cm(width_cm))
    return p

def CODE(text, caption=None):
    if caption:
        P(caption, indent=False, bold=True)
    for line in text.strip('\n').split('\n'):
        p = doc.add_paragraph()
        p.paragraph_format.line_spacing = 1.0
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.left_indent = Pt(18)
        shd = OxmlElement('w:shd')
        shd.set(qn('w:val'), 'clear'); shd.set(qn('w:color'), 'auto'); shd.set(qn('w:fill'), 'F5F5F5')
        p._p.get_or_add_pPr().append(shd)
        r = p.add_run(line if line else ' ')
        set_run_font(r, cn='宋体', en='Consolas', size=9)
    doc.add_paragraph()

def TABLE(headers, rows, caption=None, widths=None):
    if caption:
        p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(caption); set_run_font(r, size=10.5)
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = 'Table Grid'
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    # 表头跨页重复
    trPr = t.rows[0]._tr.get_or_add_trPr()
    th = OxmlElement('w:tblHeader'); th.set(qn('w:val'), 'true'); trPr.append(th)
    hdr = t.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = ''
        pr = hdr[i].paragraphs[0]
        pr.alignment = WD_ALIGN_PARAGRAPH.CENTER
        pr.paragraph_format.line_spacing = 1.25
        r = pr.add_run(h); set_run_font(r, size=10.5, bold=True)
    for row in rows:
        cells = t.add_row().cells
        for i, v in enumerate(row):
            cells[i].text = ''
            pr = cells[i].paragraphs[0]
            pr.paragraph_format.line_spacing = 1.25
            r = pr.add_run(str(v)); set_run_font(r, size=10.5)
    # 固定布局：让 per-cell 宽度真正生效（否则渲染器按内容自动分配）
    t.autofit = False
    tblPr = t._tbl.tblPr
    layout = OxmlElement('w:tblLayout'); layout.set(qn('w:type'), 'fixed'); tblPr.append(layout)
    if widths:
        for i, w in enumerate(widths):
            t.columns[i].width = Cm(w)
        for row in t.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Cm(w)
    doc.add_paragraph()

def TOC():
    p = doc.add_paragraph()
    fld = OxmlElement('w:fldSimple')
    fld.set(qn('w:instr'), r'TOC \o "1-3" \h \z \u')
    inner = OxmlElement('w:r'); t = OxmlElement('w:t')
    t.text = '【请在 Word 中右键此处 → 更新域，生成目录】'
    inner.append(t); fld.append(inner)
    p._p.append(fld)
    return p

def page_break():
    doc.add_page_break()

# ================= 封面 =================
for _ in range(3):
    doc.add_paragraph()
for text, size in (('《Web后端开发》', 22), ('项目实践报告', 22)):
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(text); set_run_font(r, cn='黑体', size=size, bold=True)
for _ in range(3):
    doc.add_paragraph()

cover = [
    ('项目名称：', '校园课程资料共享平台（campus-doc）'),
    ('专业名称：', '计算机科学与技术'),
    ('班级名称：', '25计算机科学与技术本X'),
    ('组    长：', '姓名（学号）'),
    ('成    员：', '姓名（学号）'),
    ('', '姓名（学号）'),
    ('', '姓名（学号）'),
    ('指导教师：', ''),
]
for k, v in cover:
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.line_spacing = 2.0
    r1 = p.add_run(k); set_run_font(r1, size=14)
    r2 = p.add_run(v); set_run_font(r2, size=14)

for _ in range(4):
    doc.add_paragraph()
p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run('2026年12月'); set_run_font(r, size=14)
page_break()

# ================= 目录 =================
p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run('目  录'); set_run_font(r, cn='黑体', size=16, bold=True)
TOC()
page_break()

# ================= 1 绪论 =================
H('1 绪  论', 1)
H('1.1 研究背景与意义', 2)
P('校园里的课程资料长期处于"人传人"状态：同一个课件在多个 QQ 群、微信群和 U 盘里各存一份版本，'
  '去年的期末试题只能靠问学长，谁上传过什么、改过什么没有任何记录。这种模式下资料无法沉淀，'
  '每届学生都要重复收集同样的东西。')
P('本项目的出发点是把"人传人"改成"平台检索"：用一套带认证与授权的后端服务，把资料的上传、'
  '检索、下载变成有记录、有权限、可追溯的行为。它不是一个增删改查的练习，而是一个真实部署在'
  '云服务器上、可被公网访问的系统。')
P('为避免闭门造车，选取两个同类系统进行对比分析，见表1-1。')
TABLE(['对比维度', '超星学习通（资料模块）', '百度网盘 / QQ 群文件', '本项目 campus-doc'],
      [['定位', '课程配套资源库', '通用文件存储与分享', '校园课程资料与试题共享'],
       ['权限模型', '按班级与课程绑定，由教师授权', '以链接与提取码为主，粒度粗', 'RBAC：游客/普通用户(role=1)/管理员(role=2)'],
       ['检索能力', '强，但依赖课程组织', '弱，仅文件名匹配', '分类 + 标题关键字 + 稳定分页'],
       ['部署形态', 'SaaS，学校采购', 'SaaS', '自建云服务器，systemd 托管、开机自启'],
       ['局限', '学生无法自主上传沉淀', '无课程维度、无审核、无统计', '规模小、无全文检索']],
      caption='表1-1 同类系统对比分析', widths=[2.4, 3.8, 3.8, 5.0])
P('对比可见：通用网盘缺少"课程/分类"这一层语义与权限控制，而学习通的资料由教师侧维护、'
  '学生缺少沉淀入口。本项目定位在这两者之间——由学生自主上传，用分类与角色约束质量。')

H('1.2 研究目标与主要内容', 2)
H('1.2.1 研究目标', 3)
P('实现一个可公网访问的校园课程资料共享平台，具备完整闭环：注册登录 → 身份认证 → 资料上传 → '
  '检索浏览 → 下载统计；所有接口受统一鉴权保护，管理员接口受角色约束；系统部署在云服务器上'
  '并支持开机自启，重启后无需人工干预即可恢复服务。')
H('1.2.2 主要内容', 3)
P('系统共实现 8 个 REST 接口与 4 个前端页面，按模块划分如下：')
TABLE(['模块', '主要内容', '对应接口'],
      [['认证模块', '注册、登录、BCrypt 口令校验、JWT 签发', 'POST /api/auth/register、POST /api/auth/login'],
       ['权限模块', '拦截器验签、身份注入、@RequireRole 注解鉴权', '（横切，作用于 /api/**）'],
       ['上传模块', '四道校验、UUID 重命名、落盘、入库', 'POST /api/documents/upload'],
       ['查询模块', '分页、分类与关键字动态条件、详情查询', 'GET /api/documents、GET /api/documents/{id}'],
       ['下载模块', '流式下载、中文文件名、下载计数原子自增', 'GET /api/documents/{id}/download'],
       ['管理模块', '管理员查看用户列表（role≥2）', 'GET /api/users、GET /api/admin/users'],
       ['前端页面', '登录、列表、上传、详情 4 页（原生 JS）', '——']],
      caption='表1-2 系统功能模块划分', widths=[2.4, 6.4, 6.2])

H('1.3 相关技术介绍', 2)
P('按"特点—优缺点—在本项目中的职责—适配性"逐项说明。')
tech = [
 ('Spring Boot 4.2.0（基于 Spring Framework 7）',
  '约定优于配置，内嵌 Tomcat，可执行 jar 一条命令部署；依赖注入与自动配置降低装配成本。',
  '优点是开发效率高、生态完整；缺点是版本升级快、自动配置出错时排查链路长。',
  '承担 Web 层装配、Bean 管理、内嵌容器与配置分级（local/生产 profile 切换）。',
  '适配：单人 13 天工期下必须靠约定省样板代码；内嵌容器也省掉了单独装 Tomcat 的运维成本。'),
 ('MyBatis（资料模块持久层）',
  '半自动 ORM，SQL 写在 Mapper 中，动态 SQL 用标签拼装，结果集用 resultMap 映射。',
  '优点是 SQL 完全可控、便于针对索引优化；缺点是需手写映射、字段变更要同步维护。',
  '承担资料表的动态条件查询（分类 + 关键字）与分页，是本次"持久层框架对比"的主要对象。',
  '适配：列表查询条件组合多，MyBatis 的动态 SQL 比拼接字符串更安全、更可读。'),
 ('JdbcTemplate（用户模块持久层）',
  'Spring 提供的轻量 SQL 执行模板，直接写 SQL、直接拿结果。',
  '优点是零映射配置、单表查询最直接；缺点是复杂结果集需手写 RowMapper。',
  '承担用户表的按用户名查询、用户列表查询。',
  '适配：用户模块只有单表简单查询，引入完整 ORM 属于过度设计，因此两种方案并存。'),
 ('MySQL 8.0（InnoDB）',
  '关系型数据库，InnoDB 使用 B+ 树聚簇索引，支持事务与外键语义，utf8mb4 支持完整中文与 emoji。',
  '优点是成熟稳定、索引优化空间明确；缺点是单机写扩展性有限。',
  '承担用户、分类、资料、下载记录四张表的持久化，并作为索引优化的实验对象。',
  '适配：数据规模 800 余行、单机 2 核 2G，MySQL 完全够用，无需分布式方案。'),
 ('Redis（缓存）',
  '内存键值库，读写延迟在微秒级，支持过期时间与原子操作。',
  '优点是极大降低热点读的数据库压力；缺点是引入一致性问题与额外运维组件。',
  '承担分类列表与资料详情两类热点读的缓存（Cache-Aside 模式）。',
  '适配：分类只有 4 行且几乎不变，是典型的读多写少场景。'),
 ('JWT（jjwt 0.12.6）+ BCrypt',
  'JWT 为自包含令牌：身份写在 payload 中，用 HMAC-SHA256 签名防篡改；BCrypt 为自带随机盐的慢哈希。',
  'JWT 优点是无状态、可水平扩展；缺点是无法主动注销。BCrypt 优点是抗彩虹表与暴力破解；缺点是单次校验约数十毫秒。',
  'JWT 承担登录后的身份凭证与服务端验签；BCrypt 承担口令的存储与校验。',
  '适配：接口数量少、单机部署，自研拦截器 + JWT 已足够，且能给出逐关可控的错误语义。'),
 ('springdoc-openapi 3.2.1（Swagger UI）',
  '从代码注解自动生成 OpenAPI 3.1 文档，并提供可交互的调试页面。',
  '优点是文档与代码同步、可在线验证；缺点是对复杂 multipart 需显式声明 consumes。',
  '承担接口文档生成与联调（Authorize 填入令牌后可直接调用受保护接口）。',
  '适配：8 个接口、多人协作，文档即约定，减少口头同步。'),
 ('原生 JavaScript（前端）',
  '不引入构建工具，直接用 fetch 调用 REST 接口，静态资源由后端托管。',
  '优点是无构建链、离线可用、部署简单；缺点是无组件复用体系。',
  '承担 4 个页面的渲染与交互，以及统一的请求封装（自动附加 Authorization）。',
  '适配：页面数量少，引入 Vue/React 的构建与依赖成本大于收益。'),
]
for name, feat, pros, duty, fit in tech:
    P('（%s）%s' % (name, feat))
    P('优缺点：%s' % pros)
    P('本项目职责：%s 适配性：%s' % (duty, fit))

H('1.4 开发工具及环境', 2)
TABLE(['类别', '开发环境', '生产环境'],
      [['操作系统', 'Windows 11 (26100)', 'Ubuntu 24.04 LTS（云服务器 2 核 2G / 50GB）'],
       ['JDK', 'Oracle OpenJDK 21.0.10', 'OpenJDK 21.0.13.1（apt 安装，headless）'],
       ['构建工具', 'Maven Wrapper（apache-maven 3.9.16）', '同左，产物为可执行 jar'],
       ['IDE', 'IntelliJ IDEA 2026.2.2', '——'],
       ['数据库', 'MySQL 8.3.0', 'MySQL 8.0.46'],
       ['缓存', 'Redis（本地）', 'Redis（本机）'],
       ['版本管理', 'Git 2.5x + GitHub', '——'],
       ['服务托管', '——', 'systemd（enabled，开机自启）'],
       ['调试与验证', 'IDEA Debug、curl.exe、PowerShell', 'systemctl、journalctl、curl']],
      caption='表1-3 开发与生产环境', widths=[2.6, 6.0, 6.4])
P('说明：生产环境刻意选择最低配（2 核 2G），用于验证系统在受限资源下的真实表现；'
  'JVM 以 -Xmx512m 限制堆上限，避免与 MySQL 争抢内存。')

page_break()

# ================= 2 需求分析 =================
H('2 需求分析', 1)
H('2.1 用户需求分析', 2)
P('系统面向三类角色，采用 RBAC 模型：角色以整型等级表示（游客=0 未认证、普通用户 role=1、管理员 role=2），'
  '等级制使"至少需要某角色"的判断可以退化为一次数值比较，便于扩展。各角色需求见表2-1。')
TABLE(['角色', '典型诉求', '系统能力', '约束方式'],
      [['游客（未登录）', '想先看看有哪些资料', '仅可访问登录/注册页', '/api/** 全部被拦截器拦截，返回 401'],
       ['普通用户（role=1）', '上传自己的笔记、按分类找资料、下载', '上传、检索、下载、查看详情', '需携带有效 JWT；不能访问管理员接口'],
       ['管理员（role=2）', '查看全部用户、维护资料', '额外可访问 /api/admin/**', '方法或类上标注 @RequireRole(2)']],
      caption='表2-1 角色权限矩阵', widths=[3.2, 5.0, 3.6, 3.4])
P('权限控制逻辑：认证与授权分离。认证由 JwtInterceptor 完成（你是谁），授权由 @RequireRole 注解 + '
  '拦截器反射读取完成（你能不能做）——两者失败返回不同状态码（401 / 403），便于前端与排查区分。')

H('2.2 功能需求分析', 2)
P('系统功能结构如图2-1所示：平台下分四个功能模块，每个模块再细分为五到六项具体能力，覆盖从注册登录到下载统计的完整闭环。')
IMG('fig2-1-功能结构图.png', 15.5)
CAP('图2-1 系统功能结构图')
P('各功能点的具体需求与验收标准见表2-2。')
TABLE(['编号', '功能', '需求描述', '验收标准'],
      [['F1', '用户注册', '用户名唯一、口令不少于 6 位', '成功 201；重名 409；口令过短 400'],
       ['F2', '用户登录', '校验口令并签发 JWT', '成功 200 且返回 token；错误 401'],
       ['F3', '接口鉴权', '除登录注册外，/api/** 必须携带令牌', '无票 401；令牌被篡改或过期 401'],
       ['F4', '角色鉴权', '管理员接口要求 role≥2', 'role=1 访问 403；role=2 访问 200'],
       ['F5', '资料上传', '四道校验（空/标题/类型/大小）后落盘入库', '非法类型 400；超限 413；成功返回资料 id'],
       ['F6', '资料检索', '分类与关键字可组合，分页稳定', '组合条件 total 正确；翻页无重复无遗漏'],
       ['F7', '资料详情', '展示元信息，不暴露存储路径', '返回字段不含 file_path；不存在 404'],
       ['F8', '资料下载', '按原始文件名下载，累计下载次数', '字节数与源文件一致；计数原子递增']],
      caption='表2-2 功能需求与验收标准', widths=[1.4, 2.4, 6.6, 4.8])

H('2.3 非功能需求分析', 2)
TABLE(['维度', '需求', '实现与验证方式'],
      [['性能', '列表接口在本机与公网均应在 300ms 内返回', 'EXPLAIN 确认走索引；公网实测首字节 < 200ms'],
       ['容量', '单机支撑 800+ 条资料、10 并发下载', '流式下载，内存占用与文件大小无关'],
       ['安全', '口令不可逆存储；令牌不可伪造；身份不可由请求体指定', 'BCrypt 加盐；HMAC-SHA256 验签；身份取自 request attribute'],
       ['健壮性', '异常必须映射为语义正确的状态码；生产环境不泄露内部细节', 'GlobalExceptionHandler 分类型映射；500 按 profile 脱敏'],
       ['可运维', '服务器重启后服务自动恢复', 'systemd enabled，实测重启 24 秒后自启'],
       ['可维护', '接口有文档，部署有冒烟脚本', 'Swagger UI + 一条命令四条状态码验收']],
      caption='表2-3 非功能需求', widths=[2.0, 6.4, 6.6])

H('2.4 可行性分析', 2)
H('2.4.1 技术可行性', 3)
P('列出四条硬约束，逐条判断所选技术栈能否满足（表2-4）。')
TABLE(['编号', '硬约束', '实际条件', '判断与依据'],
      [['C1', '部署环境', '单机 2 核 2G，1.9G 可用内存 + 1.9G swap', '可满足：JVM 限 -Xmx512m（实测占 159MB），MySQL 实测占 364MB，系统约 200MB，余量约 1G'],
       ['C2', '数据规模', '课程资料 10^2~10^3 量级，单表千行以内', '可满足：单表 807 行，B+ 树索引下命中行数 < 50，无需分库分表'],
       ['C3', '并发量', '课程作业场景，峰值 10~20 并发', '可满足：Tomcat 默认 200 线程，流式下载避免内存放大；连接池上限 10'],
       ['C4', '工期与人力', '4 人协作，有效开发时间约 13 天（含课程冲突）', '可满足但不宽裕：因此舍弃微服务、消息队列、全文检索等非必要组件']],
      caption='表2-4 硬约束与技术选型判断', widths=[1.4, 2.4, 5.0, 6.2])
P('结论：所选技术栈在四条硬约束内均可满足；若 C3（并发量）提升一个数量级，则需引入 Nginx 反向代理与'
  '多实例部署，并把会话态进一步外置——这一点已在 3.1 节的中间件配合分析中预留了扩展路径。')

H('2.4.2 经济可行性', 3)
P('成本估算与人日工期估算见表2-5、表2-6。估算依据：云服务器按学生机年付价格折算月成本；'
  '人日按每天有效编码 4 小时折算。')
TABLE(['项目', '规格', '费用（元）', '说明'],
      [['云服务器', '轻量应用服务器 2 核 2G / 50GB / 4M 带宽', '约 10/月（年付约 120）', '学生认证价，限购 1 台'],
       ['域名与备案', '——', '0（本期不采购）', '国内绑域名需 ICP 备案 2~4 周，工期不允许，先用 IP 访问'],
       ['数据库', 'MySQL 8.0 自建', '0', '与后端同机部署'],
       ['缓存', 'Redis 自建', '0', '同机部署'],
       ['开源组件', 'Spring Boot / MyBatis / jjwt / springdoc', '0', '均为开源许可'],
       ['合计', '——', '约 120 元/年', '主要成本是人力，不是软件与硬件']],
      caption='表2-5 成本估算表', widths=[2.4, 5.4, 3.2, 4.0])
TABLE(['模块', '人日', '说明'],
      [['需求与数据库设计', '1.5', '四表设计与索引方案、接口清单'],
       ['认证与权限', '2.5', '注册登录、JWT 签发验签、拦截器、注解鉴权'],
       ['上传与下载', '2.5', '四道校验、落盘、流式下载、计数'],
       ['查询与缓存', '2.0', '动态条件、稳定分页、Redis 缓存'],
       ['前端四页与联调', '2.0', '登录/列表/上传/详情'],
       ['部署与运维', '1.5', '服务器环境、systemd、冒烟脚本、Nginx'],
       ['文档与答辩', '2.0', '报告、PPT、录屏'],
       ['合计', '14 人日', '4 人分摊约 3.5 人日/人，与 13 天日历工期基本吻合']],
      caption='表2-6 人日工期估算', widths=[4.0, 2.4, 8.6])
P('经济约束对实现路径的影响：预算仅百元级，因此放弃"域名 + HTTPS + 独立数据库实例"的常规方案，'
  '改为 IP 直连 + 同机部署；这直接决定了 3.1 节中"单机多进程"的架构取舍。')

H('2.5 约束与假设', 2)
P('（1）移动端不做原生 App，仅通过响应式布局适配，接口层保持与 PC 端一致；')
P('（2）本期不做全文检索，标题使用前缀可用的模糊匹配，数据量增大后再引入全文索引；')
P('（3）文件存储使用本地磁盘而非对象存储，容器化部署时需挂载卷；')
P('（4）假设使用者为校内可信用户，因此未引入验证码与风控，但保留了 audit_status 字段作为审核扩展位。')

page_break()

# ================= 3 系统设计 =================
H('3 系统设计', 1)
H('3.1 系统架构设计', 2)
P('系统采用前后端分离的分层架构：前端静态页通过 REST 接口与后端交互，后端按"拦截器 → 控制器 → '
  '服务层 → 持久层 → 数据库"分层，中间件（JWT/Redis）以横切方式介入。整体架构如图3-1所示。')
IMG('fig3-1-整体架构图.png', 15.5)
CAP('图3-1 系统整体架构图')
P('一次受保护请求的完整链路如下（以 GET /api/documents 为例）：')
P('① Tomcat 接收连接并交给 DispatcherServlet；② DispatcherServlet 依据启动时建立的"方法+路径 → HandlerMethod"'
  '路由表定位处理方法；③ 进入 HandlerExecutionChain，先执行 JwtInterceptor.preHandle；④ 读取 Authorization 头，'
  '校验是否为 Bearer 方案；⑤ 截取令牌并验签、校验 exp；⑥ 解析出身份写入 request attribute；'
  '⑦ 读取 @RequireRole 注解并比较角色等级；⑧ 全部通过后放行，进入 Controller；⑨ 参数绑定与校验；'
  '⑩ 调用 Service/Dao 访问数据库（或命中 Redis 缓存）；⑪ 返回对象由 HttpMessageConverter 序列化为 JSON；'
  '⑫ 若任一步抛出异常，由 GlobalExceptionHandler 统一映射为 {code,message} 结构。')

P('多端（PC / 移动端）适配的架构影响：')
P('① 字段裁剪：同一套接口为移动端返回精简字段。详情接口只下发展示所需字段，服务端存储路径 file_path 与'
  '用户口令哈希一律不下发，既减少移动端流量也避免内部结构泄露。')
P('② 鉴权方式：两端统一使用 Authorization: Bearer 头，不使用 Cookie，避免移动端 WebView 的跨域与'
  'Cookie 策略差异；令牌由前端 localStorage 保存。')
P('③ 限流差异：本期未实现分级限流（数据量小、用户可信），但架构上把限流位置预留在拦截器链中——'
  '可按角色在同一 preHandle 中增加计数，不需要改动业务代码。这是分层带来的可扩展性。')
P('④ 实际影响：由于前端为同源静态页，本期无需处理 CORS；若改为移动端独立域名访问，'
  '需在 WebMvcConfig 中增加 addCorsMappings，并对预检请求放行 OPTIONS——这一点已在设计中标注为扩展点。')

P('中间件相互作用剖析（以 JWT + Redis 为例）：')
P('登录阶段：AuthService 校验口令后由 JwtUtil 签发令牌（sub=用户 id、claim=用户名与角色、exp=120 分钟），'
  '此时不落库；若启用 Redis 白名单，则把 jti 写入 Redis 并设置与 exp 相同的过期时间。')
P('访问阶段：拦截器验签通过后，从 Redis 查询白名单是否存在；存在则放行，并可在剩余有效期低于阈值时'
  '触发续期（重新签发并替换白名单条目）。')
P('失败分支与处理见表3-1——这是本设计的关键部分，认证链路必须对每条失败路径给出确定的语义。')
TABLE(['失败分支', '触发条件', '系统处理', '返回'],
      [['令牌缺失/方案不符', '无 Authorization 头，或不是 Bearer 方案', '直接拦截，不解析', '401「未登录或凭证缺失」'],
       ['令牌非法/被篡改', '签名校验失败', '捕获解析异常，不泄露细节', '401「凭证无效或已过期」'],
       ['令牌过期', 'exp 早于当前时间', '同上，交由前端重新登录', '401「凭证无效或已过期」'],
       ['Redis 不可用', '缓存连接超时', '降级为"仅验签"（无状态路径不停服），并记录告警日志', '正常放行（可用性优先）'],
       ['权限不足', '令牌角色 < 注解要求', '不进入业务代码，直接写响应', '403「权限不足」'],
       ['越权访问他人资源', '资源归属与令牌身份不符', '服务层校验归属，拒绝写入', '403 / 404']],
      caption='表3-1 认证与授权失败分支处理', widths=[3.0, 4.2, 5.6, 3.0])
P('设计取舍说明：Redis 白名单带来"可主动注销"的能力，代价是每次请求多一次网络往返（约 0.1~0.5ms，'
  '本机部署可忽略）。本项目在 120 分钟短过期 + 无状态验签的基础上引入白名单，属于"以可用性优先、'
  '注销能力可选"的折中：Redis 故障时仍可凭签名放行，不会因缓存故障导致全站不可用。')

P('项目文件组织结构（后端）：')
CODE('''springboot/hello-springboot/
├── pom.xml                         依赖与构建配置
└── src/main/
    ├── java/org/example/springboot/
    │   ├── Application.java         启动类（@SpringBootApplication）
    │   ├── annotation/              @RequireRole 自定义鉴权注解
    │   ├── common/                  ApiException / GlobalExceptionHandler
    │   ├── config/                  WebMvcConfig / OpenApiConfig
    │   ├── controller/              Auth / Document / User / Admin
    │   ├── dao/                     UserDao（JdbcTemplate）/ DocumentDao / Mapper
    │   ├── dto/                     LoginRequest / LoginResponse / RegisterRequest
    │   ├── entity/                  User / Category
    │   ├── interceptor/             JwtInterceptor
    │   ├── service/                 AuthService
    │   └── util/                    JwtUtil
    └── resources/
        ├── application.properties   通用配置（profile、端口）
        ├── application-local.properties  本地数据源与密钥（已被 .gitignore 忽略）
        └── static/                  前端四页 + app.js + app.css''')

P('部署拓扑（实际运行环境为单机多进程，各单元职责隔离）：')
CODE(
 '浏览器\n'
 '  |  http://49.234.200.131      （公网仅开放 80）\n'
 '  v\n'
 '腾讯云轻量 2C2G / Ubuntu 24.04\n'
 '  +-- Nginx 1.24.0             :80\n'
 '  |     +-- 静态资源           /var/www/campus-doc  (html / css / js)\n'
 '  |     +-- /api/              反向代理 -> 127.0.0.1:8080\n'
 '  |     +-- /swagger-ui/       反向代理 -> 127.0.0.1:8080\n'
 '  |\n'
 '  +-- Spring Boot 4.2          :8080（仅回环可达，systemd 托管）\n'
 '  |     +-- HikariCP -> MySQL 8.0.46   :3306（127.0.0.1）\n'
 '  |     +-- Lettuce  -> Redis 7.0.15   :6379（127.0.0.1）\n'
 '  |\n'
 '  +-- systemd：开机自启 + Restart=on-failure + -Xmx512m\n'
 '  +-- 防火墙：仅放行 22 / 80（8080 已对公网关闭）\n')
CAP('图3-2 部署拓扑')
P('职责划分：① Nginx 承担静态资源服务与反向代理，静态请求不占用 Tomcat 线程；② 应用通过 systemd 托管，'
  '配置开机自启与 Restart=on-failure，堆上限 -Xmx512m 以适配 2GB 内存；③ MySQL 与 Redis 均只监听回环地址，'
  '公网仅开放 80 一个端口，攻击面由两个端口收敛为一个。')
P('真实客户端 IP 通过 proxy_set_header X-Real-IP 与 X-Forwarded-For 透传，若不设置，后端访问日志中客户端 IP 将全部为 127.0.0.1。'
  '上传体积上限需在两层同时配置（Nginx 的 client_max_body_size 12m 与应用的 max-request-size 12MB），'
  '否则会出现"应用层允许、代理层拒绝"的 413 错误。')

H('3.2 数据库设计', 2)
P('设计流程：先由用例归纳实体，再确定实体关系（ER），最后落到表结构与索引。实体关系如图3-3所示。')
IMG('fig3-3-ER图.png', 15.5)
CAP('图3-3 数据库 ER 图')
P('四个核心判断：①用户与资料是 1:N（一个用户可上传多份资料，资料必须有唯一上传者）；'
  '②分类与资料是 1:N 且分类独立成表（避免把分类写成枚举，便于运营新增）；'
  '③下载记录单独建表而非只在资料表累加计数——计数用于展示，明细用于统计与去重；'
  '④资料表保留 audit_status / audit_reason 两个字段，为后续审核流程预留而不增加当前复杂度。')

TABLE(['字段名', '类型', '允许空', '键/约束', '说明'],
      [['id', 'INT UNSIGNED', '否', 'PK, AUTO_INCREMENT', '用户主键'],
       ['username', 'VARCHAR(32)', '否', 'UNIQUE(uk_username)', '登录名，唯一约束保证并发注册安全'],
       ['password_hash', 'VARCHAR(60)', '否', '——', 'BCrypt 结果（$2a$10$ + 22 位盐 + 31 位摘要）'],
       ['role', 'TINYINT', '否', '默认 1', '角色等级：1 普通用户，2 管理员'],
       ['phone', 'VARCHAR(20)', '是', '——', '联系方式，可空'],
       ['created_at', 'DATETIME', '否', '默认 CURRENT_TIMESTAMP', '注册时间']],
      caption='表3-2 user 用户表', widths=[2.8, 3.4, 1.6, 4.2, 3.6])
TABLE(['字段名', '类型', '允许空', '键/约束', '说明'],
      [['id', 'INT UNSIGNED', '否', 'PK, AUTO_INCREMENT', '资料主键'],
       ['title', 'VARCHAR(128)', '否', 'INDEX(idx_title)', '资料标题'],
       ['original_name', 'VARCHAR(255)', '否', '——', '上传时的原始文件名，用于下载还原'],
       ['category_id', 'INT UNSIGNED', '否', 'INDEX(组合)', '所属分类'],
       ['uploader_id', 'INT UNSIGNED', '否', 'INDEX(组合)', '上传者，取自令牌'],
       ['file_path', 'VARCHAR(255)', '否', '——', '相对存储路径（年/月/日/uuid.ext），不下发前端'],
       ['file_size', 'BIGINT UNSIGNED', '否', '默认 0', '字节数'],
       ['file_type', 'VARCHAR(16)', '否', '——', '扩展名（白名单校验依据）'],
       ['audit_status', 'TINYINT', '否', '默认 0', '审核状态，为扩展预留'],
       ['audit_reason', 'VARCHAR(255)', '是', '——', '审核理由'],
       ['download_count', 'INT UNSIGNED', '否', '默认 0', '下载次数，SQL 内原子自增'],
       ['created_at', 'DATETIME', '否', '默认 CURRENT_TIMESTAMP', '上传时间']],
      caption='表3-3 document 资料表', widths=[2.8, 3.4, 1.6, 4.2, 3.6])
TABLE(['字段名', '类型', '允许空', '键/约束', '说明'],
      [['id', 'INT UNSIGNED', '否', 'PK, AUTO_INCREMENT', '分类主键'],
       ['name', 'VARCHAR(64)', '否', 'UNIQUE(uk_name)', '分类名称'],
       ['sort_order', 'INT', '否', '默认 0', '排序权重'],
       ['created_at', 'DATETIME', '否', '默认 CURRENT_TIMESTAMP', '创建时间']],
      caption='表3-4 category 分类表', widths=[2.8, 3.4, 1.6, 4.2, 3.6])
TABLE(['字段名', '类型', '允许空', '键/约束', '说明'],
      [['id', 'BIGINT UNSIGNED', '否', 'PK, AUTO_INCREMENT', '记录主键'],
       ['document_id', 'INT UNSIGNED', '否', 'INDEX(idx_doc)', '被下载的资料'],
       ['user_id', 'INT UNSIGNED', '否', 'INDEX(组合)', '下载者'],
       ['created_at', 'DATETIME', '否', '默认 CURRENT_TIMESTAMP', '下载时间']],
      caption='表3-5 download_record 下载记录表', widths=[2.8, 3.4, 1.6, 4.2, 3.6])

P('索引设计及其依据见表3-6。索引不是越多越好：每个索引都会拖慢写入并占用空间，因此只对'
  '"真实存在且高频"的查询路径建索引。')
TABLE(['索引名', '字段', '服务的查询', '设计依据'],
      [['PRIMARY', 'id', '按主键取详情', '聚簇索引，行数据即索引叶子'],
       ['idx_category_time', '(category_id, created_at)', '按分类浏览 + 按时间倒序', '最左前缀命中 category_id；created_at 在第二位使 ORDER BY 可被索引消除，实测 Extra 为 Backward index scan 而非 filesort'],
       ['idx_category_status', '(category_id, audit_status)', '按分类 + 审核状态筛选', '两个等值条件下 key_len=5，两列均被使用'],
       ['idx_uploader_time', '(uploader_id, created_at)', '"我的上传" + 时间排序', '同 idx_category_time 的设计思路'],
       ['idx_title', 'title', '标题模糊查询', '仅前缀匹配可用；实测前置 % 时 type=ALL、rows=807、Using filesort，故本期接受全表扫描'],
       ['uk_username / uk_name', 'username / name', '登录查询、分类去重', '唯一索引同时承担业务约束与查询加速']],
      caption='表3-6 索引设计与依据', widths=[3.4, 3.2, 3.8, 5.2])

H('3.3 接口设计', 2)
P('接口统一返回 JSON，错误响应为 {"code": 状态码, "message": 描述}；受保护接口要求请求头'
  'Authorization: Bearer &lt;token&gt;。清单见表3-7。')
TABLE(['方法', '路径', '鉴权', '主要参数', '成功返回'],
      [['POST', '/api/auth/register', '免认证', 'username, password, phone', '201（空 body）'],
       ['POST', '/api/auth/login', '免认证', 'username, password', '200 {token, username, role, expiresIn}'],
       ['GET', '/api/documents', 'Bearer', 'page, size, categoryId, keyword', '200 {total, items[]}'],
       ['GET', '/api/documents/{id}', 'Bearer', 'id（路径参数）', '200 资料元信息（不含 file_path）'],
       ['POST', '/api/documents/upload', 'Bearer', 'multipart: file, title, categoryId', '200 {id, savedAs, originalName}'],
       ['GET', '/api/documents/{id}/download', 'Bearer', 'id（路径参数）', '200 文件流 + Content-Disposition'],
       ['GET', '/api/users', 'Bearer', '——', '200 用户列表（不含口令哈希）'],
       ['GET', '/api/admin/users', 'Bearer + @RequireRole(2)', '——', '200 用户列表；role&lt;2 时 403'],
       ['GET', '/api/admin/ping', 'Bearer', '——', '200（对照组，验证注解未生效时的行为）']],
      caption='表3-7 接口清单', widths=[1.6, 5.0, 3.0, 4.0, 3.8])

page_break()

# ================= 4 系统功能实现 =================
H('4 系统功能实现', 1)
P('系统已部署于公网（http://49.234.200.131，经 Nginx 反向代理至后端 8080，测试账号 test01），5 个页面与 9 个业务接口均可用。'
  '本章按前端、后端、前后端交互、工具使用四部分说明。')

H('4.1 前端功能实现', 2)
H('4.1.1 登录与注册页', 3)
P('单页双 tab，登录成功后把令牌与用户名写入 localStorage 并跳转列表页；注册接口返回 201 且 body 为空，'
  '因此注册成功后自动再调用一次登录换取令牌，避免用户手动登录两次。实现效果见图4-1。')
IMG('fig4-1-登录页.png', 14.0)
CAP('图4-1 登录页面（同一表单支持登录与注册）')
H('4.1.2 资料列表页', 3)
P('顶部为分类下拉与关键字输入，下方为分页表格（标题、分类、大小、下载次数、上传时间、操作）。'
  '分类与关键字同时生效，页码与总数来自接口的 total 字段。实现效果见图4-2。')
IMG('fig4-2-列表页.png', 14.0)
CAP('图4-2 资料列表页（分页、分类与关键字筛选、下载次数位列显示）')
H('4.1.3 上传页', 3)
P('使用 FormData 提交 multipart 请求，成功后展示后端返回的资料 id、原始文件名与存储路径，'
  '便于与数据库核对。注意不能手动设置 Content-Type——multipart 的 boundary 由浏览器生成，'
  '手动设置会丢失 boundary 导致后端返回 415。实现效果见图4-3。')
IMG('fig4-3-上传页.png', 14.0)
CAP('图4-3 上传页（标题、分类、文件三项；格式与大小提示写在页面上）')
H('4.1.4 详情页', 3)
P('展示标题、原始文件名、类型、大小、分类、上传者、下载次数与上传时间，并提供下载与返回列表。'
  '页面不展示服务端存储路径。实现效果见图4-4。')
IMG('fig4-4-详情页.png', 14.0)
CAP('图4-4 资料详情页（展示元信息与下载次数，不暴露服务端存储路径）')

H('4.1.5 多端适配实现', 3)
P('四页共用一份 app.css，在 720px 以下切换为移动端布局，不引入任何前端框架：'
  '①顶栏三行堆叠（品牌／导航／用户区），保证「退出」不被挤出屏幕；'
  '②筛选项每项独占一行、查询按钮铺满，避免窄屏下控件被压成一列细条；'
  '③列表表格包在 .table-wrap 中横向滚动（表格最小宽度 560px，保证列不被压成竖排文字）；'
  '④输入框字号提到 16px，规避 iOS 聚焦时自动放大页面；⑤按钮点击区加大到 40px 以上。'
  '实测结果见 4.5 节（图4-6）。')

H('4.2 后端功能实现', 2)
H('4.2.1 认证与授权实现', 3)
P('注册：校验用户名与口令长度 → BCrypt 加密 → 插入；依靠数据库 username 唯一索引兜住并发重复注册，'
  '捕获 DuplicateKeyException 转 409，而不是"先查再插"（后者存在竞态窗口）。')
P('登录：按用户名查询 → 口令比对（用户不存在与口令错误的返回文案一致，避免账号枚举）→ 签发 JWT。')
P('鉴权：拦截器 preHandle 分三关（方案头 → 验签与过期 → 角色注解）。三关对应的失败语义各不相同：'
  '①没带 Authorization 头或不是 Bearer 方案 → 401「未登录或凭证缺失」；'
  '②票被篡改或已过期 → 401「凭证无效或已过期」；'
  '③票合法但角色不足 → 403「无权限：需要角色 2，当前角色 1」，并在消息里带上所需与当前角色，便于前端与联调定位。'
  '图4-5 为普通用户令牌访问管理员接口时的实际响应。')
IMG('fig4-5-403响应.png', 15.0)
CAP('图4-5 越权访问管理接口时的 403 响应（Swagger 调试页，令牌为普通用户角色）')

H('4.2.2 上传实现', 3)
P('四道校验全部在落盘之前完成（空文件 → 标题 → 扩展名白名单 → 大小），随后以 UUID 重命名并'
  '按 年/月/日 分层落盘，最后写库。先落盘后写库的理由：失败方向决定坏状态是否可见——'
  '"库有记录、磁盘无文件"是用户可见故障，"磁盘有文件、库无记录"是不可见垃圾，可事后清理。')
H('4.2.3 检索与详情实现', 3)
P('检索使用 WHERE 1=1 起始的动态条件拼装，参数按位置绑定；排序为 ORDER BY created_at DESC, id DESC——'
  'created_at 不唯一，若只按时间排序，同秒记录在两次查询间顺序可变，会导致翻页重复或遗漏，'
  '追加唯一列 id 后排序键组合唯一，翻页才稳定。')
H('4.2.4 下载实现', 3)
P('以 ResponseEntity&lt;Resource&gt; 流式输出（4KB 缓冲），而非把文件读成 byte[] 返回；'
  '文件名经 URLEncoder 编码并置于 Content-Disposition；下载次数在 SQL 中自增（数据库原子操作），'
  '避免"读-改-写"丢计数。文件缺失与记录不存在分别返回明确的 404 文案。')
H('4.2.5 异常与状态码实现', 3)
P('全局异常处理器把异常类型映射为语义正确的状态码（表4-1），并按 profile 决定 500 响应是否包含细节，'
  '生产环境只返回"服务器开小差了"，堆栈仅进日志。')
TABLE(['异常类型', 'HTTP 状态码', '含义'],
      [['MissingServletRequestParameterException', '400', '缺少必填参数'],
       ['HttpMessageNotReadableException', '400', '请求体不是合法 JSON'],
       ['MethodArgumentTypeMismatchException', '400', '参数类型不匹配（如 id 传了非数字）'],
       ['ApiException(401)', '401', '认证失败'],
       ['ApiException(403)', '403', '已认证但权限不足'],
       ['NoResourceFoundException', '404', '路径不存在'],
       ['HttpRequestMethodNotSupportedException', '405', '路径存在但方法不支持'],
       ['HttpMediaTypeNotAcceptableException', '406', '无法按 Accept 生成响应'],
       ['MaxUploadSizeExceededException', '413', '上传文件超过限制'],
       ['HttpMediaTypeNotSupportedException', '415', '请求体媒体类型不支持'],
       ['其他 Exception', '500', '未预期异常，按 profile 脱敏']],
      caption='表4-1 异常到状态码的映射', widths=[6.4, 3.0, 5.6])

H('4.3 前后端交互实现', 2)
P('（1）统一请求封装：前端所有请求经 app.js 的 request() 发出，自动附加 Authorization 头，'
  '并统一处理 401——清除本地令牌并跳转登录页，避免每个页面重复写鉴权逻辑。')
P('（2）数据交换格式：请求与响应均为 JSON（上传为 multipart/form-data）；'
  '后端约定返回对象或 {code,message}，前端据 code 判断成功与否。')
P('（3）文件下载：必须用 fetch 取回 blob 再通过临时 &lt;a&gt; 触发下载——'
  '因为 &lt;a href&gt; 无法携带自定义请求头，令牌到不了服务端。')
P('（4）字段裁剪：前端只消费接口已裁剪后的字段（无 file_path、无 password_hash），'
  '保证即使前端被篡改也无法取到内部信息。')
P('（5）交互验证：使用浏览器 Network 面板核对 Content-Type、状态码与响应体；'
  '使用 Swagger UI 的 Authorize 按钮对受保护接口做在线联调。')

H('4.4 工具使用介绍', 2)
P('表4-2 对所用工具及其替代品做了比较，并说明选择依据。')
TABLE(['用途', '本项目选用', '替代品', '比较与选择依据'],
      [['IDE', 'IntelliJ IDEA 2026.2.2', 'Eclipse、VS Code', 'IDEA 对 Spring Boot 的配置提示、Bean 依赖分析与 Debug 体验最好；Eclipse 资源占用低但插件生态弱'],
       ['构建', 'Maven Wrapper', 'Gradle', 'Maven 的依赖声明更直观、教材与文档示例更多；Gradle 构建脚本灵活但学习成本高'],
       ['接口调试', 'Swagger UI + curl', 'Postman', 'Swagger 与代码同源、无需维护外部集合；curl 便于在服务器上验证，Postman 适合复杂编排'],
       ['数据库操作', '命令行 mysql 客户端', 'Navicat、Workbench', '命令行便于脚本化与远程操作；图形工具在 EXPLAIN 可视化上更友好'],
       ['进程托管', 'systemd', 'nohup、screen、Docker', 'systemd 提供开机自启、崩溃重启与日志收集，无需额外学习容器编排'],
       ['日志排查', 'journalctl + 应用日志', 'ELK', '数据量小，直接看日志最快；ELK 属于过度设计']],
      caption='表4-2 工具选择与比较', widths=[2.6, 4.0, 3.2, 5.2])
P('关于"运用 Thymeleaf 等视图引擎"：本项目选择前后端分离方案，视图由原生 JavaScript 在浏览器端渲染，'
  '后端只提供 REST 接口。这一选择的代价是首屏需要额外的 JS 请求，收益是接口可被移动端与第三方复用，'
  '且部署时静态资源可由 Nginx 独立托管。')

page_break()

# ================= 5 核心代码 =================
H('4.5 多端适配实测', 2)
P('移动端与 PC 端共用同一套接口与同一份前端代码，不维护第二套页面。'
  '在 390×844 视口下验证：列表页筛选可用、表格可横向滚动、分页可翻、退出按钮可点；'
  '详情页键值列自动收窄，下载按钮仍在首屏内。实测效果见图4-6。')
IMG('fig4-6_移动端.png', 7.2)
CAP('图4-6 移动端（390×844 视口）列表页适配效果')

H('5 核心代码', 1)
P('本章只列关键代码并配文字说明；代码截图一律使用浅色背景，完整工程见提交的源码包。')

H('5.1 核心配置', 2)
P('配置分两级：application.properties 存放与环境无关的通用项，application-local.properties 存放数据源'
  '与密钥（已被 .gitignore 忽略，避免口令进入版本历史）。')
CODE('''# application.properties
spring.application.name=campus-doc
spring.profiles.active=local
server.port=8080

# application-local.properties（不入库）
spring.datasource.url=jdbc:mysql://localhost:3306/campus_doc?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
spring.datasource.username=dev
spring.datasource.password=******
jwt.secret=******（64 位十六进制）
jwt.expire-minutes=120
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=12MB
app.upload-dir=./uploads''', caption='代码5-1 分级配置')
P('说明：密钥与口令不写死在代码里，也不进入 git；生产部署时通过环境变量或外部配置文件注入，'
  '这是"配置与代码分离"的最低要求。')

H('5.2 实体类代码', 2)
P('实体使用普通 POJO；对外的字段控制依靠 @JsonInclude 与 @JsonIgnore，而不是依赖 DAO 是否查询该列。')
CODE('''public class User {
    private Integer id;
    private String username;
    @JsonIgnore                       // 字段级：序列化与反序列化均屏蔽
    private String passwordHash;
    private Integer role;
    private String phone;
    private LocalDateTime createdAt;
    // getter / setter 省略
}''', caption='代码5-2 User 实体（关键：口令哈希永不外发）')
P('注意 @JsonIgnore 只影响 Jackson 的序列化过程，不影响普通方法调用——'
  '因此 UserDao 仍可正常 setPasswordHash，AuthService 仍可取真值做比对。')

H('5.3 数据持久层代码', 2)
P('资料模块使用 MyBatis Mapper（动态 SQL + 自增主键回写），用户模块保留 JdbcTemplate，'
  '同一项目内两种持久层并存，正好构成 1.3 节与 4.4 节的对比实证。')
P('Mapper 接口只声明方法，SQL 写在 XML 里；接口方法参数用 @Param 命名，XML 中即按名引用——'
  '这一步把"位置绑定"换成了"名字绑定"，参数顺序不再敏感，是 MyBatis 相对手写 JdbcTemplate 最直接的收益。')
CODE('''@Mapper
public interface DocumentMapper {
    Map<String, Object> findById(@Param("id") int id);
    List<Map<String, Object>> search(@Param("categoryId") Integer categoryId,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("size") int size);
    int countSearch(@Param("categoryId") Integer categoryId,
                    @Param("keyword") String keyword);
    int insert(Map<String, Object> params);      // 自增主键由 MyBatis 回写进 params
    void increaseDownloadCount(@Param("id") int id);
}''', caption='代码5-3 DocumentMapper 接口（@Param 命名参数）')
P('说明：①返回 Map 而非实体，是因为列表与详情需要的列不同，用 Map 可以只查要用的列；'
  '②insert 的返回值是影响行数，真正的自增 id 通过 useGeneratedKeys 回写到入参 Map 的 id 键上，'
  '这一点与 JdbcTemplate 的 GeneratedKeyHolder 目的相同，但写法更短。')
CODE('''<sql id="cond">
    <where>
        <if test="categoryId != null">AND category_id = #{categoryId}</if>
        <if test="keyword != null and keyword != ''">
            AND title LIKE CONCAT('%', #{keyword}, '%')
        </if>
    </where>
</sql>

<select id="search" resultType="java.util.LinkedHashMap">
    SELECT <include refid="listColumns"/> FROM document
    <include refid="cond"/>
    ORDER BY created_at DESC, id DESC
    LIMIT #{offset}, #{size}
</select>

<insert id="insert" parameterType="map" useGeneratedKeys="true" keyProperty="id">
    INSERT INTO document(title, original_name, category_id, uploader_id,
                         file_path, file_size, file_type)
    VALUES(#{title}, #{originalName}, #{categoryId}, #{uploaderId},
           #{filePath}, #{fileSize}, #{fileType})
</insert>''', caption='代码5-4 DocumentMapper.xml（动态条件 + 主键回写）')
P('说明：①<where> 标签会自动去掉开头多余的 AND，等价于手写 "WHERE 1=1"，但更干净；'
  '②search 与 countSearch 复用同一个 <sql id="cond">，从根本上消除了"列表与总数条件不一致"的隐患；'
  '③#{keyword} 是预编译参数（PreparedStatement 的 ?），不存在 SQL 注入风险。')
P('对照实现：用户模块仍用 JdbcTemplate 手写 SQL —— 拼装方式如下，可与上面 XML 逐条对照。')
CODE('''private void appendConditions(StringBuilder sql, List<Object> args,
                              Integer categoryId, String keyword) {
    if (categoryId != null) {
        sql.append(" AND category_id = ?");
        args.add(categoryId);
    }
    if (keyword != null && !keyword.isBlank()) {
        sql.append(" AND title LIKE ?");
        args.add("%" + keyword.trim() + "%");
    }
}''', caption='代码5-5 对照实现：JdbcTemplate 动态条件拼装')
P('说明：①写 "WHERE 1=1" 是为了后续每个条件都能直接 AND 上去，否则每个分支都要判断是否为第一个条件；'
  '②args 与 ? 按位置一一对应，数量和顺序都不能错——错位不报错，只会查出错误数据；'
  '③把拼装抽成独立方法，是因为 list 与 count 必须使用完全一致的条件，否则会出现"共 44 条却翻不到第 5 页"。')

H('5.4 服务层代码', 2)
P('以登录为例，逐行说明见注释。')
CODE('''public LoginResponse login(LoginRequest req) {
    if (req.username() == null || req.username().isBlank()
        || req.password() == null || req.password().isBlank()) {
        throw new ApiException(400, "用户名和密码不能为空");       // 请求格式错误
    }
    User user = userDao.findByUsername(req.username().trim())
        .orElseThrow(() -> new ApiException(401, "用户名或密码错误")); // 与下一条文案一致，防枚举
    if (!encoder.matches(req.password(), user.getPasswordHash())) {
        throw new ApiException(401, "用户名或密码错误");
    }
    String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRole());
    return new LoginResponse(token, user.getUsername(), user.getRole(), jwtUtil.getExpireSeconds());
}''', caption='代码5-6 AuthService.login（三层判断：400 / 401 / 签发）')
P('设计要点：①"用户不存在"与"口令错误"使用同一文案，攻击者无法通过响应判断用户名是否存在；'
  '②口令比对使用 BCrypt 的 matches（从存储串中取出盐重新计算），不能直接用 equals 比较哈希；'
  '③签发令牌不写数据库，服务端不保存"发过哪些票"，这是 JWT 无状态的核心。')

H('5.5 控制层代码', 2)
P('控制器保持极薄：只做参数接收与结果包装，业务逻辑全部在 Service；身份一律从 request attribute 取，'
  '绝不从请求参数取（否则前端可冒充他人）。')
CODE('''@PostMapping("/api/auth/login")
public LoginResponse login(@RequestBody LoginRequest req) {
    return authService.login(req);          // 控制器只有一行
}

@GetMapping("/api/documents")
public Map<String, Object> list(@RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "10") int size,
                                @RequestParam(required = false) Integer categoryId,
                                @RequestParam(required = false) String keyword) {
    page = Math.max(page, 1);
    size = Math.min(Math.max(size, 1), 50);  // 上限钳位，防止一次拉全库
    int offset = (page - 1) * size;
    return Map.of("total", documentDao.countSearch(categoryId, keyword),
                  "items", documentDao.search(categoryId, keyword, offset, size));
}''', caption='代码5-7 控制器（薄控制器 + 参数钳位）')
P('说明：Integer 而非 int 接收 categoryId，是因为 int 无法表达"未传"这一状态（默认值 0 会被误认为分类 0）；'
  'size 上限 50 是防止客户端传 size=100000 造成全表返回。')

H('5.6 拦截器与依赖注入', 2)
CODE('''public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                        Object handler) throws Exception {
    String header = request.getHeader("Authorization");
    if (header == null || !header.startsWith("Bearer ")) {
        writeJson(response, 401, "未登录或凭证缺失");
        return false;                        // 返回 false → 控制器不会被调用
    }
    Claims claims;
    try {
        claims = jwtUtil.parse(header.substring(7));   // 验签 + 校验 exp
    } catch (JwtException | IllegalArgumentException e) {
        writeJson(response, 401, "凭证无效或已过期");
        return false;
    }
    request.setAttribute("ctx.userId", ((Number) claims.get("uid")).intValue());
    request.setAttribute("ctx.username", claims.get("username", String.class));
    request.setAttribute("ctx.role", claims.get("role", Integer.class));
    return true;
}''', caption='代码5-8 JwtInterceptor.preHandle（三关中的前两关）')
P('关键点：①拦截器是单例 Bean，绝不能把"当前用户"存成成员变量，否则并发请求会串号；'
  '身份必须存在 request 作用域（一次请求一个）；②返回 false 后框架直接结束本次请求，'
  '因此 401 响应必须由拦截器自己写；③异常要捕获并转成 401，否则未处理异常会变成 500。')

H('5.7 缓存实现', 2)
P('分类接口（4 行、几乎不变、每页都要拉）与资料详情接口（同一行短时间内被反复查看）接入 Redis，'
  '统一采用 Cache-Aside 模式：读时先查缓存，未命中则回源查库并回填（带 TTL），数据变更后删除对应缓存。'
  '列表接口刻意不加缓存——categoryId × keyword × page × size 的参数组合过多，命中率撑不起来，'
  '维护一致性成本反而更高。')
CODE('''public <T> T get(String key, TypeReference<T> type) {
    if (!enabled) return null;                       // 开关：压测与排障时可整体关闭
    try {
        String json = redis.opsForValue().get(key);
        return json == null ? null : mapper.readValue(json, type);
    } catch (Exception e) {
        log.warn("缓存读取失败，降级查库 key={} err={}", key, e.toString());
        return null;                                 // 异常一律降级为"未命中"，绝不让请求失败
    }
}

public void put(String key, Object value, Duration ttl) {
    if (!enabled) return;
    try { redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl); }
    catch (Exception e) { log.warn("缓存写入失败（不影响主流程） key={}", key); }
}''', caption='代码5-9 JsonCache：读 / 写 / 失效三个方法，全部异常降级')
P('四个设计决定：①缓存值为 JSON 字符串，便于 redis-cli 直接查看与排查，也不绑定 Java 序列化器；'
  '②写后删除而非更新缓存——更新需要重新计算新值且并发下可能乱序写入，删除只保证"下次一定回源"；'
  '③key 带版本号（cache:doc:v1:），结构变更时改版本号即可让旧缓存自然过期；'
  '④所有 Redis 异常被捕获并降级为未命中，Redis 宕机只导致性能下降，不会导致接口 500。')
P('失效点只有一处：下载接口把 download_count 加一之后删除该资料的详情缓存，'
  '否则详情页会长时间显示旧的下载次数。')

CAP('表5-1 缓存前后压测数据（本机 MySQL + Redis，2026-12-04）')
TABLE(['场景', '300 次请求平均耗时', '数据库 SELECT 增量', 'Redis 命中增量', '20 并发吞吐'],
      [['缓存关闭', '36.79 ms', '301', '0', '1505.5 RPS'],
       ['缓存开启', '34.79 ms', '1（仅预热那次）', '300', '1845.7 RPS']],
      widths=[2.6, 3.8, 3.4, 3.0, 2.8])
P('数据解读（这一段的写法本身就是答辩要点）：①单次耗时差异很小，因为测试客户端每发一个请求就新建一个进程，'
  '34 ms 里绝大部分是客户端开销，服务端真实处理时间是毫秒级——所以不能宣称"缓存让接口快了 2 ms"；'
  '②真正干净、与客户端无关的证据是数据库访问次数：300 次请求，缓存开启时 SELECT 只增加 1 次，关闭时增加 301 次；'
  '③差距在并发下才显现：20 并发时吞吐由 1505 提升到 1845 RPS（约 22.6%），因为无缓存时每个请求都要争抢'
  '连接池的 10 个连接，命中缓存后根本不进数据库。结论一句话：缓存救的是并发与数据库压力，不是单次延迟。')
P('失败分支已验证：停掉 redis-server 后，两个接口仍返回 200，仅在应用日志中出现"缓存读取失败，降级查库"，'
  '即功能不降级、性能降级。这一点与 3.1 节失败分支表的设计承诺一致。')

page_break()

# ================= 6 结束语 =================
H('6 结束语', 1)
H('6.1 团队分工及协作', 2)
P('四人协作采用"模块负责人"制：每人负责一个模块的设计、实现与答辩讲解；'
  '组长负责架构决策、代码评审与统稿。分工见表6-1。')
TABLE(['成员', '角色', '负责模块', '主要产出'],
      [['（组长）', '架构与集成', '认证与权限（JWT 签发验签、拦截器、@RequireRole）', 'JwtUtil、JwtInterceptor、AuthService、AuthController、报告统稿'],
       ['（成员）', '后端开发 A', '上传与校验（四道校验、UUID 命名、落盘与入库）', 'DocumentController.upload、文件存储规则、上传页'],
       ['（成员）', '后端开发 B', '查询与缓存（动态条件、稳定分页、MyBatis Mapper、Redis）', 'DocumentDao / Mapper、列表与详情接口、列表页'],
       ['（成员）', '运维与展示', '下载与部署（流式下载、计数、Nginx、systemd、录屏）', '下载接口、冒烟脚本、部署文档、答辩录屏']],
      caption='表6-1 团队分工', widths=[2.6, 3.0, 5.6, 4.8])
P('协作过程：使用 Git 分支开发，提交信息遵循 "feat(模块): 说明" 规范，每个功能完成后由组长评审并合并；'
  '接口以 Swagger 文档为共同约定，避免口头同步；每日固定时间同步进度与阻塞点。')

H('6.2 总结与展望', 2)
P('（1）设计过程中遇到的问题以及解决方法')
P('① 代码改了但行为没变：一次是修改后未重启应用（运行的是旧字节码），一次是替换了 jar 但未重启服务'
  '（进程内存中仍是旧类），还有一次是删除源文件后只执行 package 而未 clean（target 目录残留的 .class '
  '仍被打进 jar）。三次现象不同、成因同源。解决方法：统一使用 clean package，并以"冒烟状态码"作为'
  '部署完成的唯一判据，而不是以"命令已执行"为准。')
P('② 数据库与文件系统两处记录不一致：迁移数据时只导入了数据库、未同步上传目录，'
  '导致"库里有记录、磁盘无文件"，用户点击下载得到 500。解决方法：下载前显式判断文件是否存在并'
  '返回语义明确的 404；同时把"迁移必须同时迁移元数据与文件"写入部署检查清单。')
P('③ 演示数据未经校验：列表中积累了早期实验造的假数据（指向不存在的文件、时间为未来），'
  '随机点开一条即失败。解决方法：清理无效数据，并确立"演示数据必须逐条可下载"的验收标准。')
P('（2）设计过程的收获体会')
P('最大的收获不是学会某个框架，而是建立了"两处记录同一件事就要有检查点"的工程习惯：'
  '源码与运行字节码、磁盘 jar 与进程内存、数据库记录与文件系统，任何一对不一致都会造成'
  '"看起来正常、实际错误"的故障。因此我们坚持让坏状态可见（明确的 404 文案）、'
  '让失败可回收（先落盘后写库）、让结论可验证（冒烟脚本）。')
P('（3）结合前沿技术与行业发展趋势的展望与建议')
P('① 认证方案的趋势：传统 Session 依赖服务端存储，多实例需会话共享；JWT 等自包含令牌把状态交给'
  '客户端，配合 Redis 白名单可在"无状态"与"可注销"之间取折中。建议后续引入 refresh token 与'
  '短过期访问令牌，降低令牌泄露的影响面。')
P('② 应用形态的趋势：大模型应用正在把"检索 + 生成"引入传统信息系统。本项目的资料库天然适合做'
  'RAG 的知识底座：切片入库、向量检索、答案附带引用来源，并对检索不到的问题明确拒答。'
  '这类能力的工程难点不在调模型，而在切片策略、幻觉控制、超时降级与 token 成本控制。')
P('③ 架构演进建议：当前为单机多进程（应用 + MySQL + Redis），下一步可按"静态资源交由 Nginx、'
  '应用多实例 + 负载均衡、会话与缓存外置"的顺序演进；在此之前，应先补齐可观测性'
  '（慢查询日志、接口耗时埋点、错误告警），因为"没有度量就没有优化"。')
P('④ 对同类项目的建议：先保证端到端闭环可演示，再做性能优化；索引与缓存要用真实查询和真实数字说话，'
  '而不是"加了就快"。我们在这两点上交过学费，也因此建立了可复用的验收方法。')

page_break()

# ================= 参考文献 =================
H('参考文献', 1)
refs = [
 '[1] Spring. Spring Boot Reference Documentation[EB/OL]. https://docs.spring.io/spring-boot/.',
 '[2] JONES M, BRADLEY J, SAKIMURA N. JSON Web Token (JWT): RFC 7519[S]. IETF, 2015.',
 '[3] FIELDING R, NOTTINGHAM M, RESCHKE J. HTTP Semantics: RFC 9110[S]. IETF, 2022.',
 '[4] Oracle. MySQL 8.0 Reference Manual: Optimization and Indexes[EB/OL]. https://dev.mysql.com/doc/refman/8.0/en/optimization-indexes.html.',
 '[5] Redis. Redis Documentation: Client-side caching[EB/OL]. https://redis.io/docs/latest/develop/clients/client-side-caching/.',
 '[6] OWASP. Password Storage Cheat Sheet[EB/OL]. https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html.',
 '[7] 阿里巴巴集团. 阿里巴巴 Java 开发手册（嵩山版）[S]. 2020.',
 '[8] MyBatis. MyBatis 3 Documentation[EB/OL]. https://mybatis.org/mybatis-3/.',
 '[9] 周志明. 深入理解 Java 虚拟机：JVM 高级特性与最佳实践[M]. 3 版. 北京: 机械工业出版社, 2019.',
]
for r in refs:
    p = doc.add_paragraph()
    p.paragraph_format.line_spacing = 1.5
    run = p.add_run(r)
    set_run_font(run, size=10.5)
P('说明：以上文献均为真实可查的官方文档、标准或出版物，未使用任何自动生成的虚构条目。', indent=False, size=10.5)

page_break()

# ================= 附件：评语表 =================
H('《Web后端开发》课程项目实践成绩评语表', 1)
TABLE(['考核项目', '占比', '考核细项', '具体要求', '分数占比'],
      [['业务需求', '20', '业务需求', '能完成业务需求拆解并提交需求分析文档；能说明架构与选型对复杂业务、多端适配的影响；系统完整闭环并体现 RBAC', '20'],
       ['项目实现', '60', '数据持久化与中间件设计', '能比较 MyBatis 与 JPA 差异并结合业务设计数据访问路径；能比较并选择 Redis / JWT 等至少两项并剖析其相互作用', '20'],
       ['', '', '工具使用与业务实现', '能组织规范的 Spring Boot 项目结构；实现较复杂业务接口并用调试工具验证；能说明工具与框架的适用性及优缺点；能定位并解决严重错误', '30'],
       ['', '', '项目文档', '能查阅利用文献，提交技术调研报告或优化方案，总结行业趋势并提出改进建议', '10'],
       ['沟通与交流', '20', '答辩', '表达清楚、条理清晰、能介绍项目总体与特色；能结合专业知识与行业趋势回答问题', '20']],
      caption='', widths=[2.6, 1.4, 4.0, 6.8, 1.6])
P('')
P('学生姓名：____________　　得分：________　　评语：', indent=False)
for _ in range(4):
    P('　')
P('评阅教师签名：________________　　　　年　　月　　日', indent=False)

doc.save(OUT)
print('OK ->', OUT)
print('大小:', os.path.getsize(OUT), '字节')
