# EzShop 简易商店

[![Java CI](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml/badge.svg)](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml)

### 介绍

由 Hoshiikunn (星井ほしいくん) 开发的 “简易商店” **个人练手**项目。
项目由 **后台管理系统** 和 **前台系统** 组成。

> **当前状态**：v0.0.7 已发布（审计日志闭环）。v0.0.8 进行中：云 OSS 配置管理已完成（多套配置后台维护、SK 落库加密、凭证掩码回显）。
>
> **新计划**：计划开发 云OSS 文件上传（阿里云），按场景路由配置并配套单元测试。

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
| 文件存储   | 云对象存储 OSS（阿里云）                                                 | SDK 接入中 (v0.0.8) |
| 配置加密   | jasypt-spring-boot-starter                                               | 3.0.5     |
| 日志切面   | spring-boot-starter-aop                                                  | 随 parent |
| IP 归属地  | ip2region                                                                | 3.3.7     |
| 工具库     | hutool-all                                                               | 5.8.48    |
| 认证授权   | Apache Shiro (JWT 无状态 + Redis 白名单方案)                             | 1.13.0    |

### 云 OSS 配置管理

- OSS 配置为前后台共用的系统级资源，由后台统一维护，支持多套配置（列表 / 详情 / 新增 / 修改 / 删除 / 更换凭证 / 启用禁用）；
- 配置键由代码场景定义，数据库人工添加对应配置，不做输入校验；上传服务的配置键清单将随文件上传 (#133) 一并交付；
- SecretKey 落库前经 jasypt 加密（dev 口令随仓库提交，prod 口令由服务器上的未跟踪 `application-prod.yml` 提供）；
- 接口凭证掩码回显：列表不携带 AK / SK，详情返回掩码值（保留前 6 后 4），更换凭证走独立接口。

### 贡献者

| 成员                            | 角色                  | 主页                                                |
|---------------------------------|-----------------------|-----------------------------------------------------|
| **Hoshiikunn** (星井ほしいくん) | 项目发起人 / 主要开发 | [GitHub @Hoshiikunn](https://github.com/Hoshiikunn) |
