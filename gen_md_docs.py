import os, re
from pathlib import Path

ROOT = Path(r"D:\travel-guide")
OUT = ROOT / "项目源码"
OUT.mkdir(exist_ok=True)

LANG = {".java": "java", ".vue": "vue", ".js": "javascript", ".sql": "sql",
        ".yml": "yaml", ".yaml": "yaml", ".json": "json", ".xml": "xml",
        ".properties": "properties", ".css": "css", ".html": "html"}

def lang_of(p):
    return LANG.get(p.suffix.lower(), "")

def read_text(p):
    for enc in ("utf-8", "utf-8-sig", "gbk"):
        try:
            return p.read_text(encoding=enc)
        except UnicodeDecodeError:
            continue
    return p.read_text(encoding="utf-8", errors="replace")

def tree(path, prefix="", depth=0, max_depth=3):
    """生成目录树"""
    if depth > max_depth:
        return []
    lines = []
    items = sorted([x for x in path.iterdir() if x.name not in
                    ("node_modules", "target", "dist", ".git", "__pycache__")],
                   key=lambda x: (x.is_file(), x.name))
    for i, item in enumerate(items):
        last = i == len(items) - 1
        conn = "└── " if last else "├── "
        if item.is_dir():
            lines.append(prefix + conn + item.name + "/")
            lines.extend(tree(item, prefix + ("    " if last else "│   "), depth + 1, max_depth))
        else:
            lines.append(prefix + conn + item.name)
    return lines

def count_lines(p):
    try:
        return len(read_text(p).splitlines())
    except Exception:
        return 0

# ============ 1. 项目总览 ============
java_files = sorted((ROOT / "backend/src").rglob("*.java"))
vue_files = sorted((ROOT / "frontend/src").rglob("*.vue"))
js_files = sorted((ROOT / "frontend/src").rglob("*.js"))
sql_files = sorted((ROOT / "docs/db").glob("*.sql"))

java_lines = sum(count_lines(f) for f in java_files)
vue_lines = sum(count_lines(f) for f in vue_files)
js_lines = sum(count_lines(f) for f in js_files)

# 后端按包分类
pkgs = {}
for f in java_files:
    rel = f.relative_to(ROOT / "backend/src/main/java/com/lzq/travel")
    pkg = rel.parts[0] if len(rel.parts) > 1 else "root"
    pkgs.setdefault(pkg, []).append(f)

md = []
md.append("# 旅游攻略分享平台 · 项目源码汇总\n")
md.append("> **毕业设计作品**　|　廖正秋　|　学号 202403020109　|　娄底职业技术学院 电子信息工程学院 软件技术专业 24级软件1班\n")
md.append("> \n")
md.append("> 题目：**基于 Spring Boot + Vue 技术的旅游攻略分享平台的设计与实现**\n")
md.append("\n---\n")
md.append("## 一、项目概况\n")
md.append("| 项目 | 内容 |\n|---|---|")
md.append("| 项目名称 | 旅游攻略分享平台（travel-guide） |")
md.append("| 题目 | 基于 Spring Boot + Vue 技术的旅游攻略分享平台的设计与实现 |")
md.append("| 作者 | 廖正秋 |")
md.append("| 学号 | 202403020109 |")
md.append("| 班级 | 24级软件1班 |")
md.append("| 指导教师 | 易连结（校内）、易咏波（校外） |")
md.append("| 后端 | Spring Boot 3.2.11 + MyBatis-Plus 3.5.8 + MySQL 8 + JWT |")
md.append("| 前端 | Vue 3 + Vite 6 + Element Plus + Pinia + Axios |")
md.append("| 数据库 | MySQL 8，27 张业务表 |")
md.append(f"| 规模 | 后端 {len(java_files)} 个 Java 类（{java_lines:,} 行）、前端 {len(vue_files)} 个 Vue 组件 + {len(js_files)} 个 JS 模块（{vue_lines+js_lines:,} 行） |")
md.append("")
md.append("## 二、代码统计\n")
md.append("| 类型 | 文件数 | 行数 |\n|---|---:|---:|")
md.append(f"| Java（后端） | {len(java_files)} | {java_lines:,} |")
md.append(f"| Vue 组件（前端） | {len(vue_files)} | {vue_lines:,} |")
md.append(f"| JS 模块（前端） | {len(js_files)} | {js_lines:,} |")
md.append(f"| SQL 脚本（数据库） | {len(sql_files)} | {sum(count_lines(f) for f in sql_files):,} |")
md.append("")
md.append("后端各包构成：\n")
md.append("| 包名 | 文件数 | 职责 |\n|---|---:|---|")
PKG_DESC = {
    "controller": "REST 接口层，接收请求并校验参数",
    "service": "业务逻辑层，承载审核、结算、退款等核心规则",
    "mapper": "持久层，MyBatis-Plus 通用 Mapper",
    "entity": "实体层，与数据库表一一对应",
    "dto": "数据传输对象，接收前端参数",
    "common": "通用返回结构、异常与全局异常处理",
    "config": "配置类（分页插件、静态资源、拦截器、初始化）",
    "security": "JWT 签发解析、鉴权拦截器、当前用户上下文",
    "task": "定时任务（订单超时关闭）",
}
for pkg, files in sorted(pkgs.items(), key=lambda x: -len(x[1])):
    if pkg == "root":
        continue
    md.append(f"| `{pkg}` | {len(files)} | {PKG_DESC.get(pkg, '—')} |")
md.append("")
md.append("## 三、文档导航\n")
md.append("| 文档 | 内容 |\n|---|---|")
md.append("| [01-数据库设计.md](01-数据库设计.md) | 27 张表结构说明 + 完整建库脚本 |")
md.append("| [02-后端代码.md](02-后端代码.md) | 105 个 Java 类完整源码（按包分组） |")
md.append("| [03-前端代码.md](03-前端代码.md) | 51 个 Vue 组件与 JS 模块完整源码 |")
md.append("")
md.append("## 四、项目目录结构\n")
md.append("```")
md.append("travel-guide/")
md.extend(tree(ROOT, max_depth=2))
md.append("```")
md.append("")
md.append("## 五、快速运行\n")
md.append("**1. 数据库**\n")
md.append("```bash")
md.append("mysql -u root -p < docs/db/schema-current.sql")
md.append("```")
md.append("")
md.append("**2. 后端**\n")
md.append("```bash")
md.append("cd backend")
md.append("mvn spring-boot:run")
md.append("# 默认端口 8080，数据库连接见 src/main/resources/application.yml")
md.append("```")
md.append("")
md.append("**3. 前端**\n")
md.append("```bash")
md.append("cd frontend")
md.append("npm install")
md.append("npm run dev")
md.append("# 默认访问 http://localhost:5173")
md.append("```")
md.append("")
md.append("**4. 演示账号**\n")
md.append("| 角色 | 账号 | 密码 |\n|---|---|---|")
md.append("| 普通用户 | demo | 123456 |")
md.append("| 管理员 | admin | 123456 |")
md.append("")
md.append("---\n")
md.append("*本文档由项目源码自动汇总生成，用于在 GitHub 上直接浏览完整代码。*")

(OUT / "00-项目总览.md").write_text("\n".join(md), encoding="utf-8")
print(f"OK 00-项目总览.md  ({len(chr(10).join(md)):,} 字符)")

# ============ 2. 数据库设计 ============
schema = ROOT / "docs/db/schema-current.sql"
tables_md = ROOT / "docs/db/schema-tables.md"

md = []
md.append("# 数据库设计\n")
md.append("> 数据库：`travel_guide`　|　字符集：utf8mb4　|　表数量：27 张\n")
md.append("\n## 一、业务域划分\n")
md.append("| 业务域 | 包含表 |\n|---|---|")
md.append("| 用户权限域 | user、role、user_role、user_follow、notification、browse_history |")
md.append("| 内容互动域 | guide、guide_image、guide_tag、tag、category、comment、review、like_record、collect_record、report |")
md.append("| 资源域 | destination、spot、spot_image |")
md.append("| 交易域 | product、cart_item、orders、order_item、payment、refund、coupon、user_coupon |")
md.append("")
if tables_md.exists():
    md.append("## 二、表结构明细\n")
    content = read_text(tables_md)
    # 去掉一级标题，整体降级
    content = re.sub(r"^# 表结构明细\s*$", "", content, flags=re.M)
    content = re.sub(r"^## 表 (\d+)：", r"### 表 \1：", content, flags=re.M)
    md.append(content.strip())
    md.append("")
if schema.exists():
    md.append("## 三、完整建库脚本\n")
    md.append("> 以下为 `docs/db/schema-current.sql` 的完整内容，可直接执行建库建表。\n")
    md.append("```sql")
    md.append(read_text(schema).strip())
    md.append("```")
(OUT / "01-数据库设计.md").write_text("\n".join(md), encoding="utf-8")
print(f"OK 01-数据库设计.md ({len(chr(10).join(md)):,} 字符)")

# ============ 3. 后端代码 ============
md = []
md.append("# 后端代码（Spring Boot）\n")
md.append(f"> 共 {len(java_files)} 个 Java 类，{java_lines:,} 行\n")
md.append("\n## 目录\n")
for pkg, files in sorted(pkgs.items(), key=lambda x: x[0]):
    if pkg == "root":
        continue
    md.append(f"- [{pkg}（{len(files)} 个）](#{pkg})")
md.append("")
for pkg, files in sorted(pkgs.items(), key=lambda x: x[0]):
    if pkg == "root":
        continue
    md.append(f"\n## {pkg}\n")
    md.append(f"> {PKG_DESC.get(pkg, '')}\n")
    for f in files:
        rel = f.relative_to(ROOT)
        md.append(f"\n### `{f.name}`\n")
        md.append(f"路径：`{str(rel).replace(chr(92), '/')}`\n")
        md.append(f"```{lang_of(f)}")
        md.append(read_text(f).rstrip())
        md.append("```")
(OUT / "02-后端代码.md").write_text("\n".join(md), encoding="utf-8")
print(f"OK 02-后端代码.md  ({len(chr(10).join(md)):,} 字符)")

# ============ 4. 前端代码 ============
groups = {}
for f in vue_files + js_files:
    rel = f.relative_to(ROOT / "frontend/src")
    grp = rel.parts[0] if len(rel.parts) > 1 else "root"
    groups.setdefault(grp, []).append(f)

md = []
md.append("# 前端代码（Vue 3）\n")
md.append(f"> 共 {len(vue_files)} 个 Vue 组件 + {len(js_files)} 个 JS 模块，{vue_lines + js_lines:,} 行\n")
md.append("\n## 目录\n")
GRP_DESC = {
    "views": "页面组件（前台 + 后台）",
    "components": "可复用组件",
    "api": "接口封装",
    "router": "路由配置",
    "stores": "Pinia 状态管理",
    "utils": "工具函数",
    "assets": "静态资源",
}
for grp in sorted(groups):
    md.append(f"- [{grp}（{len(groups[grp])} 个）](#{grp})")
md.append("")
for grp in sorted(groups):
    md.append(f"\n## {grp}\n")
    if grp in GRP_DESC:
        md.append(f"> {GRP_DESC[grp]}\n")
    for f in sorted(groups[grp]):
        rel = f.relative_to(ROOT)
        md.append(f"\n### `{f.name}`\n")
        md.append(f"路径：`{str(rel).replace(chr(92), '/')}`\n")
        md.append(f"```{lang_of(f)}")
        md.append(read_text(f).rstrip())
        md.append("```")
(OUT / "03-前端代码.md").write_text("\n".join(md), encoding="utf-8")
print(f"OK 03-前端代码.md ({len(chr(10).join(md)):,} 字符)")

print("\n=== 生成完成 ===")
for f in sorted(OUT.glob("*.md")):
    print(f"  {f.name}: {f.stat().st_size/1024:.0f} KB")
