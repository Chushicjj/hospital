# 仁和医院信息管理系统（JSP + Servlet + MySQL）

面向课程设计／综合实训的医院信息管理系统，覆盖**患者建档 → 挂号 → 接诊写病历 → 开处方扣库存 → 住院登记／出院 → 收费结算**的完整业务闭环，包含登录注册、多条件检索、分页、文件上传、权限与数据归属控制。

技术栈严格对齐评分标准：**JSP + Servlet 4.0 + JDBC（MySQL 8）+ JSTL/EL**，JDK 8 + Tomcat 9 + Maven 构建为 war 包。登录／账号模块按《课程设计实例》PPT（基于 MVC 的网站用户登录模块设计）实现：**HttpFilter 编码与登录双过滤器 + Cookie 记住用户名 + 三次错误当日锁定 + 单会话占用阻止重复登录 + 邮箱／密保问题找回密码**。

---

## 一、环境要求

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 1.8 | 编译与运行 |
| Apache Tomcat | 9.0.x | 必须是 9.x（`javax.servlet` 命名空间；Tomcat 10 为 `jakarta.*`，需改造） |
| MySQL | 8.0.x | 字符集 utf8mb4 |
| Maven | 3.6+ | 仅构建时需要，运行 war 不需要 |

本机已验证环境：`corretto-1.8.0_504` + `apache-tomcat-9.0.89` + `MySQL 8.0.28`。

---

## 二、快速启动（三步）

### 1. 初始化数据库

```bat
scripts\init-db.bat
```

或手工执行：

```bash
mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/hospital_db.sql
```

脚本会**删除并重建** `hospital_db`，建 12 张表并写入演示数据，可反复执行。

### 2. 打包

```bash
mvn clean package -DskipTests
```

产物：`target/hospital.war`（约 4.6 MB）。

### 3. 部署并启动

```bat
scripts\start.bat
```

或手工把 `target/hospital.war` 复制到 `%CATALINA_HOME%\webapps\`，执行 `bin\startup.bat`。

访问：**http://localhost:8080/hospital/login**

停止：`scripts\stop.bat`，或直接关闭 `start.bat` 窗口。

### 数据库连接配置

仓库中的 `src/main/resources/db.properties` 只保留非敏感默认值（`jdbc.password` 为空）。本机首次运行请复制示例文件并填写密码：

```bash
cp src/main/resources/db.local.properties.example src/main/resources/db.local.properties
# 编辑 db.local.properties 写入本机 MySQL 密码（该文件已被 .gitignore 忽略，不会提交）
```

配置优先级从低到高：`db.properties` → `db.local.properties` → 环境变量 → JVM 参数：

```bash
# 环境变量（CI / 容器部署推荐）
HOSPITAL_DB_URL=... HOSPITAL_DB_USERNAME=root HOSPITAL_DB_PASSWORD=123456
# 或 JVM 参数
-Djdbc.url=... -Djdbc.username=root -Djdbc.password=123456
```

改完配置需重新 `mvn package` 并替换 war（JVM 参数无需重新打包）。

---

## 三、演示账号

| 账号 | 密码 | 角色 | 可用功能 |
|---|---|---|---|
| `admin` | 123456 | 系统管理员 | 全部功能，含员工账号、科室、医生、药品维护 |
| `zhangwei` | 123456 | 医生（内科） | 接诊、写病历、开处方、查看本人挂号 |
| `lina` | 123456 | 医生（外科） | 同上 |
| `wangfang` | 123456 | 护士 | 挂号、入院登记、出院、收费、发药 |
| `patient01` | 123456 | 患者（陈晨） | 自助挂号、查看本人病历／处方／费用 |
| `patient02` | 123456 | 患者（刘洋） | 同上 |

> 密码在库中以 **PBKDF2-HMAC-SHA256 + 16 字节随机盐** 存储，可用
> `SELECT username, password_hash, salt FROM sys_user;` 验证不是明文。
>
> 演示账号密保问题均为「您的出生地是？」，答案 **南京**；邮箱为 `admin@renhe.com`、`zhangwei@renhe.com`、`lina@renhe.com`、`wangfang@renhe.com`、`patient01@renhe.com`、`patient02@renhe.com`。登录页勾选「记住用户名」可演示 Cookie 回填；同一账号重复登录会被拒绝（会话已占用）；连续输错 3 次密码当日锁定，可用「忘记密码」重置后解锁。

---

## 四、功能清单

### 公共
- 图形验证码登录、登录失败计数提示（**当日连续输错 3 次锁定，次日自动恢复**）
- **Cookie 记住用户名**：勾选后写入 `remember_username`（HttpOnly，7 天），下次打开登录页自动回填；不勾选则清除
- **单账号单会话**：同一账号已在其他终端登录时提示「会话已占用」，退出或会话超时后自动释放
- 会话固定防护（登录后销毁旧 session 并重建）；登录成功后失败计数清零
- 患者自助注册（账号 + 患者档案同一事务写入，用户名／身份证唯一，可选填邮箱）
- 找回密码：**邮箱验证 / 密保问题 / 预留手机号** 三种方式，每次找回均需图形验证码，同一会话 15 分钟内连续失败 5 次锁定；校验通过后重置为随机密码、解除当日登录锁定并使原在线会话失效
- 账号安全联动：禁用/删除账号、管理员重置密码、变更角色后原在线会话立即失效；每次受保护请求都会核对账号最新状态与角色
- 个人中心：修改资料、设置／修改密保问题与答案（独立盐哈希存储）、修改密码（校验原密码）
- 全局异常处理：业务异常 → 提示页，越权 → 403，未知异常 → 500 + 异常编号
- 访问日志、业务审计日志、在线人数统计
- 过滤器链：`EncodingFilter`（UTF-8）→ `CsrfFilter` → `AuthFilter`（登录白名单）→ `AccessLogFilter`，编码与登录过滤器均继承 `HttpFilter`

### 门诊业务
- **挂号**：按医生／日期／时段挂号，自动生成挂号费收费单；同日同医生同时段禁止重复挂号
- **取消挂号**：仅「待就诊」可取消
- **接诊**：医生从挂号单进入写病历，挂号状态自动置为「已就诊」
- **处方**：一次开多种药，金额按库内单价计算 → 扣库存 → 生成药费单（事务）
- **发药**：待发药 → 已发药，重复发药被拦截
- **收费**：待缴费 → 已缴费（现金／微信／支付宝／银行卡），管理员可退费

### 住院业务
- 入院登记：校验患者未在院、床位未被占用、主管医生属于本科室；押金 > 0 自动生成收费单
- 出院办理：记录出院时间，计算住院天数

### 基础档案
- 患者档案：多条件检索（姓名／手机／身份证、性别、是否注册）、分页、头像上传
- 医生档案：新增医生同时创建登录账号（事务）；停诊后不出现在挂号下拉框
- 科室管理：编码／名称唯一校验；有医生或在院患者时禁止删除
- 药品与库存：库存预警、原子扣减、入库调整、编码唯一

### 技术亮点
- **门诊工作台**：核心指标、今日待办、快捷操作、近 7 天趋势、科室分布均按角色呈现真实链接；指标进入精确筛选列表，日期/科室图表下钻挂号明细，最近挂号进入独立详情页；支持 60 秒自动刷新与首屏服务端渲染
- **挂号详情**：展示患者、医生、科室、就诊时段、挂号费、主诉和关联病历；权限沿用 `getScoped`，患者仅看本人、医生仅看本人接诊
- **Ajax 接口**：`/api/patients` 患者联想、`/api/username` 用户名实时校验、`/api/charts` 图表数据、`/api/security-question` 密保问题查询，返回 JSON
- **对照 PPT 的登录模块**：MVC 分层（`User`/`UserDao`/`AuthServlet`/JSP）＋ `EncodingFilter`、`AuthFilter` 双过滤器（继承 `HttpFilter`）＋ 验证码 ＋ 会话重建 ＋ 退出改密；并完整实现 PPT 四项拓展：邮箱／密保找回、修改密码、Cookie 记住用户名、三次错误锁定，以及运行结果中的「会话已占用阻止重复登录」
- **分页**：`PageResult` + `pagination.tag`，翻页保留全部筛选条件，总条数准确
- **文件上传**：白名单后缀 + 大小限制 + UUID 重命名 + 存于 webapp 之外 + 鉴权下载

---

## 五、目录结构

```
hospital/
├── pom.xml                          Maven 配置（war 打包）
├── .gitignore                       忽略 target、日志与上传目录
├── sql/hospital_db.sql              一键初始化脚本（建库建表 + 演示数据）
├── scripts/
│   ├── init-db.bat                  导入数据库
│   ├── start.bat                    部署 war + 启动 Tomcat
│   └── stop.bat                     停止 Tomcat
├── docs/设计文档.md                 需求、E-R、表结构、流程图、测试记录
├── docs/答辩要点.md                 常见质询与回答要点
└── src/
    ├── main/
    │   ├── java/com/hospital/
    │   │   ├── controller/          16 个 Servlet + BaseServlet：只做取参、调 Service、选视图
    │   │   ├── service/             13 个 Service：业务规则、事务、越权校验
    │   │   ├── dao/                 BaseDao + RowMapper + 12 个业务 DAO：全参数化 SQL
    │   │   ├── entity/              12 个实体
    │   │   ├── dto/                 表单与统计对象
    │   │   ├── filter/              编码、CSRF、登录、访问日志四个过滤器
    │   │   ├── listener/            连接池生命周期 + 在线人数 + 会话登记释放
    │   │   ├── util/                DBUtil、密码、日期、校验、JSON、上传等
    │   │   └── exception/           业务／越权／数据访问异常
    │   ├── resources/db.properties  数据库与上传配置
    │   └── webapp/
    │       ├── WEB-INF/web.xml      过滤器顺序、错误页、会话配置
    │       ├── WEB-INF/views/       34 个 JSP（EL + JSTL，无 scriptlet）
    │       ├── WEB-INF/tags/        pagination.tag 分页组件
    │       └── static/              app.css、app.js
    └── test/java/com/hospital/      10 个 JUnit 测试类（44 个用例：工具类单测 + Service 集成测试）
```

---

## 六、与评分标准的对应关系

| 评分维度 | 本项目实现 |
|---|---|
| **一、功能实现与需求覆盖（30）** | 注册／登录／检索／详情／新增／修改／删除／退出全流程贯通；挂号、病历、处方、住院、收费五个业务模块联动；必填／长度／格式／唯一性四类校验；空结果、重复用户名、越权访问均有明确提示 |
| **二、数据库设计与数据访问（20）** | 12 张表、20 个外键、唯一约束与非空约束齐备；金额 `decimal(10,2)`、时间 `datetime`；统一 utf8mb4；高频字段建索引；`sql/hospital_db.sql` 一键导入；DAO 层独立、HikariCP 复用连接、全部 PreparedStatement 参数化；开处方／建号／住院等多表写入使用事务；try-with-resources 无资源泄漏 |
| **三、Servlet 与 JSP 技术运用（15）** | Controller 只做调度，业务在 Service，SQL 在 DAO；写操作成功后一律 `sendRedirect` 防重复提交；JSP 全部 EL + JSTL，**零 scriptlet**；登录态存 session；编码过滤器 + 登录过滤器统一处理；request/session/application 分工清晰 |
| **四、代码结构与工程规范（10）** | `controller/service/dao/entity/dto/util/filter/listener/exception` 分层；`BaseDao`、`BaseServlet`、`PageResult`、分页 tag 消除重复代码；类与方法均有说明性注释；配置集中在 `db.properties`；提交 war + 部署脚本 + 本文档，换机器可重现 |
| **五、安全性与健壮性（10）** | 全参数化（`BaseDao.bind` 无字符串拼接入口）；JSP 输出用 `c:out`/`fn:escapeXml` 防 XSS；PBKDF2 加盐哈希；当日失败 3 次锁定、单会话占用拦截、Cookie 仅存用户名（HttpOnly）、密保答案哈希存储；患者／医生数据归属校验拦截越权；上传白名单 + 大小限制 + 重命名 + 非 web 目录；异常统一捕获跳转友好页；关键操作审计日志 |
| **六、界面与交互（5）** | 统一侧边栏 + 卡片式布局，全站一套 CSS；检索栏、分页控件、空数据占位、状态徽标；表单即时校验与行内错误提示；响应式布局适配窄屏；打印样式隐藏侧栏 |
| **七、文档、演示与答辩（10）** | 本 README（部署说明 + 功能清单 + 对应关系）+ `docs/设计文档.md`（需求、E-R、表结构、流程、测试记录与结果） |

### 附加分项

| 加分项 | 实现情况 | 验证方式 |
|---|---|---|
| 连接池 | HikariCP 4.0.3，启动日志打印连接池信息 | 控制台／`logs/app.log` |
| Service 统一事务 + 全局异常 | `DBUtil.inTransaction` + `BaseServlet` 统一异常处理 | 库存不足时开方回滚演示 |
| Filter/Listener 横切功能 | 访问日志过滤器 + 在线人数监听器 | 页面顶部「在线 N 人」 |
| 验证码、找回密码 | 图形验证码（5 分钟有效）；邮箱／密保问题／手机号找回；密保答案 PBKDF2 加盐哈希 | 登录页、找回页、个人中心 |
| Cookie 记住用户名 + 三次错误锁定 + 单会话占用 | `remember_username` Cookie、`failed_count/failed_date` 当日计数、`LoginSessionRegistry` 会话登记 | 登录页、`sys_user` 表、双浏览器登录 |
| Ajax 无刷新 + JSON | 患者联想、用户名校验、图表接口 | 挂号／住院表单输入即搜 |
| JUnit 测试 | 4 个工具类单测 + 6 个 Service 集成测试类，共 44 个用例（测试库 `hospital_db_test` 自动重建） | `mvn test` |
| 提交记录 | 建议按功能分次提交 | `git log` |

### 扣分项自查
- ✅ 可在指定环境一次部署启动（见第二节）
- ✅ SQL 脚本可一键导入
- ✅ JSP 中无 JDBC、无 SQL
- ✅ 无字符串拼接 SQL
- ✅ 密码非明文存储

---

## 七、测试与验收

```bash
mvn test          # 运行 44 个用例：20 个工具类单测 + 24 个 Service/DAO 集成测试
mvn package       # 运行测试并生成 target/hospital.war
```

> 集成测试使用独立测试库 `hospital_db_test`（每个用例前自动按 `sql/hospital_db.sql` 重建，不会影响开发库 `hospital_db`）；要求本机 MySQL 可用，可用 `HOSPITAL_TEST_DB_HOST/PORT/USERNAME/PASSWORD/NAME` 环境变量覆盖连接参数。本机没有 MySQL 时会自动跳过集成测试，CI 环境则会直接失败。

验收建议按此顺序演示（约 5 分钟）：

1. 未登录直接访问 `/patients` → 跳转登录页（登录过滤器生效）
2. `admin` 登录 → 首页统计、患者档案检索与分页
3. 新建挂号（患者 王小明 + 医生 张伟）→ 收费页出现 30 元待缴费单
4. 退出，用 `zhangwei` 登录 → 待就诊列表「接诊」→ 写病历 → 开处方（选 3 种药）→ 库存减少、生成药费单
5. 用 `wangfang` 登录 → 收费页完成缴费 → 状态变「已缴费」
6. 用 `patient01` 登录 → 只能看到自己的数据；手工访问 `/patients/view?id=2` → 403
7. 药品库存改为 0 后再开方 → 提示库存不足且**数据已回滚**（无半条处方）；管理员对未发药处方费用退费 → 处方标记「已退费」、库存回退；对已发药处方退费被拒绝
8. 登录安全演示：勾选「记住用户名」登录 → 关闭浏览器再开登录页自动回填；同一账号在另一浏览器登录 → 提示「会话已占用」；用 `patient02` 连续输错 3 次密码 → 提示今日已锁定，第 4 次输对也被拒绝；打开「忘记密码」（需输入图形验证码）用邮箱 `patient02@renhe.com` 或密保问题（答案 `南京`）重置 → 得到随机新密码并可正常登录
9. 账号联动演示：`admin` 在账号管理中禁用/重置某个已登录账号 → 原会话再访问任意页面立即被踢回登录页并提示登录失效

---

## 八、常见问题

| 现象 | 处理 |
|---|---|
| 启动报 `Communications link failure`，或提示用户名/密码为空 | MySQL 未启动，或未创建 `src/main/resources/db.local.properties`（复制 `.example` 填写口令），或环境变量未配置 |
| 页面中文乱码 | 确认数据库 `utf8mb4`、连接串含 `characterEncoding=utf8`，且 `web.xml` 的 `request-character-encoding` 未被改动 |
| 访问 404 | 应用上下文是 `/hospital`，地址应为 `http://localhost:8080/hospital/login` |
| 端口 8080 被占用 | 改 `conf/server.xml` 中 Connector 的 port |
| 上传失败 | 检查 `upload.dir` 目录写权限（默认 `${user.home}/hospital-uploads`），大小上限 5MB |
| 登录提示“今日已锁定” | 当日连续输错密码 3 次触发，次日 0 点自动恢复；急用可通过「忘记密码」重置或用管理员在账号管理里重置密码解锁 |
| 登录提示“会话已占用” | 同一账号已在其他浏览器／终端登录，先在原会话点击退出，或等待 30 分钟会话超时 |
| 找回密码提示未绑定邮箱／未设密保 | 登录后到「个人中心」补充邮箱并设置密保问题与答案 |
| 日志位置 | `${user.home}/hospital-logs/app.log`，按 5MB 滚动保留 5 份 |

---

## 九、版本管理与 GitHub 协作

项目使用 Git 管理，默认分支 `main`，提交信息建议遵循 Conventional Commits：

```text
feat: 新增功能
fix: 修复问题
docs: 文档更新
refactor: 重构
chore: 构建/依赖/配置调整
```

### 日常同步流程

```bash
# 开始开发前，先同步远端最新代码
git pull --rebase origin main

# 修改后提交
git add .
git commit -m "feat: 描述本次改动"
git push origin main
```

### 发布新版本

1. 更新 `pom.xml` 的 `<version>` 与 `CHANGELOG.md`
2. 提交并打标签（版本号与 `pom.xml` 保持一致）：

```bash
git tag -a v1.0.1 -m "v1.0.1"
git push origin main --tags
```

推送 `v*` 标签后，GitHub Actions 会自动运行测试、打包 `hospital.war` 并创建 GitHub Release 并上传 war 附件。

### 持续集成（GitHub Actions）

| 工作流 | 触发条件 | 作用 |
|---|---|---|
| `.github/workflows/ci.yml` | 推送 `main`、PR、手动触发 | 启动 MySQL 8 服务容器，JDK 8 下运行 `mvn clean package`（含 44 个单测/集成测试）；再下载 Tomcat 9 部署 war 执行 `scripts/ci-smoke.sh` 验证登录页 200 与未登录 302 拦截；上传 war 构建产物 |
| `.github/workflows/release.yml` | 推送 `v*` 标签 | 启动 MySQL 8 服务容器运行全部测试并打包，创建 GitHub Release，附带 `hospital.war` 与自动生成的发布说明 |

> 数据库真实口令通过 `db.local.properties` 或 `HOSPITAL_DB_*` 环境变量注入，仓库只提交 `db.local.properties.example`；`.workbuddy/`、`target/`、IDE 配置、日志与上传文件已加入 `.gitignore`，不会提交到仓库。

