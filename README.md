# Travel Guide Platform (旅游攻略分享平台)

Spring Boot 3.2 + MyBatis-Plus + Vue 3 + MySQL graduation project.

## Quick Start

双击 **`一键启动.bat`**，脚本按顺序完成：启动 MySQL 服务（会弹 UAC 提权，点「是」）→ 启动后端 → 启动前端 → 自动打开浏览器。
启动完成后访问 **http://localhost:5173**，后台管理在 **http://localhost:5173/admin**。

| 脚本 | 用途 |
|---|---|
| `一键启动.bat` | 启动全部服务。已在运行的服务自动跳过，可反复双击，不会重复占端口 |
| `一键停止.bat` | 按端口停止前端与后端，不影响其他 node / java 程序；MySQL 保留 |
| `重启后端.bat` | 改完 Java 代码后使用：停后端 → Maven 重新打包 → 启动 → 等待就绪 |

`一键启动.bat` 支持两个可选参数：`--rebuild`（强制重新打包后端）、`--no-browser`（不自动开浏览器）。
`start.bat` 保留为兼容入口，实际转发到 `一键启动.bat`。

> 三个脚本均为 **GBK 编码 + CRLF 换行**。批处理里用 `call` / `goto` 跳转时，UTF-8 中文会让 cmd 的字节偏移错位，
> 因此不要改成 UTF-8；用记事本或 VS Code 编辑均可正常显示。

## 桌面快捷方式

已在**桌面**和**开始菜单**创建 **`旅游攻略平台`** 快捷方式，使用 `app.ico` 图标。双击入口 `打开应用.bat` 时会智能判断：

- 后端和前端都在运行 → 静默打开浏览器，不弹 UAC、不留黑窗口；
- 任一服务未运行 → 自动调用 `一键启动.bat` 完成启动，再打开浏览器。

快捷方式窗口模式设为最小化，所以正常情况下只看到浏览器弹出，体验接近原生应用。

另外桌面还有两个**开发工具**快捷方式：

| 快捷方式 | 目标 | 说明 |
|---|---|---|
| `IntelliJ IDEA` | `D:\devtools\idea\bin\idea64.exe` | 双击直接打开 `backend` 项目，图标取自 IDEA 安装目录 |
| `MySQL 数据库` | MySQL 26.10 命令行客户端 | 免密直连 `travel_guide` 库，UTF-8 编码，中文不乱码 |
| `MySQL Workbench` | MySQL Workbench 8.0 CE v26.10.0 | **图形界面客户端**（winget 安装），双击打开后可点选库表 |

> MySQL 命令行快捷方式带明文密码（本机开发用），密码是 `123456`。进去后执行 `SHOW TABLES;` 查看表。
>
> Workbench 首次打开需手动新建连接：点 `+`，Host=`localhost`、Port=`3306`、Username=`root`、Password=`123456`，
> 然后 Test Connection 即可。保存后以后双击直接进。

## Paths (all English)

| Item | Path |
|---|---|
| Project root | `D:\travel-guide` |
| Backend | `D:\travel-guide\backend` |
| Frontend | `D:\travel-guide\frontend` |
| JDK 17 | `D:\devtools\jdk-17.0.21+9` (link) |
| Node 20 | `D:\devtools\node-v20.19.0-win-x64` (link) |
| Maven | `D:\devtools\apache-maven-3.9.16` (link) |
| MySQL | localhost:3306, db `travel_guide` |

`D:\devtools\*` are directory junctions pointing to the real software. They work
like normal folders but do not duplicate the files.

## Demo Accounts

| Account | Password | Role |
|---|---|---|
| admin | 123456 | Administrator (content audit, user management, order processing) |
| demo | 123456 | Normal user (publish guides, comments, orders) |

## Manual Start (IDE)

- Backend: open `backend` in IntelliJ IDEA, run `TravelGuideApplication` (run config included).
- Frontend: open `frontend` in VS Code, terminal: `npm run dev`.

## Database

建库统一使用 `docs/db/00-init-all.sql`（自动建库 + 27 张表 + 演示数据）：

```bash
mysql --default-character-set=utf8mb4 -uroot -p < docs/db/00-init-all.sql
```

> 注意：`backend/src/main/resources/schema.sql` 与 `demo-data.sql` 是早期版本（仅 19 张表），
> 已过期，缺少优惠券、退款、举报、评价、关注、通知、浏览历史等功能所需的 8 张表，**请勿使用**。

## Ports

- MySQL: 3306
- Backend: 8080
- Frontend: 5173 (proxies `/api` to 8080)
