# 项目 A 部署手册（单机多进程）

> 目标：一台 2C2G 云服务器上跑起 Nginx + Spring Boot + MySQL + Redis，公网只用 80 端口。
> 实测环境：腾讯云轻量 2C2G / Ubuntu 24.04 LTS / 公网 IP 49.234.200.131。

---

## 一、拓扑与端口

```
浏览器
  |  http://49.234.200.131        （公网仅开放 80）
  v
腾讯云轻量 2C2G / Ubuntu 24.04
  +-- Nginx 1.24.0             :80
  |     +-- 静态资源           /var/www/campus-doc  (html / css / js)
  |     +-- /api/              反向代理 -> 127.0.0.1:8080
  |     +-- /swagger-ui/       反向代理 -> 127.0.0.1:8080
  |
  +-- Spring Boot 4.2          :8080（仅回环可达，systemd 托管）
  |     +-- HikariCP -> MySQL 8.0.46   :3306（127.0.0.1）
  |     +-- Lettuce  -> Redis 7.0.15   :6379（127.0.0.1）
  |
  +-- systemd：开机自启 + Restart=on-failure + -Xmx512m
  +-- 防火墙：仅放行 22 / 80（8080 已对公网关闭）
```

| 单元 | 版本 | 端口 | 谁托管 | 说明 |
|---|---|---|---|---|
| Nginx | 1.24.0 | 80 | systemd | 静态资源 + 反向代理，唯一公网入口 |
| 应用 jar | Boot 4.2 / JDK 21 | 8080 | systemd（`campus-doc.service`） | `-Xmx512m` 适配 2G 内存 |
| MySQL | 8.0.46 | 3306 | systemd | 只监听 127.0.0.1 |
| Redis | 7.0.15 | 6379 | systemd | 只监听 127.0.0.1，无密码但不可达即安全 |

---

## 二、首次部署步骤

### 1. 系统与依赖

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk-headless mysql-server redis-server nginx
java -version      # 期望 openjdk 21.x
redis-cli ping     # 期望 PONG
nginx -v           # 期望 nginx/1.24.x
```

### 2. 数据库

```bash
sudo mysql -e "CREATE DATABASE IF NOT EXISTS campus_doc CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
sudo mysql -e "CREATE USER IF NOT EXISTS 'dev'@'localhost' IDENTIFIED BY '你的密码';"
sudo mysql -e "GRANT ALL PRIVILEGES ON campus_doc.* TO 'dev'@'localhost'; FLUSH PRIVILEGES;"
# Ubuntu 的 root 走 auth_socket，只能用 sudo mysql
```

导入数据（**不要用 PowerShell 的 `>` 重定向**，会写成 UTF-16LE）：

```bash
# 本地导出（Windows）
# mysqldump -u dev -p --single-transaction --no-tablespaces --default-character-set=utf8mb4 \
#   --result-file=D:\tmp\campus_doc.sql campus_doc
scp D:\tmp\campus_doc.sql ubuntu@<IP>:/tmp/
# 服务器导入
sudo mysql campus_doc < /tmp/campus_doc.sql
```

> 注意：`mysqldump` **只导数据不导文件**。`uploads/` 目录要单独 `scp -r`，否则会出现"库里有记录、磁盘没文件"的孤儿数据（本项目踩过）。

### 3. 应用

```bash
sudo mkdir -p /opt/campus-doc
# 本地：mvnw -q -B -DskipTests clean package
scp target/campus-doc-0.0.1-SNAPSHOT.jar ubuntu@<IP>:/tmp/campus-doc.jar
sudo mv -f /tmp/campus-doc.jar /opt/campus-doc/campus-doc.jar
sudo chown -R ubuntu:ubuntu /opt/campus-doc      # 否则上传报 AccessDeniedException
```

systemd unit（`deploy/systemd/campus-doc.service`，**LF 换行、无 BOM**）：

```bash
scp deploy/systemd/campus-doc.service ubuntu@<IP>:/tmp/
sudo mv -f /tmp/campus-doc.service /etc/systemd/system/campus-doc.service
sudo chmod 644 /etc/systemd/system/campus-doc.service
sudo systemctl daemon-reload
sudo systemctl enable --now campus-doc
systemctl status campus-doc --no-pager | head -6
```

### 4. Nginx

```bash
sudo mkdir -p /var/www/campus-doc
# 本地：scp -r src/main/resources/static ubuntu@<IP>:/tmp/
sudo cp -r /tmp/static/. /var/www/campus-doc/    # 注意结尾的 /.，否则多一层目录
sudo chown -R www-data:www-data /var/www/campus-doc

# 站点配置（deploy/nginx/campus-doc.conf）
scp deploy/nginx/campus-doc.conf ubuntu@<IP>:/tmp/campus-doc.conf
sudo mv -f /tmp/campus-doc.conf /etc/nginx/sites-available/campus-doc
sudo rm -f /etc/nginx/sites-enabled/default       # 它与我们的 default_server 冲突
sudo ln -sf /etc/nginx/sites-available/campus-doc /etc/nginx/sites-enabled/campus-doc
sudo nginx -t && sudo systemctl reload nginx
```

### 5. 防火墙

云控制台放行 **TCP 80**；**删除 8080 规则**（8080 只给 Nginx 内部访问）。

---

## 三、验收清单（部署完成的唯一判据）

```bash
# 在服务器上
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1/            # 200
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1/api/users   # 401
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1/app.css     # 200
redis-cli KEYS 'cache:*'                                              # 有 key
redis-cli TTL cache:categories:v1                                     # 0~600 之间
```

```powershell
# 在公网机器上
curl.exe -s -o NUL -w "%{http_code}`n" http://<IP>/                   # 200
curl.exe -s -o NUL -w "%{http_code}`n" http://<IP>/api/users          # 401
curl.exe -s -o NUL -w "%{http_code}`n" http://<IP>:8080/api/users     # 连不通（期望）
```

> **"命令执行成功"不等于"部署成功"**：必须看 `Active` 时间、`Main PID`、状态码三处是否同时变。

---

## 四、日常更新流程

```bash
# 本地
./mvnw -q -B -DskipTests clean package      # 必须 clean！否则 target 里残留的旧 .class 会被打进 jar
scp target/campus-doc-0.0.1-SNAPSHOT.jar ubuntu@<IP>:/tmp/campus-doc.jar
```

```bash
# 服务器
sudo mv -f /tmp/campus-doc.jar /opt/campus-doc/campus-doc.jar
sudo chown ubuntu:ubuntu /opt/campus-doc/campus-doc.jar
sudo systemctl restart campus-doc           # 注意 sudo 单独给，不能写在 && 后面
sleep 8 && systemctl status campus-doc --no-pager | head -6
```

改前端：`scp -r static/. ubuntu@<IP>:/tmp/static/` → `sudo cp -r /tmp/static/. /var/www/campus-doc/`（**不用重启任何服务**，Nginx 直接读磁盘）。

---

## 五、故障排查表

| 现象 | 根因 | 修法 |
|---|---|---|
| 403 Forbidden | 文件属主不是 `www-data` | `sudo chown -R www-data:www-data /var/www/campus-doc` |
| 502 Bad Gateway | Nginx 连不上 8080 | `systemctl status campus-doc`，看 jar 是否活着 |
| 404 但接口明明存在 | `location /api/` 少了结尾斜杠或 proxy_pass 写错 | `sudo nginx -T \| grep -A3 'location /api'` |
| 413 Request Entity Too Large | 只改了 Spring 的 12MB，没改 Nginx | 两层都要配（`client_max_body_size 12m`） |
| 后端日志里 IP 全是 127.0.0.1 | 没透传 `X-Real-IP` / `X-Forwarded-For` | 在 `location` 里加这两个 header |
| 改了代码没生效（1） | IDEA 没 Stop→Start | 重启应用 |
| 改了代码没生效（2） | 换了 jar 没 `systemctl restart` | 重启服务，核对 `Main PID` |
| 改了代码没生效（3） | 只用 `package` 没用 `clean package` | `target/` 里旧 .class 会被打进 jar |
| 上传报 `AccessDeniedException: /opt/campus-doc/uploads` | 目录属主是 root | `sudo chown -R ubuntu:ubuntu /opt/campus-doc` |
| `sudo a && b` 里 b 没权限 | `sudo` 只作用于紧接的那一条命令 | 两条命令各写一个 `sudo` |

---

## 六、回退

```bash
sudo systemctl stop nginx        # 前端不可用，但 8080 若还开着可直接访问
sudo systemctl restart campus-doc
# 想彻底回到单体部署：控制台重新放行 8080，浏览器改访问 :8080
```

---

## 七、已知待办（上线周）

1. 密钥从 jar 内 `application-local.properties` 迁到环境变量（`JWT_SECRET`、`DB_PASSWORD`）。
2. 生产 profile 关闭 Swagger（`springdoc.api-docs.enabled=false`）。
3. `server.address=127.0.0.1`，让 8080 在应用层也不再对外（目前靠防火墙）。
4. 域名 + HTTPS（需 ICP 备案 2–4 周），在 Nginx 上加 5 行配置即可。
5. `uploads/` 定时备份（当前只备份了数据库）。
