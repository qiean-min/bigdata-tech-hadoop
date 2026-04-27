# Elasticsearch 6.8.23, Logstash 6.8.23 & Kibana 6.8.23 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- ES 安装目录：/opt/bigdata/services/elasticsearch
- ES 数据目录：/opt/bigdata/data/elasticsearch
- ES 日志目录：/opt/bigdata/logs/elasticsearch
- Logstash 安装目录：/opt/bigdata/services/logstash
- Kibana 安装目录：/opt/bigdata/services/kibana
- 版本：6.8.23

---

## 前置依赖环境

- ✅ JDK 8 已安装并配置
- ✅ hadoop 用户可用（ES 不能用 root 启动）

---

## 第一部分：Elasticsearch 6.8.23 部署

### 步骤1：解压 ES

```bash
cd /opt/bigdata/software

tar -zxvf elasticsearch-6.8.23.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv elasticsearch-6.8.23 elasticsearch
```

### 步骤2：创建必要目录

```bash
# ES 数据目录
mkdir -p /opt/bigdata/data/elasticsearch

# ES 日志目录
mkdir -p /opt/bigdata/logs/elasticsearch
```

### 步骤3：修改核心配置文件

```bash
cd $ES_HOME/config
vim elasticsearch.yml
```

关键配置：

```yaml
# 集群名称（随便取）
cluster.name: bigdata-cluster

# 节点名称（单节点随便取）
node.name: node-1

# 数据目录和日志目录
path.data: /opt/bigdata/data/elasticsearch
path.logs: /opt/bigdata/logs/elasticsearch

# 绑定地址（允许所有 IP 访问）
network.host: 0.0.0.0

# HTTP 端口
http.port: 9200

# 单节点发现配置（单节点不需要集群发现）
discovery.type: single-node

# 关闭跨域检查（方便后续用可视化工具访问）
http.cors.enabled: true
http.cors.allow-origin: "*"
```

**快速修改命令（可选）**：

```bash
cd /opt/bigdata/services/elasticsearch/config

sed -i 's/#cluster.name:.*/cluster.name: bigdata-cluster/g' elasticsearch.yml
sed -i 's/#node.name:.*/node.name: node-1/g' elasticsearch.yml
sed -i 's/#path.data:.*/path.data: \/opt\/bigdata\/data\/elasticsearch/g' elasticsearch.yml
sed -i 's/#path.logs:.*/path.logs: \/opt\/bigdata\/logs\/elasticsearch/g' elasticsearch.yml
sed -i 's/#network.host:.*/network.host: 0.0.0.0/g' elasticsearch.yml
sed -i 's/#http.port:.*/http.port: 9200/g' elasticsearch.yml

# 添加单节点配置和跨域配置
echo 'discovery.type: single-node' >> elasticsearch.yml
echo 'http.cors.enabled: true' >> elasticsearch.yml
echo 'http.cors.allow-origin: "*"' >> elasticsearch.yml
```

验证配置修改：

```bash
grep -v '^#' /opt/bigdata/services/elasticsearch/config/elasticsearch.yml | grep -v '^$'
```

### 步骤4：修改 JVM 内存配置（根据虚拟机内存调整）

```bash
vim /opt/bigdata/services/elasticsearch/config/jvm.options
```

修改堆内存：

```bash
# 找到以下两行，修改为合适的值（建议虚拟机总内存的一半左右）
-Xms512m
-Xmx512m

# 如果虚拟机内存 2GB，可以设置为 1GB
# -Xms1g
# -Xmx1g
```

### 步骤5：修改系统内核参数（必须！root 权限）

Elasticsearch 需要较大的虚拟内存，默认不够，会启动失败。

```bash
# 在 nvwang 用户下执行
sudo vim /etc/sysctl.conf
```

添加以下内容：

```bash
vm.max_map_count=262144
```

生效：

```bash
sudo sysctl -p

# 验证
sysctl vm.max_map_count
# 应该输出 vm.max_map_count = 262144
```

### 步骤6：修改文件打开数限制（可选，建议配置）

```bash
sudo vim /etc/security/limits.conf
```

添加：

```bash
hadoop soft nofile 65536
hadoop hard nofile 65536
hadoop soft nproc 4096
hadoop hard nproc 4096
```

重新登录生效。

### 步骤7：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Elasticsearch
export ES_HOME=/opt/bigdata/services/elasticsearch
export PATH=$PATH:$ES_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

### 步骤8：启动 Elasticsearch

```bash
# 前台启动（先测试）
elasticsearch
# 如果能正常启动不报错，按 Ctrl+C 停止，再用后台方式启动

# 后台启动（推荐）
elasticsearch -d
```

### 步骤9：验证 ES 启动

#### 9.1 检查进程

```bash
ps -ef | grep elasticsearch
# 应该看到 java 进程在运行 Elasticsearch
```

#### 9.2 检查端口

```bash
netstat -tlnp | grep 9200
# 应该看到 0.0.0.0:9200 处于 LISTEN 状态
```

#### 9.3 检查日志（如果启动失败看这里）

```bash
tail -100 /opt/bigdata/logs/elasticsearch/bigdata-cluster.log
```

#### 9.4 HTTP 访问测试

```bash
curl http://localhost:9200
```

正常返回如下 JSON 表示成功：

```json
{
  "name" : "node-1",
  "cluster_name" : "bigdata-cluster",
  "cluster_uuid" : "xxxxxxx",
  "version" : {
    "number" : "6.8.23",
    "build_flavor" : "default",
    "build_type" : "tar",
    "build_hash" : "xxxx",
    "build_date" : "xxxx",
    "build_snapshot" : false,
    "lucene_version" : "7.7.3",
    "minimum_wire_compatibility_version" : "5.6.0",
    "minimum_index_compatibility_version" : "5.0.0"
  },
  "tagline" : "You Know, for Search"
}
```

浏览器访问也可以测试：`http://虚拟机IP:9200`

---

## 第二部分：Logstash 6.8.23 部署

### 步骤1：解压 Logstash

```bash
cd /opt/bigdata/software

tar -zxvf logstash-6.8.23.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv logstash-6.8.23 logstash
```

### 步骤2：创建必要目录

```bash
# Logstash 日志目录
mkdir -p /opt/bigdata/logs/logstash

# Logstash 配置目录
mkdir -p /opt/bigdata/services/logstash/config
```

### 步骤3：创建 Logstash 配置文件

创建 Spring Boot 日志收集配置：

```bash
cd /opt/bigdata/services/logstash/config
vim logstash-userprofile.conf
```

添加以下内容：

```ruby
input {
  file {
    path => "/opt/bigdata/logs/userprofile-json.log"
    codec => json
    start_position => "beginning"
    sincedb_path => "/opt/bigdata/logs/logstash/sincedb_userprofile"
  }
}

filter {
  mutate {
    add_field => { "app" => "userprofile" }
  }
}

output {
  elasticsearch {
    hosts => ["http://localhost:9200"]
    index => "userprofile-logs-%{+YYYY.MM.dd}"
  }
  stdout {
    codec => rubydebug
  }
}
```

### 步骤4：配置 JVM 内存（可选）

```bash
vim /opt/bigdata/services/logstash/config/jvm.options
```

修改堆内存（根据虚拟机内存调整）：

```bash
-Xms256m
-Xmx512m
```

### 步骤5：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Logstash
export LOGSTASH_HOME=/opt/bigdata/services/logstash
export PATH=$PATH:$LOGSTASH_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

### 步骤6：测试 Logstash 配置

```bash
cd /opt/bigdata/services/logstash
bin/logstash --config.test_and_exit -f config/logstash-userprofile.conf
```

看到 `Configuration OK` 表示配置正确。

### 步骤7：启动 Logstash

```bash
cd /opt/bigdata/services/logstash

# 前台启动（先测试）
bin/logstash -f config/logstash-userprofile.conf
# 如果能正常启动不报错，按 Ctrl+C 停止，再用后台方式启动

# 后台启动（推荐）
nohup bin/logstash -f config/logstash-userprofile.conf > /opt/bigdata/logs/logstash/logstash.log 2>&1 &
```

### 步骤8：验证 Logstash 启动

#### 8.1 检查进程

```bash
ps -ef | grep logstash
# 应该看到 java 进程在运行 Logstash
```

#### 8.2 查看启动日志

```bash
tail -f /opt/bigdata/logs/logstash/logstash.log
```

看到类似以下日志表示启动成功：

```
Successfully started Logstash API endpoint {:port=>9600}
```

#### 8.3 验证日志收集

启动 Spring Boot 应用生成日志，然后检查 Elasticsearch 索引：

```bash
curl http://localhost:9200/_cat/indices?v
# 应该能看到 userprofile-logs-* 开头的索引
```

---

## 第三部分：Kibana 6.8.23 部署

### 步骤1：解压 Kibana

```bash
cd /opt/bigdata/software

tar -zxvf kibana-6.8.23-linux-x86_64.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv kibana-6.8.23-linux-x86_64 kibana

# 配置 Kibana 日志目录
mkdir -p /opt/bigdata/logs/kibana
```

### 步骤2：修改配置文件

```bash
cd $KIBANA_HOME/config
vim kibana.yml
```

修改以下配置：

```yaml
# Kibana 端口
server.port: 5601

# 绑定地址（允许所有 IP 访问）
server.host: "0.0.0.0"

# 连接的 Elasticsearch 地址
elasticsearch.hosts: ["http://localhost:9200"]

# Kibana 索引名（默认即可）
kibana.index: ".kibana"

# 中文界面（可选，推荐开启）
i18n.locale: "zh-CN"
```

**快速修改命令（可选）**：

```bash
cd /opt/bigdata/services/kibana/config

sed -i 's/#server.port:.*/server.port: 5601/g' kibana.yml
sed -i 's/#server.host:.*/server.host: "0.0.0.0"/g' kibana.yml
sed -i 's/#elasticsearch.hosts:.*/elasticsearch.hosts: ["http:\/\/localhost:9200"]/g' kibana.yml
echo 'i18n.locale: "zh-CN"' >> kibana.yml
```

验证配置修改：

```bash
grep -v '^#' /opt/bigdata/services/kibana/config/kibana.yml | grep -v '^$'
```

### 步骤3：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Kibana
export KIBANA_HOME=/opt/bigdata/services/kibana
export PATH=$PATH:$KIBANA_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

### 步骤4：启动 Kibana

```bash
cd /opt/bigdata/services/kibana

# 后台启动
nohup bin/kibana > /opt/bigdata/logs/kibana/kibana.log 2>&1 &
```

注意：Kibana 启动较慢，需要等待 **1-2 分钟** 才能完全启动！

### 步骤5：验证 Kibana

#### 5.1 检查进程

```bash
ps -ef | grep kibana
# 应该看到 node 进程在运行 Kibana
```

#### 5.2 检查端口

```bash
netstat -tlnp | grep 5601
# 应该看到 0.0.0.0:5601 处于 LISTEN 状态
```

#### 5.3 查看启动日志

```bash
tail -f /opt/bigdata/logs/kibana/kibana.log
```

看到类似以下日志表示启动成功：

```
Status changed from yellow to green - Ready
```

#### 5.4 浏览器访问

在 Windows 浏览器访问：`http://虚拟机IP:5601`

如果配置了中文界面，应该能看到 Kibana 中文主页。

---

## ⚠️ ES, Logstash & Kibana 常见问题

### Elasticsearch 问题

#### 问题1：启动报错 max virtual memory areas vm.max_map_count [65530] is too low

**原因**：内核参数 vm.max_map_count 太小

**解决方案**（已在步骤5配置）：

```bash
sudo sysctl -w vm.max_map_count=262144
# 永久生效要写入 /etc/sysctl.conf
```

#### 问题2：启动报错 can not run elasticsearch as root

**原因**：Elasticsearch 出于安全考虑，禁止用 root 用户启动

**解决方案**：必须用 hadoop 用户启动

```bash
# 确保用 hadoop 用户
su - hadoop
elasticsearch -d
```

#### 问题3：启动报权限错误

**原因**：ES 目录权限不对

**解决方案**：

```bash
sudo chown -R hadoop:hadoop /opt/bigdata/services/elasticsearch
sudo chown -R hadoop:hadoop /opt/bigdata/data/elasticsearch
sudo chown -R hadoop:hadoop /opt/bigdata/logs/elasticsearch
```

#### 问题4：内存不够，启动卡死

**原因**：jvm.options 中设置的堆内存太大

**解决方案**：

```bash
vim /opt/bigdata/services/elasticsearch/config/jvm.options

# 改小一点：
-Xms256m
-Xmx256m
```

#### 问题5：ES 启动后浏览器访问不了

**原因**：防火墙没关或 network.host 没设置 0.0.0.0

**解决方案**：

```bash
# 1. 关闭防火墙
sudo systemctl stop firewalld

# 2. 检查配置
grep network.host /opt/bigdata/services/elasticsearch/config/elasticsearch.yml
# 必须是 network.host: 0.0.0.0
```

---

### Kibana 问题

#### 问题1：Kibana 启动后显示 "Kibana server is not ready yet"

**原因**：Kibana 还在启动中，或连接不上 ES

**解决方案**：

1. 等 1-2 分钟
2. 检查 ES 是否正常：`curl http://localhost:9200`
3. 检查 kibana.yml 中的 elasticsearch.hosts 配置正确

#### 问题2：浏览器访问不了 Kibana

**原因**：server.host 没配置成 0.0.0.0

**解决方案**：

```bash
grep server.host /opt/bigdata/services/kibana/config/kibana.yml
# 确保是 server.host: "0.0.0.0"
```

#### 问题3：Kibana 启动时报 Elasticsearch 版本不兼容

**原因**：Kibana 和 ES 版本必须严格一致

**解决方案**：确保两者都是 6.8.23 版本

---

### Logstash 问题

#### 问题1：Logstash 启动后不收集日志

**原因**：日志文件路径不对，或者没有日志文件

**解决方案**：
1. 检查日志文件是否存在：`ls -l /opt/bigdata/logs/userprofile-json.log`
2. 检查配置文件中的 path 是否正确
3. 检查 sincedb 文件：`rm /opt/bigdata/logs/logstash/sincedb_userprofile`，重启 Logstash

#### 问题2：Logstash 连接 Elasticsearch 失败

**原因**：Elasticsearch 未启动，或者地址配置错误

**解决方案**：
1. 检查 ES 是否启动：`curl http://localhost:9200`
2. 检查配置文件中的 hosts 是否正确
3. 检查防火墙是否关闭

#### 问题3：Logstash 内存不足

**原因**：JVM 堆内存设置太大

**解决方案**：
```bash
vim /opt/bigdata/services/logstash/config/jvm.options
# 改小一点：
-Xms256m
-Xmx256m
```

#### 问题4：JSON 日志解析失败

**原因**：日志格式不是标准 JSON

**解决方案**：
1. 检查 Spring Boot 的 logback 配置是否正确生成 JSON
2. 查看 Logstash 日志：`tail -f /opt/bigdata/logs/logstash/logstash.log`

---

## 🛑 停止服务

### 停止 Kibana

```bash
ps -ef | grep kibana | grep -v grep | awk '{print $2}' | xargs kill
```

### 停止 Logstash

```bash
ps -ef | grep logstash | grep -v grep | awk '{print $2}' | xargs kill
```

### 停止 Elasticsearch

```bash
# 方法1：用 jps 找到进程 ID 然后 kill
jps
# 找到 Elasticsearch 的进程 ID（名字通常叫 Elasticsearch）
kill <pid>

# 方法2：用 pkill
pkill -f elasticsearch
```

> 注意：不要用 kill -9 强制杀，尽量用正常 kill，让 ES 优雅关闭，避免数据损坏

---

## 🔄 重启流程

### ES 重启

```bash
# 1. 停止 ES
pkill -f elasticsearch

# 2. 等 5 秒
sleep 5

# 3. 重新启动
elasticsearch -d

# 4. 验证
curl http://localhost:9200
```

### Logstash 重启

```bash
# 1. 停止 Logstash
pkill -f logstash

# 2. 等 3 秒
sleep 3

# 3. 重新启动
cd /opt/bigdata/services/logstash
nohup bin/logstash -f config/logstash-userprofile.conf > /opt/bigdata/logs/logstash/logstash.log 2>&1 &

# 4. 查看日志（看是否启动成功）
tail -f /opt/bigdata/logs/logstash/logstash.log
```

### Kibana 重启

```bash
# 1. 停止 Kibana
pkill -f kibana

# 2. 等 3 秒
sleep 3

# 3. 重新启动
cd /opt/bigdata/services/kibana
nohup bin/kibana > /opt/bigdata/logs/kibana/kibana.log 2>&1 &

# 4. 查看日志（看是否启动成功）
tail -f /opt/bigdata/logs/kibana/kibana.log
```

---

## 💡 常用操作

### Elasticsearch 常用命令

```bash
# 查看集群健康
curl http://localhost:9200/_cat/health?v

# 查看节点
curl http://localhost:9200/_cat/nodes?v

# 查看所有索引
curl http://localhost:9200/_cat/indices?v

# 创建测试索引
curl -X PUT http://localhost:9200/test

# 插入测试数据
curl -X POST http://localhost:9200/test/_doc/1 -H 'Content-Type: application/json' -d '{"name": "张三", "age": 25, "city": "北京"}'

# 查询数据
curl http://localhost:9200/test/_search?pretty

# 删除测试索引
curl -X DELETE http://localhost:9200/test
```

### Kibana 使用

1. 浏览器访问 `http://虚拟机IP:5601`
2. 点击左侧 "Discover" 查看数据
3. 点击左侧 "Dev Tools" 可以执行 DSL 查询
4. 在 Dev Tools 中可以执行 ES 命令：

```
GET /_cat/indices?v

PUT /user_profile
{
  "mappings": {
    "properties": {
      "user_id": { "type": "keyword" },
      "user_name": { "type": "text" },
      "tags": { "type": "keyword" }
    }
  }
}
```

---

## ✅ 部署检查清单

### Elasticsearch

- [ ] 压缩包已解压到 /opt/bigdata/services/elasticsearch
- [ ] 数据目录和日志目录已创建
- [ ] elasticsearch.yml 已正确配置
  - [ ] cluster.name: bigdata-cluster
  - [ ] node.name: node-1
  - [ ] path.data 和 path.logs 配置正确
  - [ ] network.host: 0.0.0.0
  - [ ] discovery.type: single-node
  - [ ] http.cors.enabled: true
- [ ] jvm.options 堆内存已根据虚拟机调整
- [ ] 内核参数 vm.max_map_count=262144 已配置
- [ ] 环境变量已配置并生效
- [ ] ES 服务已启动（elasticsearch -d）
- [ ] 端口 9200 正常监听
- [ ] curl http://localhost:9200 正常返回 JSON
- [ ] 浏览器可以访问 ES Web 界面

### Logstash

- [ ] 压缩包已解压到 /opt/bigdata/services/logstash
- [ ] 日志目录已创建
- [ ] logstash-userprofile.conf 配置文件已创建
  - [ ] input.file.path 配置正确
  - [ ] output.elasticsearch.hosts 配置正确
- [ ] jvm.options 堆内存已根据虚拟机调整
- [ ] 环境变量已配置并生效
- [ ] 配置文件测试通过（Configuration OK）
- [ ] Logstash 服务已启动
- [ ] 可以看到 userprofile-logs-* 索引在 ES 中

### Kibana

- [ ] 压缩包已解压到 /opt/bigdata/services/kibana
- [ ] kibana.yml 已正确配置
  - [ ] server.port: 5601
  - [ ] server.host: "0.0.0.0"
  - [ ] elasticsearch.hosts 配置正确
  - [ ] i18n.locale: "zh-CN" （可选）
- [ ] 环境变量已配置并生效
- [ ] 日志目录已创建
- [ ] Kibana 服务已启动
- [ ] 端口 5601 正常监听
- [ ] 浏览器可以访问 Kibana 界面
- [ ] Kibana 可以正常连接 Elasticsearch

---

## 📝 项目应用

本项目中 ELK（Elasticsearch + Logstash + Kibana）主要用于：

1. **日志收集与分析** - 收集各个组件（Hadoop、Hive、Spark、Kafka、Spring Boot）的日志
2. **用户画像标签全文检索** - 将用户画像标签存入 ES，支持全文检索和多维度筛选
3. **系统监控** - 监控各个组件的运行状态、性能指标

### ELK 工作流程

```
Spring Boot 应用 → JSON 日志文件 → Logstash → Elasticsearch → Kibana
```

---

> **最后更新**：2026-04-27
> **环境**：CentOS 7.9, Elasticsearch 6.8.23, Logstash 6.8.23, Kibana 6.8.23, hadoop 用户
