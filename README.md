# EzShop 简易商店

[![Java CI](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml/badge.svg)](https://github.com/Hoshiikunn/EzShop/actions/workflows/maven.yml)

### 介绍

由 Hoshiikunn (星井ほしいくん) 开发的 “简易商店” **个人练手**项目。
项目由 **后台管理系统** 和 **前台系统** 组成。

> **当前状态**：v0.3.2-dev 已发布（安全与缓存加固批）。
>
> **新功能开发中...**

### 仓库

- 后端仓库：[Hoshiikunn/EzShop](https://github.com/Hoshiikunn/EzShop)
- 前端仓库：[Hoshiikunn/EzShop-web](https://github.com/Hoshiikunn/EzShop-web)

### 模块结构

| 模块           | 说明                             |
|----------------|----------------------------------|
| EzShop-admin   | 后台管理系统服务                 |
| EzShop-app     | 前台会员端服务                   |
| EzShop-oss     | 共享对象存储与文件记录模块       |
| EzShop-common  | 通用基础组件与响应/异常封装       |

### 主要能力

- **后台管理**：用户、角色、菜单、操作/登录日志、在线会话、仪表盘。
- **OSS 治理**：配置管理、私有桶签名、上传文件登记、清理与预览。
- **会员端**：微信登录、个人资料、昵称与头像维护。
- **安全能力**：JWT 鉴权、RBAC 权限、登录 IP 防刷、拼图滑块验证码、授权快照缓存。
- **基础支撑**：Redis 缓存、RocketMQ 基座、xxl-job 调度、操作日志。

### 技术栈

基础环境：JDK 8 · Maven 3.6+ · Spring Boot **2.7.18** (JDK 8 的最终稳定版)

| 领域       | 选型                                                                     | 版本      |
|------------|--------------------------------------------------------------------------|-----------|
| Web 框架   | spring-boot-starter-web                                                  | 2.7.18    |
| 单元测试   | spring-boot-starter-test                                                 | 2.7.18    |
| 编程增强   | lombok                                                                   | 随 parent |
| 参数校验   | spring-boot-starter-validation                                           | 随 parent |
| ORM        | mybatis-plus-boot-starter + mybatis-plus-jsqlparser-4.9 (JDK 8 兼容变体) | 3.5.19    |
| 数据库驱动 | mysql-connector-j                                                        | 随 parent |
| 连接池     | druid-spring-boot-starter                                                | 1.2.28    |
| 缓存       | spring-boot-starter-data-redis                                           | 随 parent |
| 接口文档   | knife4j-openapi3-spring-boot-starter                                 | 4.5.0     |
| 配置提示   | spring-boot-configuration-processor                                      | 随 parent |
| 文件存储   | 云对象存储 OSS                                                           | aliyun-sdk-oss 3.18.5 |
| 配置加密   | jasypt-spring-boot-starter                                               | 3.0.5     |
| 日志切面   | spring-boot-starter-aop                                                  | 随 parent |
| IP 归属地  | ip2region                                                                | 3.3.7     |
| 工具库     | hutool-all                                                               | 5.8.48    |
| 认证授权   | Apache Shiro (JWT 无状态 + Redis 白名单方案)                             | 1.13.0    |
| 消息队列   | rocketmq-spring-boot-starter                                             | 2.3.6     |
| 定时任务   | xxl-job-core                                                             | 2.5.0     |
| 验证码     | tianai-captcha-springboot-starter                                        | 1.5.6     |

### 贡献者

| 成员                            | 角色                  | 主页                                                |
|---------------------------------|-----------------------|-----------------------------------------------------|
| **Hoshiikunn** (星井ほしいくん) | 项目发起人 / 主要开发 | [GitHub @Hoshiikunn](https://github.com/Hoshiikunn) |
