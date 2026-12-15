# EzShop 简易商店

[![Java CI](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml/badge.svg)](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml)

### 介绍

由 Hoshiikunn (星井ほしいくん) 开发的 “简易商店” **个人练手**项目。
项目由 **后台管理系统** 和 **前台系统** 组成。

> **当前状态**：v0.0.7 已发布（审计日志闭环）。
>
> **开发中**：v0.0.8 云 OSS 模块（配置管理 / 文件上传 / 连通性测试 / 文件记录查询已落地，文件登记与清理待实现）

### 仓库

- 后端仓库：[Hoshiikunn/EzShop](https://github.com/Hoshiikunn/EzShop)
- 前端仓库：[Hoshiikunn/EzShop-web](https://github.com/Hoshiikunn/EzShop-web)

### 技术栈

基础环境：JDK 8 · Maven 3.6+ · Spring Boot **2.7.18** (JDK 8 的最终稳定版)

| 领域       | 选型                                                                     | 版本      |
|------------|--------------------------------------------------------------------------|-----------|
| Web 框架   | spring-boot-starter-web                                                  | 2.7.18    |
| 单元测试   | spring-boot-starter-test                                                 | 2.7.18    |
| 编程增强   | lombok                                                                   | 随 parent |
| 参数校验   | spring-boot-starter-validation                                           | 随 parent |
| ORM        | mybatis-plus-boot-starter + mybatis-plus-jsqlparser-4.9 (JDK 8 兼容变体) | 3.5.17    |
| 数据库驱动 | mysql-connector-j                                                        | 随 parent |
| 连接池     | druid-spring-boot-starter                                                | 1.2.28    |
| 缓存       | spring-boot-starter-data-redis                                           | 随 parent |
| 接口文档   | knife4j-openapi3-**spring**-boot-starter                                 | 4.5.0     |
| 配置提示   | spring-boot-configuration-processor                                      | 随 parent |
| 文件存储   | 云对象存储 OSS                                                           | aliyun-sdk-oss 3.17.4 |
| 配置加密   | jasypt-spring-boot-starter                                               | 3.0.5     |
| 日志切面   | spring-boot-starter-aop                                                  | 随 parent |
| IP 归属地  | ip2region                                                                | 3.3.7     |
| 工具库     | hutool-all                                                               | 5.8.48    |
| 认证授权   | Apache Shiro (JWT 无状态 + Redis 白名单方案)                             | 1.13.0    |

### 云 OSS 配置管理

- OSS 配置为前后台共用的系统级资源，由后台统一维护，支持多套配置（列表 / 详情 / 新增 / 修改 / 删除 / 更换凭证 / 启用禁用 / 连通性测试）；
- 配置键由代码场景定义，数据库人工添加对应配置，不做输入校验；当前场景清单：`internal`（内部资源桶，承载员工头像等内部资源）；
- 禁用配置只拦截上传路径，不影响已有对象的读取与签名；
- SecretKey 落库前经 jasypt 加密（dev 口令随仓库提交，prod 口令由服务器上的未跟踪 `application-prod.yml` 提供）；
- 接口凭证掩码回显：列表不携带 AK / SK，详情返回掩码值（保留前 6 后 4），更换凭证走独立接口。

### 云 OSS 文件上传

- 统一上传服务位于 `EzShop-common`，业务只需指定上传场景：场景定义配置键、桶内目录、扩展名白名单与大小上限，前端不传场景；
- 运营商策略注册表自动收集客户端实现，本期接入阿里云，其余运营商（腾讯云 / 华为云 / 七牛云 / MinIO）返回 501，按需接入；
- 桶保持私有：上传返回对象键与可即时预览的签名 URL，展示时按对象键现签短期访问链接，数据库仅存对象键（`avatar_key`）；
- 双层校验：场景精准校验（扩展名白名单 / 大小上限）+ 按介质的伞形校验（yml `oss.upload-constraint`）；
- 首个场景为员工头像（个人中心），更换头像时自动清理旧对象；
- 文件记录表 `sys_oss_file` 与后台分页条件查询已落地；上传即登记、状态流转与对账清理尚未实现。

### 贡献者

| 成员                            | 角色                  | 主页                                                |
|---------------------------------|-----------------------|-----------------------------------------------------|
| **Hoshiikunn** (星井ほしいくん) | 项目发起人 / 主要开发 | [GitHub @Hoshiikunn](https://github.com/Hoshiikunn) |
