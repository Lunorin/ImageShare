# ImageShare · 图像分享与图像标注系统

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-brightgreen)
![Vue](https://img.shields.io/badge/Vue-3.5-42b883)
![MySQL](https://img.shields.io/badge/MySQL-8.x-4479A1)

一个基于 **Vue 3 + Spring Boot 3 + MySQL** 的前后端分离 Web 应用，面向图像分享、解释性标注和公共查询场景。系统支持图像分享者、图像标注者和系统管理员三类用户，提供图像批量上传、免费/付费标注任务、多角度多次标注、脱敏公共查询、标注者授权管理和系统数据备份等功能。

> 本项目为《Web应用开发》课程综合实验项目，适合课程演示、学习和二次开发。

## 目录

- [项目简介](#项目简介)
- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [项目结构](#项目结构)
- [安装与运行](#安装与运行)
  - [环境要求](#环境要求)
  - [克隆项目](#克隆项目)
  - [初始化数据库](#初始化数据库)
  - [配置后端](#配置后端)
  - [启动后端](#启动后端)
  - [启动前端](#启动前端)
  - [验证安装](#验证安装)
- [使用说明](#使用说明)
  - [图像分享者](#图像分享者)
  - [图像标注者](#图像标注者)
  - [系统管理员](#系统管理员)
  - [图像查询](#图像查询)
  - [业务规则说明](#业务规则说明)
- [接口概览](#接口概览)
- [配置项说明](#配置项说明)
- [常见问题](#常见问题)
- [已知限制与注意事项](#已知限制与注意事项)
- [数据库初始化脚本](#数据库初始化脚本)

## 项目简介

图像分享与图像标注系统围绕“图像分享—任务分配—多角度标注—脱敏查询—后台管理”的闭环设计：

- **图像分享者**：注册账户后，可一次上传 1～10 张图像，为每张图像填写基本情况，并选择免费或付费标注方式。
- **图像标注者**：由管理员创建并授权，登录后查看任务、图像信息、分享者基本信息和已有标注，并可从不同角度、在不同日期对同一图像多次提交解释性标注。
- **系统管理员**：查看用户列表，创建标注者账户，授权或停用标注者，执行系统数据备份并查看备份记录。
- **公共查询**：提供去除分享者和标注者身份信息的图像与标注查询接口，并支持按图像描述或标注内容进行关键词检索。

## 功能特性

- **账号与认证**
  - 访客可自行注册成为图像分享者。
  - 用户登录时需选择角色，角色必须与账户实际角色一致。
  - 基于 JWT 的登录态，支持退出登录和令牌失效。
  - 前端路由守卫 + 后端拦截器双重校验。
- **图像上传**
  - 一次上传 1～10 张图像，单张不超过 10MB，支持 JPG/JPEG、PNG、GIF、BMP、WEBP。
  - 每张图像填写基本情况文字信息。
  - 支持免费标注、付费指定标注者两种模式；付费模式需指定已授权标注者及截止时间。
  - 支持阿里云 OSS 或本地 `uploads/` 存储；上传失败会自动清理已保存文件。
- **图像标注**
  - 任务列表支持“待标注 / 已完成 / 全部”筛选。
  - 查看图像大图、基本情况、分享者显示名称、邮箱、简介和注册时间。
  - 同一图像可多次、多角度标注，标注时间由系统自动记录。
  - 免费任务领取、付费任务指派和过期状态自动联动。
- **公共查询**
  - 按图像描述或标注内容搜索。
  - 分页浏览图像卡片、标注摘要和图片放大预览。
  - 返回字段中不包含分享者、标注者身份信息及密码等敏感字段。
- **权限管理**
  - 管理员创建标注者账户，并可按角色、状态筛选用户。
  - 支持授权/停用标注者；停用后登录会被拒绝，已登录会话的后续请求也会被拒绝。
- **系统备份**
  - 管理员可执行全量备份，生成带时间戳的 zip 压缩包。
  - 备份内容包含用户、图像、标注、备份记录的 JSON 数据，以及本地 `uploads/` 中的图像文件。
  - 支持查看历史备份记录。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 前端框架 | Vue 3.5、Vite 6、Element Plus 2.9 |
| 前端状态与路由 | Pinia 2.3、Vue Router 4.5、Axios 1.7 |
| 后端框架 | Java 17、Spring Boot 3.5.16 |
| 持久层 | MyBatis-Plus 3.5.17、MySQL 8.x |
| 认证 | java-jwt 4.4.0、JWT 拦截器、角色注解 |
| 图像存储 | 阿里云 OSS SDK 3.17.4 / 本地 `uploads/` 目录 |
| 构建与部署 | Maven、Vite、Nginx（可选） |

## 系统架构

```mermaid
flowchart LR
    V["浏览器<br/>Vue 3 + Element Plus<br/>Vite / Vue Router / Pinia / Axios"]
    S["Spring Boot 3<br/>Controller → Service → Mapper"]
    DB[("MySQL 8<br/>image_share_annotate")]
    OSS[("阿里云 OSS<br/>启用 OSS 时")]
    LOCAL["本地 uploads/<br/>未启用 OSS 时"]

    V -->|"HTTP /api · JWT"| S
    S --> DB
    S -->|"OSS SDK"| OSS
    S -.->|"本地文件"| LOCAL
```

- **开发环境**：浏览器访问 `http://localhost:5173`，Vite 将 `/api` 请求代理到 `http://localhost:8080`。
- **生产环境**：将前端 `dist/` 交给 Nginx，由 Nginx 提供静态资源并将 `/api` 反向代理到后端。
- 后端通过 `ApiPrefixFilter` 兼容带 `/api` 前缀的请求，前端统一使用相对路径 `/api`。

## 项目结构

```text
ImageShare/
├── ImageShareBackend/
│   └── ImageShare/
│       ├── pom.xml
│       └── src/main/
│           ├── java/com/lunorin/
│           │   ├── controller/       # 认证、图像、分享者、标注者、公共查询、管理员接口
│           │   ├── service/          # 业务逻辑、OSS 存储服务
│           │   ├── mapper/           # MyBatis-Plus 数据访问
│           │   ├── pojo/ vo/         # 实体、请求体、分页和视图对象
│           │   ├── config/           # /api 前缀、CORS、拦截器、日期格式、静态资源映射
│           │   ├── interceptor/      # 登录与角色鉴权拦截器
│           │   ├── exception/        # 业务异常和统一异常处理
│           │   └── utils/            # JWT、Token 黑名单、参数校验
│           └── resources/
│               ├── application.yml   # 数据源、文件上传、OSS 配置
│               └── application-local.yml  # 本地 OSS 敏感配置（已忽略，不建议提交）
├── ImageShareFrontend/
│   ├── src/
│   │   ├── api/                      # Axios 接口封装
│   │   ├── views/                    # 登录、注册、上传、标注、查询、管理页面
│   │   ├── components/               # 布局、图像卡片、标注时间线
│   │   ├── router/ stores/ utils/
│   │   └── styles/
│   ├── .env                          # 前端接口地址和文件地址
│   ├── vite.config.js                # 开发服务器和 /api 代理
│   └── package.json
├── ImageShareDB/                     # 数据库目录（建表脚本见本文末尾）
└── README.md
```

主要入口文件：

- 后端启动类：[ImageShareApplication.java](ImageShareBackend/ImageShare/src/main/java/com/lunorin/ImageShareApplication.java)
- 后端配置：[application.yml](ImageShareBackend/ImageShare/src/main/resources/application.yml)
- 前端入口：[main.js](ImageShareFrontend/src/main.js)
- 前端接口封装：[src/api](ImageShareFrontend/src/api)
- 开发代理配置：[vite.config.js](ImageShareFrontend/vite.config.js)

## 安装与运行

### 环境要求

| 环境 | 版本要求 |
| --- | --- |
| JDK | 17 或更高版本 |
| Maven | 3.8+（也可以使用 IntelliJ IDEA 内置的 Maven） |
| Node.js | 18+，建议 20+ |
| MySQL | 8.0+ |
| 浏览器 | Chrome、Microsoft Edge、Firefox 等主流桌面浏览器 |

默认端口：

- 后端：`8080`
- 前端开发服务器：`5173`
- MySQL：`3306`

项目当前**不依赖 Redis**。启用 OSS 时，需要对阿里云 OSS 有访问权限。

### 克隆项目

```bash
git clone https://github.com/Lunorin/ImageShare.git
cd ImageShare
```

### 初始化数据库

1. 启动 MySQL 8。
2. 在 MySQL 客户端（DataGrip、Navicat、MySQL Workbench、命令行等）中执行本文末尾的[数据库初始化脚本](#数据库初始化脚本)。
3. 脚本会创建数据库 `image_share_annotate`，以及 `users`、`images`、`annotations`、`backup_records` 四张表和三个演示账户。

如果使用命令行，可以先将文末 SQL 保存为 `ImageShareDB/init.sql`，然后在项目根目录执行：

```bash
mysql -u root -p < ImageShareDB/init.sql
```

> 数据库名、表结构和演示账户以脚本为准；如果你的数据库名不同，需要同步修改后端配置 `spring.datasource.url`。
>
> 如果使用 Windows PowerShell，不能用 `<` 做输入重定向；可以在 `cmd` 中执行上面的 mysql 命令，或者直接在 DataGrip、Navicat、MySQL Workbench 等客户端中打开并运行 SQL 脚本。

### 配置后端

后端主要配置文件位于：

`ImageShareBackend/ImageShare/src/main/resources/application.yml`

请根据本机环境修改数据源配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/image_share_annotate?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: 你的MySQL密码
```

项目支持两种图像存储方式：

#### 方式一：本地存储（默认，最简单）

不需要额外配置。`application.yml` 中默认：

```yaml
app:
  upload-dir: uploads
  backup-dir: backups
  oss:
    enabled: false
```

上传的图像会保存到后端运行目录下的 `uploads/images/` 中，数据库保存相对路径，图片通过 `http://localhost:8080/files/...` 访问。

#### 方式二：阿里云 OSS

如果需要把图像保存到 OSS，请在后端资源目录下新建 `application-local.yml`（该文件已加入 `.gitignore`，**不要提交到 GitHub**），示例：

```yaml
app:
  oss:
    enabled: true
    endpoint: https://oss-cn-beijing.aliyuncs.com
    access-key-id: ${OSS_ACCESS_KEY_ID:}
    access-key-secret: ${OSS_ACCESS_KEY_SECRET:}
    bucket-name: 你的Bucket名称
    url-prefix: https://你的Bucket名称.oss-cn-beijing.aliyuncs.com
```

然后设置环境变量：

```powershell
# Windows PowerShell
$env:OSS_ACCESS_KEY_ID="你的AccessKeyId"
$env:OSS_ACCESS_KEY_SECRET="你的AccessKeySecret"
```

```bash
# macOS / Linux
export OSS_ACCESS_KEY_ID="你的AccessKeyId"
export OSS_ACCESS_KEY_SECRET="你的AccessKeySecret"
```

也可以只在本机配置文件中填入密钥，但不要提交到公开仓库。OSS 的 Endpoint、区域、Bucket 名称和访问域名需要与你的 OSS 控制台一致。

> 说明：当前实现直接返回 OSS 公网 URL，因此 Bucket 需要允许公共读；也可以自行扩展为私有 Bucket + 签名 URL。`application-local.yml` 在 Spring Boot 默认的 `local` profile 中加载（`spring.profiles.active` 默认为 `local`）。

### 启动后端

推荐使用 IntelliJ IDEA：

1. 用 IntelliJ IDEA 打开 `ImageShareBackend/ImageShare`（该目录下包含 `pom.xml`）。
2. 等待 Maven 依赖加载完成。
3. 运行主类 `com.lunorin.ImageShareApplication`。
4. 看到类似 `Tomcat started on port(s): 8080` 的日志即启动成功。

也可以使用 Maven 命令行：

```bash
cd ImageShareBackend/ImageShare
mvn spring-boot:run
```

或者先打包再用 jar 启动：

```bash
cd ImageShareBackend/ImageShare
mvn clean package -DskipTests
java -jar target/ImageShare-0.0.1-SNAPSHOT.jar
```

启动前请确保 MySQL 正在运行，并且 `image_share_annotate` 数据库及表已初始化。若启用 OSS，还需确认 OSS 配置完整。

### 启动前端

```bash
cd ImageShareFrontend
npm install
npm run dev
```

启动后在浏览器访问：

```text
http://localhost:5173
```

前端开发服务器配置：

- API 基础地址：`VITE_API_BASE_URL=/api`（见 `.env`）
- 开发代理：Vite 将 `/api` 请求转发到 `http://localhost:8080`，并去掉 `/api` 前缀
- 图片基础地址：`VITE_FILE_BASE_URL=http://localhost:8080`

如果后端端口不是 `8080`，请同步修改：

1. `ImageShareFrontend/vite.config.js` 中的 `server.proxy['/api'].target`
2. `ImageShareFrontend/.env` 中的 `VITE_FILE_BASE_URL`（使用本地存储时）

### 验证安装

打开 `http://localhost:5173/login`，使用初始化脚本创建的演示账号登录。登录时需要选择与账号实际角色一致的角色：

| 角色 | 用户名 | 密码 | 登录后首页 |
| --- | --- | --- | --- |
| 系统管理员 | `admin` | `123456` | `/admin` |
| 图像分享者 | `sharer` | `123456` | `/sharer/upload` |
| 图像标注者 | `annotator` | `123456` | `/annotator` |

也可以直接用接口检查后端是否启动：

```bash
curl http://localhost:8080/api/public/images
```

如果返回统一的 `{ "code": 0, "message": "success", "data": ... }` 结构，说明后端、数据库和公共查询接口工作正常。

## 使用说明

### 图像分享者

1. 点击登录页的“注册成为分享者”，填写用户名、密码、显示名称、邮箱和个人简介，完成注册。
2. 在登录页选择“分享者”角色并登录。
3. 进入“上传图像”页面，点击或拖拽选择 1～10 张图像。
4. 在“图像基本情况”中填写图像描述（最多 500 字）。
5. 选择标注方式：
   - **免费标注**：图像进入待标注池，由任意已授权标注者领取。
   - **付费标注**：填写已授权标注者的用户 ID 和截止时间（必须晚于当前时间）。标注者 ID 可以在管理员后台的用户列表中查看。
6. 点击“上传”，成功后可在“最近上传”中看到图像及其状态、标注数量。
7. 通过顶部“图像查询”查看公共查询内容（当前前端查询页位于登录后的布局中）。

### 图像标注者

1. 标注者账户由系统管理员创建并授权；请先向管理员确认用户名、密码和用户 ID。
2. 在登录页选择“标注者”角色登录。
3. 进入“标注任务”工作台，左侧可筛选“待标注 / 已完成 / 全部”任务。
4. 选择图像，查看大图、图像基本情况、分享者显示名称、邮箱、个人简介、注册时间，以及已有标注。
5. 选择标注角度（构图、色彩、情感、主题、光影、技术等），填写解释性标注内容并提交。
6. 同一图像可以多次提交不同角度的标注；系统自动记录提交日期和服务器时间。
7. 免费任务首次标注成功后，由该标注者继续补充后续多角度标注；付费任务仅对指定标注者可见。

### 系统管理员

1. 使用管理员账号登录，进入“管理后台”。
2. 在用户列表中按角色筛选和分页查看用户，列表显示 ID、用户名、显示名称、角色、授权状态和创建时间。
3. 点击“创建标注者”创建新的标注者账户，填写用户名、密码、显示名称和邮箱。
4. 对标注者执行“授权/停用”操作；停用后该标注者无法登录，已登录会话的后续请求也会被拒绝。
5. 在“系统备份”区域点击“执行全量备份”，系统生成 zip 备份包并刷新备份记录。
6. 在备份记录中查看备份 ID、状态、大小和创建时间。

### 图像查询

1. 登录后点击顶部导航的“图像查询”。
2. 输入关键词，搜索图像描述或标注内容。
3. 浏览图像卡片及前两条标注摘要，点击图片可以放大预览。
4. 页面不显示分享者用户名、显示名称、邮箱、简介、注册时间等个人信息，也不显示标注者身份信息。

> 说明：后端公共接口 `/api/public/images` 和 `/api/public/images/{imageId}` 不需要 Token，支持匿名调用；但当前前端 `/query` 页面位于登录后的路由布局中，访问界面需要先登录。

### 业务规则说明

- **免费任务**：上传后状态为 `pending`，进入待标注池；任一已授权标注者首次提交标注后变为 `annotated`，后续由该标注者继续补充标注。
- **付费任务**：上传后状态为 `assigned`，仅指定标注者可见；截止时间前提交标注后变为 `annotated`；超过截止时间仍未标注时变为 `expired`，不再允许标注。
- **多次标注**：同一图像允许存在多条解释性标注；每次提交都会生成新记录，不覆盖历史标注。
- **标注日期**：由服务器自动记录，前端无法修改。
- **付费说明**：系统内的“付费标注”只表示付费/加急任务类型，用于指定标注者并设置截止时间，不接入真实在线支付渠道。

## 接口概览

- 基础地址：`http://localhost:8080/api`
- 认证方式：除注册、登录和公共查询外，在请求头中携带 `Authorization: Bearer <token>`
- 统一响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

分页数据结构为 `data.list`、`data.page`、`data.size`、`data.total`。业务状态码包括 `0`（成功）、`40001`（参数错误）、`40101`（未登录/Token 无效）、`40301`（无权限）、`40401`（资源不存在）、`40901`（数据冲突）和 `50000`（服务器内部错误）。

| 模块 | 主要接口 |
| --- | --- |
| 认证 | `POST /api/auth/register`、`POST /api/auth/login`、`GET /api/auth/me`、`POST /api/auth/logout` |
| 图像分享者 | `POST /api/images/upload`、`GET /api/sharer/images`、`GET /api/sharer/images/{imageId}` |
| 图像标注者 | `GET /api/annotator/tasks`、`GET /api/annotator/tasks/{imageId}`、`POST /api/images/{imageId}/annotations`、`GET /api/images/{imageId}/annotations` |
| 公共查询 | `GET /api/public/images`、`GET /api/public/images/{imageId}` |
| 管理员 | `GET /api/admin/users`、`POST /api/admin/users/annotator`、`PUT /api/admin/users/{id}/authorize`、`POST /api/admin/backup`、`GET /api/admin/backups` |

上传接口 `POST /api/images/upload` 使用 `multipart/form-data`：

- `files`：1～10 个图像文件
- `metadata`：与 `files` 顺序一致的 JSON 数组字符串，每项包含 `description`、`annotationMode`，付费模式还需 `paidAnnotatorId` 和 `deadline`

## 配置项说明

| 位置 | 配置项 | 说明 |
| --- | --- | --- |
| `ImageShareBackend/ImageShare/src/main/resources/application.yml` | `spring.datasource.*` | MySQL 连接地址、用户名和密码 |
| 同上 | `spring.servlet.multipart.max-file-size` | 默认 `10MB`，单张图像上限 |
| 同上 | `spring.servlet.multipart.max-request-size` | 默认 `110MB`，单次上传请求上限 |
| 同上 | `app.upload-dir` | 本地图像目录，默认 `uploads` |
| 同上 | `app.backup-dir` | 备份目录，默认 `backups` |
| 同上 | `app.oss.enabled` | 默认 `false`；设置为 `true` 时使用 OSS |
| `application-local.yml` | `app.oss.endpoint` / `bucket-name` / `url-prefix` | OSS 服务地址、Bucket 和图片访问前缀 |
| `application-local.yml` | `app.oss.access-key-id` / `access-key-secret` | OSS 访问凭证，建议通过环境变量注入，不提交到仓库 |
| `ImageShareFrontend/.env` | `VITE_API_BASE_URL` | 前端 API 基础地址，开发环境为 `/api` |
| `ImageShareFrontend/.env` | `VITE_FILE_BASE_URL` | 本地图片文件访问前缀，默认 `http://localhost:8080` |
| `ImageShareFrontend/vite.config.js` | `server.proxy` | 开发环境 `/api` 代理和重写规则 |

## 常见问题

**1. 启动后端时报 `Communications link failure` 或数据库连接错误**

检查 MySQL 是否运行、数据库名是否为 `image_share_annotate`，以及 `application.yml` 中的用户名和密码是否正确。第一次运行前需要执行文末的初始化脚本。

**2. 端口 8080 或 5173 已被占用**

修改 `ImageShareBackend/ImageShare/src/main/resources/application.properties` 中的 `server.port`（并同步调整前端 Vite 代理）或关闭占用端口的进程。前端端口可在 `vite.config.js` 中修改。

**3. 前端请求失败、出现 404 或跨域预检 403**

- 确认后端已经运行在 `http://localhost:8080`。
- 开发环境应保持 `.env` 中 `VITE_API_BASE_URL=/api`，走 Vite 代理；不要改成 `http://localhost:8080/api` 绝对地址，否则会绕过代理并产生跨域。
- 如果后端端口改变，需同步修改 `vite.config.js` 中的代理目标。
- 后端的 `CorsConfig` 已允许 `localhost` 和 `127.0.0.1` 来源，可用浏览器开发者工具确认 OPTIONS 预检是否返回 200。

**4. 标注者登录失败或提示“账号未授权”**

确认标注者账户存在且 `authorized` 状态为 1。管理员可以在管理后台对它执行“授权”操作。注意登录时必须选择“标注者”角色，且角色必须与账户实际角色一致。

**5. 标注者看不到任务**

- 账户必须已授权；
- 免费任务只有在状态为 `pending` 时才会出现在待标注池中，被其他标注者领取后可能不再可见；
- 付费任务只对指定的标注者可见；
- 已过期的付费任务不会出现在待标注列表中。

**6. 上传失败**

检查是否超过 10 张、单张是否超过 10MB、文件类型是否为支持的图像格式、描述是否为空；付费模式还需要填写已授权标注者的 ID 和晚于当前时间的截止时间。

**7. 图片能上传但页面显示不出来**

- 如果使用本地存储，确认图片保存在 `ImageShareBackend/ImageShare/uploads/` 下，并可通过 `http://localhost:8080/files/...` 访问；
- 如果使用 OSS，确认 Bucket 允许公共读、`url-prefix` 正确，并且 AccessKey 有上传权限；
- 检查浏览器开发者工具中图片 URL 是否可访问。

**8. 项目需要 Redis 吗？**

当前版本不依赖 Redis，使用内存中的 Token 黑名单。后续如果要部署多个后端实例，建议改用 Redis 等共享存储保存黑名单。

## 已知限制与注意事项

- 本项目为课程综合实验项目，当前账号密码、演示账户和数据库配置仅用于本地开发和课程演示。部署到公网前请修改默认密码、启用 HTTPS，并将密码改为加盐哈希存储。
- “付费标注”不包含真实的支付、退款和发票功能；如需接入支付，需要在现有任务模型上扩展支付状态和第三方支付接口。
- 管理员备份目前会打包数据库 JSON 数据和**本地** `uploads/` 图像文件。如果使用 OSS，OSS 中的图像文件不会自动进入备份 zip，需要另外使用 OSS 自身的版本控制/跨区域复制/下载机制或扩展 `BackupService`。
- 当前前端 `/query` 图像查询页面需要登录后访问；后端公共查询接口 `/api/public/images` 支持匿名调用。如果希望界面本身也对未登录游客开放，需要调整前端路由与布局。
- 当前前端上传界面中，同一批图像共用一份基本情况描述；后端接口的 `metadata` 数组支持为每张图像分别传入描述。
- Token 黑名单保存在单机内存中，重启后清空；多实例部署时应改为 Redis 等共享存储，并增加登录限流、密钥配置化管理等安全措施。
- 如果 Bucket 为公共读，任何获得图片 URL 的人都能访问该图片；请勿在图像对象路径或元数据中存放个人信息。

## 数据库初始化脚本

脚本用于创建数据库 `image_share_annotate`、四张业务表以及三个演示账户。表结构与当前后端代码一致，适用于 MySQL 8.0+。

<details>
<summary>点击展开完整 SQL 脚本</summary>

```sql
CREATE DATABASE IF NOT EXISTS image_share_annotate
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE image_share_annotate;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(50) NOT NULL COMMENT '登录用户名，唯一',
  password VARCHAR(255) NOT NULL COMMENT '密码字段',
  display_name VARCHAR(100) NOT NULL COMMENT '显示名称',
  email VARCHAR(100) DEFAULT NULL COMMENT '邮箱，可为空',
  role ENUM('sharer','annotator','admin') NOT NULL DEFAULT 'sharer' COMMENT '用户角色',
  authorized TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否授权/激活；标注者需管理员授权',
  bio VARCHAR(500) DEFAULT NULL COMMENT '个人简介',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role_authorized (role, authorized)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS images (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图像ID',
  sharer_id BIGINT UNSIGNED NOT NULL COMMENT '分享者用户ID',
  file_path VARCHAR(500) NOT NULL COMMENT '图像存储路径',
  original_name VARCHAR(255) DEFAULT NULL COMMENT '原始文件名',
  mime_type VARCHAR(100) DEFAULT NULL COMMENT '文件MIME类型',
  file_size BIGINT UNSIGNED DEFAULT NULL COMMENT '文件大小，字节',
  description TEXT NOT NULL COMMENT '图像基本情况文字信息',
  annotation_mode ENUM('free','paid') NOT NULL DEFAULT 'free' COMMENT '标注模式：免费随机/付费指定',
  paid_annotator_id BIGINT UNSIGNED DEFAULT NULL COMMENT '付费指定的标注者用户ID',
  deadline DATETIME DEFAULT NULL COMMENT '付费标注截止时间',
  status ENUM('pending','assigned','annotated','expired') NOT NULL DEFAULT 'pending' COMMENT '图像标注状态',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_images_sharer (sharer_id),
  KEY idx_images_status_mode (status, annotation_mode),
  KEY idx_images_paid_annotator (paid_annotator_id),
  KEY idx_images_created_at (created_at),
  CONSTRAINT fk_images_sharer FOREIGN KEY (sharer_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_images_paid_annotator FOREIGN KEY (paid_annotator_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT chk_images_paid_fields CHECK (
    (annotation_mode = 'free' AND paid_annotator_id IS NULL AND deadline IS NULL)
    OR (annotation_mode = 'paid' AND paid_annotator_id IS NOT NULL AND deadline IS NOT NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图像表';

CREATE TABLE IF NOT EXISTS annotations (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '标注ID',
  image_id BIGINT UNSIGNED NOT NULL COMMENT '图像ID',
  annotator_id BIGINT UNSIGNED NOT NULL COMMENT '标注者用户ID',
  content TEXT NOT NULL COMMENT '解释性标注文字信息',
  angle VARCHAR(50) DEFAULT NULL COMMENT '标注角度，如构图/色彩/情感/主题等',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '标注时间',
  PRIMARY KEY (id),
  KEY idx_annotations_image (image_id, created_at),
  KEY idx_annotations_annotator (annotator_id),
  CONSTRAINT fk_annotations_annotator FOREIGN KEY (annotator_id) REFERENCES users (id)
    ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_annotations_image FOREIGN KEY (image_id) REFERENCES images (id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图像解释性标注表';

CREATE TABLE IF NOT EXISTS backup_records (
  id VARCHAR(64) NOT NULL COMMENT '备份ID，如 bk_20250316020000',
  status VARCHAR(20) NOT NULL COMMENT '备份状态：success/failed/running',
  size VARCHAR(30) DEFAULT NULL COMMENT '备份大小，如 1.2GB',
  file_path VARCHAR(500) DEFAULT NULL COMMENT '备份文件存储路径',
  remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '备份时间',
  PRIMARY KEY (id),
  KEY idx_backup_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统数据备份记录表';

-- 演示账户：密码为课程演示用明文口令，生产环境请改为加盐哈希存储
INSERT IGNORE INTO users (username, password, display_name, email, role, authorized, bio) VALUES
('admin', '123456', '系统管理员', 'admin@example.com', 'admin', 1, NULL),
('sharer', '123456', '分享者', 'sharer@example.com', 'sharer', 1, NULL),
('annotator', '123456', '标注者', 'annotator@example.com', 'annotator', 1, NULL);
```

</details>

---

如果这份 README 对你有帮助，欢迎在 GitHub 仓库点一个 Star。
