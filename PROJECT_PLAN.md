# 个人博客项目初始化方案

## 1. 项目目标
- 打造一个可持续迭代的个人博客系统，支持文章发布、分类标签、评论互动、后台管理与基础运营能力。
- 采用 Java 技术栈，优先保证可维护性、可扩展性与工程规范。

## 2. 技术栈
- JDK: `Java 21`
- 基础框架: `Spring Boot 3.2`
- 微服务生态: `Spring Cloud Alibaba`
- 构建工具: `Maven`
- 数据库: `MySQL`
- 缓存: `Redis`

## 3. 建议架构（第一版）
- `blog-gateway`: 网关层（统一入口、鉴权、限流、路由）
- `blog-auth`: 认证与用户权限服务（登录、Token、RBAC）
- `blog-content`: 内容服务（文章、分类、标签、草稿）
- `blog-comment`: 评论服务（评论、回复、敏感词过滤）
- `blog-admin`: 后台管理服务（内容审核、用户管理、配置管理）
- `blog-common`: 公共模块（工具类、异常、统一响应、基础配置）

> 初期如果你希望快速上线，也可以先做单体结构：`blog-app + blog-common`，后续再平滑拆分为微服务。

## 4. 核心功能清单（V1）
- 用户模块
- 账号注册/登录
- 基础权限控制（普通用户/管理员）
- 博客内容模块
- 文章 CRUD（发布、编辑、删除、下线）
- 分类与标签管理
- 草稿与定时发布（可选）
- 评论模块
- 评论发表、回复
- 评论审核与屏蔽
- 运营模块
- 热门文章（基于阅读量）
- 文章搜索（可先用 MySQL LIKE，后续升级 ES）

## 5. 数据与缓存设计（V1）

### 5.1 MySQL（核心表建议）
- `user`：用户信息、状态、角色
- `article`：文章主体、状态、发布时间
- `category`：分类
- `tag`：标签
- `article_tag_rel`：文章标签关系
- `comment`：评论与回复
- `operation_log`：后台操作日志

### 5.2 Redis（缓存建议）
- 文章详情缓存：`blog:article:{id}`
- 首页文章列表缓存：`blog:home:page:{pageNo}`
- 热门文章榜单缓存：`blog:hot:list`
- 登录态与令牌黑名单缓存：`blog:auth:*`

## 6. 工程规范建议
- 包结构按领域拆分，避免按技术层过度耦合。
- 全局统一响应格式与异常处理。
- 参数校验使用 `jakarta validation`。
- 数据访问建议优先 `MyBatis-Plus` 或 `Spring Data JPA`（二选一即可）。
- 接口文档集成 `springdoc-openapi`。
- 日志建议接入 `Slf4j + Logback`，并规划 traceId。

## 7. 里程碑计划
- M1（基础搭建）
- Maven 多模块骨架
- 配置中心/注册中心接入（基于 Spring Cloud Alibaba）
- MySQL、Redis 连接与基础配置
- M2（内容主流程）
- 用户登录 + 文章管理 + 分类标签
- 评论功能与后台审核
- M3（稳定性与上线）
- 缓存策略完善
- 基础限流、防刷、审计日志
- 部署脚本与监控告警

## 8. 下一步（建议）
1. 先初始化 Maven 多模块工程骨架。
2. 落地 `blog-content` 的文章 CRUD（最小可用功能）。
3. 完成 MySQL 表结构 SQL 与 Redis key 规范文档。

