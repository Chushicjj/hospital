# 更新日志

本项目遵循 [语义化版本](https://semver.org/lang/zh-CN/)：`MAJOR.MINOR.PATCH`。

## [1.0.0] - 2026-12-22

### 新增
- 完成患者建档、挂号、接诊、病历、处方、住院、收费、发药全业务闭环
- 登录注册、验证码、找回密码、三次错误锁定、单会话占用拦截、Cookie 记住用户名
- 患者、医生、科室、药品、账号管理，多条件检索、分页、文件上传
- HikariCP 连接池、统一事务与全局异常处理、访问与审计日志
- 门诊工作台、Ajax 联想与图表接口、JUnit 单元测试
- 初始化数据库脚本、Windows 启动/停止脚本与部署文档

### 工程
- 建立 GitHub Actions CI：推送与 PR 自动运行测试并打包 `hospital.war`
- 建立 Release 流水线：推送 `v*` 标签自动创建 GitHub Release 并附带 war 包
