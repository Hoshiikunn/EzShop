/*==============================================================*/
/* DBMS name:      MySQL 5.0                                    */
/* Created on:     2026/12/30 16:41:28                          */
/*==============================================================*/


drop index uk_openid on app_member;

drop table if exists app_member;

drop index idx_create_time on sys_login_log;

drop index idx_ip on sys_login_log;

drop index idx_username on sys_login_log;

drop table if exists sys_login_log;

drop index idx_pid on sys_menu;

drop table if exists sys_menu;

drop table if exists sys_oper_log;

drop index uk_config_key on sys_oss_config;

drop table if exists sys_oss_config;

drop index idx_uploader on sys_oss_file;

drop index idx_config_key on sys_oss_file;

drop index idx_status_create_time on sys_oss_file;

drop index uk_object_key on sys_oss_file;

drop table if exists sys_oss_file;

drop index uk_role_key on sys_role;

drop table if exists sys_role;

drop index uk_role_menu on sys_role_menu;

drop table if exists sys_role_menu;

drop index idx_status on sys_user;

drop index uk_email on sys_user;

drop index uk_mobile on sys_user;

drop index uk_username on sys_user;

drop table if exists sys_user;

drop index idx_role_id on sys_user_role;

drop index uk_user_role on sys_user_role;

drop table if exists sys_user_role;

/*==============================================================*/
/* Table: app_member                                            */
/*==============================================================*/
create table app_member
(
   id                   bigint not null comment '会员ID',
   openid               varchar(64) not null comment '微信openid',
   unionid              varchar(64) comment '微信unionid',
   nickname             varchar(16) comment '昵称',
   avatar_key           varchar(255) comment '头像对象键',
   status               tinyint not null default 1 comment '状态 0-禁用 1-启用',
   last_login_ip        varchar(45) comment '最后登录IP地址',
   last_login_time      datetime comment '最后登录时间',
   create_time          datetime comment '创建时间',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table app_member comment '前台会员表';

/*==============================================================*/
/* Index: uk_openid                                             */
/*==============================================================*/
create unique index uk_openid on app_member
(
   openid
);

/*==============================================================*/
/* Table: sys_login_log                                         */
/*==============================================================*/
create table sys_login_log
(
   id                   bigint not null comment '日志ID',
   username             varchar(64) comment '用户名',
   ip                   varchar(45) comment '登录IP',
   login_location       varchar(100) comment '登录地点',
   os                   varchar(50) comment '操作系统',
   browser              varchar(50) comment '浏览器',
   status               tinyint not null comment '状态 0-失败 1-成功',
   message              varchar(255) comment '结果描述',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_login_log comment '登录日志表';

/*==============================================================*/
/* Index: idx_username                                          */
/*==============================================================*/
create index idx_username on sys_login_log
(
   username
);

/*==============================================================*/
/* Index: idx_ip                                                */
/*==============================================================*/
create index idx_ip on sys_login_log
(
   ip
);

/*==============================================================*/
/* Index: idx_create_time                                       */
/*==============================================================*/
create index idx_create_time on sys_login_log
(
   create_time
);

/*==============================================================*/
/* Table: sys_menu                                              */
/*==============================================================*/
create table sys_menu
(
   id                   bigint not null comment '菜单ID',
   pid                  bigint not null default 0 comment '父菜单ID',
   menu_name            varchar(50) not null comment '菜单名称',
   menu_type            char(1) not null comment '菜单类型 M-目录 C-菜单 F-权限',
   path                 varchar(255) comment '路由地址',
   component            varchar(255) comment '组件路径',
   perms                varchar(255) comment '权限标识',
   icon                 varchar(50) comment '菜单图标',
   sort                 int not null default 0 comment '排序',
   visible              tinyint default 1 comment '可见性 0-隐藏 1-显示',
   open_style           tinyint default 0 comment '打开方式 0-内部打开 1-外部打开',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_menu comment '系统菜单表';

/*==============================================================*/
/* Index: idx_pid                                               */
/*==============================================================*/
create index idx_pid on sys_menu
(
   pid
);

/*==============================================================*/
/* Table: sys_oper_log                                          */
/*==============================================================*/
create table sys_oper_log
(
   id                   bigint not null comment '日志ID',
   module               varchar(50) comment '所属模块',
   operation            varchar(50) comment '操作内容',
   user_id              bigint comment '用户ID',
   username             varchar(64) comment '操作人员',
   request_method       varchar(10) comment '请求方式',
   request_uri          varchar(255) comment '请求地址',
   ip                   varchar(45) comment '操作IP',
   oper_location        varchar(100) comment '操作地点',
   request_params       varchar(2000) comment '请求参数',
   status               tinyint not null default 1 comment '状态 0-失败 1-成功',
   error_msg            varchar(500) comment '失败原因',
   root_cause           varchar(500) comment '根因',
   elapsed_ms           int comment '耗时 (毫秒)',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_oper_log comment '操作日志表';

/*==============================================================*/
/* Table: sys_oss_config                                        */
/*==============================================================*/
create table sys_oss_config
(
   id                   bigint not null comment '配置ID',
   config_name          varchar(50) not null comment '配置名称',
   config_key           varchar(64) not null comment '配置键',
   provider             varchar(32) not null comment '服务商',
   endpoint             varchar(255) not null comment '接入域名',
   region               varchar(64) comment '地域',
   bucket_name          varchar(64) not null comment '存储桶名称',
   prefix               varchar(255) comment '对象键前缀',
   domain               varchar(255) comment '访问域名',
   access_key           varchar(128) not null comment 'AccessKey ID',
   secret_key           varchar(512) not null comment 'AccessKey Secret',
   status               tinyint not null default 1 comment '状态 0-禁用 1-启用',
   remark               varchar(255) comment '备注',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_oss_config comment 'OSS 存储配置表';

/*==============================================================*/
/* Index: uk_config_key                                         */
/*==============================================================*/
create unique index uk_config_key on sys_oss_config
(
   config_key
);

/*==============================================================*/
/* Table: sys_oss_file                                          */
/*==============================================================*/
create table sys_oss_file
(
   id                   bigint not null comment '文件ID',
   config_key           varchar(64) not null comment '配置键',
   scene                varchar(32) not null comment '上传场景',
   object_key           varchar(255) not null comment '对象键',
   media_type           varchar(32) not null comment '介质类型',
   extension            varchar(32) comment '扩展名',
   size                 bigint not null comment '文件大小',
   status               tinyint not null default 1 comment '状态 1-已使用 2-待清理',
   uploader_type        tinyint default 1 comment '上传者类型 1-后台用户 2-前台会员',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_oss_file comment 'OSS 文件记录表';

/*==============================================================*/
/* Index: uk_object_key                                         */
/*==============================================================*/
create unique index uk_object_key on sys_oss_file
(
   object_key
);

/*==============================================================*/
/* Index: idx_status_create_time                                */
/*==============================================================*/
create index idx_status_create_time on sys_oss_file
(
   status,
   create_time
);

/*==============================================================*/
/* Index: idx_config_key                                        */
/*==============================================================*/
create index idx_config_key on sys_oss_file
(
   config_key
);

/*==============================================================*/
/* Index: idx_uploader                                          */
/*==============================================================*/
create index idx_uploader on sys_oss_file
(
   uploader_type,
   creator
);

/*==============================================================*/
/* Table: sys_role                                              */
/*==============================================================*/
create table sys_role
(
   id                   bigint not null comment '角色ID',
   role_name            varchar(30) not null comment '角色名称',
   role_key             varchar(100) not null comment '角色权限字符',
   sort                 int not null default 0 comment '排序',
   status               tinyint not null default 1 comment '状态 0-禁用 1-启用',
   remark               varchar(255) comment '备注',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_role comment '系统角色表';

/*==============================================================*/
/* Index: uk_role_key                                           */
/*==============================================================*/
create unique index uk_role_key on sys_role
(
   role_key
);

/*==============================================================*/
/* Table: sys_role_menu                                         */
/*==============================================================*/
create table sys_role_menu
(
   id                   bigint not null comment '主键ID',
   role_id              bigint not null comment '角色ID',
   menu_id              bigint not null comment '菜单ID',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   primary key (id)
);

alter table sys_role_menu comment '角色菜单关联表';

/*==============================================================*/
/* Index: uk_role_menu                                          */
/*==============================================================*/
create unique index uk_role_menu on sys_role_menu
(
   role_id,
   menu_id
);

/*==============================================================*/
/* Table: sys_user                                              */
/*==============================================================*/
create table sys_user
(
   id                   bigint not null comment '用户ID',
   username             varchar(64) not null comment '用户名',
   password             varchar(100) not null comment '密码',
   real_name            varchar(32) not null comment '真实姓名',
   avatar_key           varchar(255) comment '头像',
   gender               tinyint not null default 1 comment '性别 0-女 1-男',
   mobile               varchar(64) comment '手机号',
   email                varchar(128) comment '邮箱',
   status               tinyint not null default 1 comment '状态 0-禁用 1-启用',
   is_super_admin       tinyint not null default 0 comment '是否超级管理员 0-否 1-是',
   last_login_ip        varchar(45) comment '最后登录IP地址',
   last_login_time      datetime comment '最后登录时间',
   is_deleted           tinyint not null default 0 comment '删除标记 0-未删除 1-已删除',
   delete_time          datetime comment '删除时间',
   version              int not null default 1 comment '乐观锁版本号',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   updater              bigint comment '更新者',
   update_time          datetime comment '更新时间',
   primary key (id)
);

alter table sys_user comment '系统用户表';

/*==============================================================*/
/* Index: uk_username                                           */
/*==============================================================*/
create unique index uk_username on sys_user
(
   username
);

/*==============================================================*/
/* Index: uk_mobile                                             */
/*==============================================================*/
create unique index uk_mobile on sys_user
(
   mobile
);

/*==============================================================*/
/* Index: uk_email                                              */
/*==============================================================*/
create unique index uk_email on sys_user
(
   email
);

/*==============================================================*/
/* Index: idx_status                                            */
/*==============================================================*/
create index idx_status on sys_user
(
   status
);

/*==============================================================*/
/* Table: sys_user_role                                         */
/*==============================================================*/
create table sys_user_role
(
   id                   bigint not null comment '主键ID',
   user_id              bigint not null comment '用户ID',
   role_id              bigint not null comment '角色ID',
   creator              bigint comment '创建者',
   create_time          datetime comment '创建时间',
   primary key (id)
);

alter table sys_user_role comment '用户角色关联表';

/*==============================================================*/
/* Index: uk_user_role                                          */
/*==============================================================*/
create unique index uk_user_role on sys_user_role
(
   user_id,
   role_id
);

/*==============================================================*/
/* Index: idx_role_id                                           */
/*==============================================================*/
create index idx_role_id on sys_user_role
(
   role_id
);

