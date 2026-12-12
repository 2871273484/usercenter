# Positive

用户中心。后端提供注册、登录和用户管理接口，前端只做这些能力：首页、登录注册、个人中心，以及管理员才能进入的用户管理。

帖子接口仍留在后端，页面上不展示。

## 环境

- JDK 17 或更高版本
- Maven 3.8+
- Node.js 20+（当前前端使用 Vite 8）
- MySQL 8，库名 `xr`
- Redis，本机 `6379`，使用 0 号库

登录态存在 Redis Session 里。Redis 没启动时，后端起不来，登录也不会保持。

## 启动

先改 `backend/src/main/resources/application.yml` 里的 MySQL 账号和密码，再开两个终端。

后端，端口 `8080`，上下文路径 `/api`：

```bash
cd backend
mvn -DskipTests spring-boot:run
```

前端，开发地址 `http://localhost:5173`：

```bash
cd frontend
npm install
npm run dev
```

前端把 `/api` 代理到 `http://localhost:8080`，请求会带上 Cookie。打包用 `npm run build`，预览用 `npm run preview`。

## 页面

| 路径 | 谁能看 | 做什么 |
| --- | --- | --- |
| `/login`、`/register` | 未登录 | 同一张卡片，可切换登录和注册 |
| `/` | 已登录 | 首页插画 |
| `/profile` | 已登录 | 改自己的账号、昵称、头像、性别 |
| `/user` | 管理员 | 按账号、用户名搜索，编辑，删除 |
| `/user/add` | 管理员 | 新建用户，初始密码 `12345678` |

未登录访问内部页面会去登录页，并带上原来的地址。已登录再打开登录页会回首页。普通用户打开 `/user` 或 `/user/add` 会回到首页。`/post` 和 `/admin/user` 会转到 `/user`，仍然要管理员权限。

管理员判断认两种值：`admin` 和 `1`。当前库里的角色是整数，`0` 是普通用户，`1` 是管理员。把某个账号提成管理员：

```sql
UPDATE xr.user SET userRole = 1 WHERE userAccount = '你的账号';
```

改完后重新登录。

## 密码

注册和登录提交明文。后端用 `MD5("xr" + 原始密码)` 比对和保存。

管理员新增、修改用户时，后端不再加密。前端会先做同样的 MD5，再调用 `/user/add` 和 `/user/update`。

账号至少 4 位，密码至少 8 位。注册时两次密码要一致，账号不能重复。

## 接口

统一返回：

```json
{ "code": 0, "data": null, "message": "ok" }
```

`code` 为 `0` 表示成功，前端只把 `data` 交给页面。

| code | 含义 |
| --- | --- |
| 0 | 成功 |
| 40000 | 参数错误 |
| 40100 | 未登录 |
| 40101 | 无权限 |
| 40400 | 数据不存在 |
| 40300 | 禁止访问 |
| 50000 | 系统异常 |
| 50001 | 操作失败 |

用户接口前缀是 `/api/user`。

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/register` | 公开 | 明文密码，返回新用户 id |
| POST | `/login` | 公开 | 明文密码，写入 Session |
| POST | `/logout` | 登录 | 清除 Session |
| GET | `/get/login` | 登录 | 当前用户 |
| POST | `/update` | 登录 | 普通人只能改自己，且不能改角色；管理员可改他人 |
| POST | `/add` | 管理员 | 密码需已加密，角色传 `0` 或 `1` |
| POST | `/delete` | 管理员 | 请求体 `{ "id": 1 }`，逻辑删除 |
| GET | `/get?id=` | 管理员 | 按 id 查询 |
| GET | `/list` | 管理员 | 条件精确匹配 |
| GET | `/list/page` | 管理员 | 分页，参数 `current`、`pageSize` |

分页数据在 `data.records`，总数在 `data.total`。查询参数为空时不要传空字符串，否则会按空值精确匹配。前端会去掉空参数。

页面上的角色选项是 `user` / `admin`，请求发出前会转成 `0` / `1`。性别：`0` 男，`1` 女。

`/api/post` 仍可调用，列表接口要求管理员。前端没有帖子页面。

接口文档类 `Knife4jConfig` 只在 `dev` profile 下加载。默认启动没有打开这个 profile。需要文档时加上：

```bash
mvn -DskipTests spring-boot:run -Dspring-boot.run.profiles=dev
```

然后打开 `http://localhost:8080/api/doc.html`。

## 数据库

程序连接的是 `xr`，不是 `backend/sql/ddl.sql` 里的 `my_db`。不要把这份脚本直接执行到 `xr` 上，两套表结构不一样。

`ddl.sql` 把 `userRole` 建成字符串，默认 `user` / `admin`。正在使用的 `xr.user.userRole` 是整数。

`xr.user` 当前字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | bigint | 主键 |
| username | varchar(256) | 昵称。Windows 上的 MySQL 不区分大小写，实体里的 `userName` 读写的就是这列 |
| userAccount | varchar(256) | 账号 |
| avatarUrl | varchar(1024) | 旧头像字段，实体不使用 |
| userAvatar | varchar(1024) | 当前头像字段 |
| gender | tinyint | 0 男，1 女 |
| userPassword | varchar(512) | MD5 后的密码 |
| phone | varchar(128) | 电话，当前接口不维护 |
| email | varchar(512) | 邮箱，当前接口不维护 |
| userStatus | int | 0 为正常，当前接口不维护 |
| userRole | int | 0 普通用户，1 管理员 |
| planetCode | varchar(512) | 星球编号，当前接口不维护 |
| createTime | datetime | 创建时间 |
| updateTime | datetime | 更新时间 |
| isDelete | tinyint | 0 未删除，1 已删除 |

`userAvatar` 是后来补上的。缺这列时，登录查询会报未知列。已有库可以这样补，并把旧头像拷过去：

```sql
ALTER TABLE xr.user ADD COLUMN userAvatar varchar(1024) NULL;
UPDATE xr.user SET userAvatar = avatarUrl WHERE userAvatar IS NULL;
```

## 目录

```text
backend/     Spring Boot：用户与帖子接口、Session、MyBatis-Plus
frontend/    Vue 3 + Vite + Ant Design Vue
sql/ddl.sql  另一套建表草稿，目标库是 my_db
```

前端主要文件：

```text
src/api/user.js            用户接口
src/utils/request.js       axios、Cookie、错误提示
src/utils/password.js      管理端密码加密
src/stores/user.js         当前登录用户
src/router/index.js        登录校验和管理员路由
src/layouts/BasicLayout.vue
src/views/HomeView.vue
src/views/user/            登录、个人中心、用户管理、添加用户
```

## 配置

`application.yml`：

- 服务端口 `8080`，上下文 `/api`
- 数据源 `jdbc:mysql://localhost:3306/xr`
- Redis `localhost:6379`，database `0`
- Session 有效期 `86400` 秒
- MyBatis-Plus 不把下划线转成驼峰，逻辑删除字段是 `isDelete`

生产数据源覆盖文件是 `application-prod.yml`。启用方式：

```bash
mvn -DskipTests spring-boot:run -Dspring-boot.run.profiles=prod
```

前端开发代理在 `frontend/vite.config.js`。上线时需要自行把 `/api` 指到后端，并允许携带 Cookie。
