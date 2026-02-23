# 本地运行与联调指南

## 1. 基础环境
- JDK 21
- Maven 3.9+
- MySQL 8.x（数据库：`xiaomay_blog`）
- Redis 7.x

## 2. 启动顺序
1. 启动 MySQL 与 Redis
2. 启动 `blog-content`
3. 启动 `blog-auth`
4. 启动 `blog-gateway`

## 3. 启动命令
```bash
mvn -pl blog-content spring-boot:run
mvn -pl blog-auth spring-boot:run
mvn -pl blog-gateway spring-boot:run
```

## 4. 接口联调（通过网关）

### 4.1 注册
```bash
curl -X POST 'http://127.0.0.1:8080/api/auth/register' \
  -H 'Content-Type: application/json' \
  -d '{
    "username":"admin",
    "password":"admin123",
    "nickname":"管理员",
    "email":"admin@example.com"
  }'
```

### 4.2 登录
```bash
curl -X POST 'http://127.0.0.1:8080/api/auth/login' \
  -H 'Content-Type: application/json' \
  -d '{
    "username":"admin",
    "password":"admin123"
  }'
```

### 4.3 查询当前登录用户
```bash
curl 'http://127.0.0.1:8080/api/auth/me' \
  -H 'Authorization: Bearer <TOKEN>'
```

### 4.4 创建文章
```bash
curl -X POST 'http://127.0.0.1:8080/api/articles' \
  -H 'Content-Type: application/json' \
  -d '{
    "title":"我的第一篇博客",
    "summary":"这是摘要",
    "content":"这是正文内容",
    "status":"PUBLISHED",
    "authorId":1,
    "publishTime":"2026-02-22T22:00:00"
  }'
```

### 4.5 分页查询文章
```bash
curl 'http://127.0.0.1:8080/api/articles?page=1&size=10'
```

### 4.6 更新文章
```bash
curl -X PUT 'http://127.0.0.1:8080/api/articles/1' \
  -H 'Content-Type: application/json' \
  -d '{
    "title":"我的第一篇博客（更新）",
    "summary":"更新后的摘要",
    "content":"更新后的正文",
    "status":"PUBLISHED",
    "publishTime":"2026-02-22T22:30:00"
  }'
```

### 4.7 删除文章
```bash
curl -X DELETE 'http://127.0.0.1:8080/api/articles/1'
```

### 4.8 登出
```bash
curl -X POST 'http://127.0.0.1:8080/api/auth/logout' \
  -H 'Authorization: Bearer <TOKEN>'
```
