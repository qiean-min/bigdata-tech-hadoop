# 大数据环境部署总览

## 目录结构（已存在）

```
/opt/bigdata/
├── data/          # 原始数据目录（用户数据、行为数据等）
├── logs/          # 所有服务的日志目录
├── services/      # 所有服务安装目录（解压后的文件）
│   ├── jdk8/      # JDK8
│   ├── hadoop/    # Hadoop
│   ├── mysql/     # MySQL
│   ├── hive/      # Hive
│   ├── spark/     # Spark
│   ├── kafka/     # Kafka
│   ├── redis/     # Redis
│   ├── elasticsearch/  # Elasticsearch
│   ├── kibana/    # Kibana
│   └── xxl-job/   # XXL-Job
└── software/      # 原始软件包目录（已存在9个压缩包）
```

---

## 各组件部署路径对应表

| 组件 | 软件包 | 安装目录 | 数据目录 | 日志目录 |
|------|--------|----------|----------|----------|
| JDK8 | OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz | /opt/bigdata/services/jdk8 | - | - |
| Hadoop | hadoop-2.6.5.tar.gz | /opt/bigdata/services/hadoop | /opt/bigdata/data/hadoop | /opt/bigdata/logs/hadoop |
| MySQL | mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz | /opt/bigdata/services/mysql | /opt/bigdata/data/mysql | /opt/bigdata/logs/mysql |
| Hive | apache-hive-1.1.1-bin.tar.gz | /opt/bigdata/services/hive | - | /opt/bigdata/logs/hive |
| Spark | spark-1.6.3-bin-hadoop2.6.tgz | /opt/bigdata/services/spark | - | /opt/bigdata/logs/spark |
| Kafka | kafka_2.11-0.10.2.2.tgz | /opt/bigdata/services/kafka | /opt/bigdata/data/kafka | /opt/bigdata/logs/kafka |
| Redis | redis-6.2.14.tar.gz | /opt/bigdata/services/redis | /opt/bigdata/data/redis | /opt/bigdata/logs/redis |
| Elasticsearch | elasticsearch-6.8.23.tar.gz | /opt/bigdata/services/elasticsearch | /opt/bigdata/data/elasticsearch | /opt/bigdata/logs/elasticsearch |
| Kibana | kibana-6.8.23-linux-x86_64.tar.gz | /opt/bigdata/services/kibana | - | /opt/bigdata/logs/kibana |
| XXL-Job | 需下载 | /opt/bigdata/services/xxl-job | - | /opt/bigdata/logs/xxl-job |

---

## 通用部署步骤

### 第一步：准备工作（已完成）
- [x] 已下载9个必备软件包到 /opt/bigdata/software/
- [x] 目录结构已创建

### 第二步：创建hadoop用户
```bash
# 在nvwang用户下执行
sudo useradd hadoop
sudo passwd hadoop  # 设置密码：hadoop123

# 配置sudo免密
sudo echo "hadoop ALL=(ALL) NOPASSWD:ALL" | sudo tee -a /etc/sudoers

# 修改目录权限
sudo chown -R hadoop:hadoop /opt/bigdata

# 切换到hadoop用户
su - hadoop
```

### 第三步：按顺序部署各组件

**推荐部署顺序：**
1. JDK8（基础环境）
2. Hadoop（HDFS + YARN）
3. MySQL（元数据存储）
4. Hive（数据仓库）
5. Spark（计算引擎）
6. Kafka（消息队列）
7. Redis（缓存）
8. Elasticsearch（日志存储）
9. Kibana（日志可视化）
10. XXL-Job（任务调度）

---

## 各组件通用解压命令

以jdk为例，所有组件解压方式类似：

```bash
# 1. 进入软件包目录
cd /opt/bigdata/software

# 2. 解压到services目录
tar -zxvf 软件包名.tar.gz -C /opt/bigdata/services/

# 3. 进入services目录重命名
cd /opt/bigdata/services
mv 解压后的目录名 组件名

# 示例：JDK
tar -zxvf OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv jdk8u482-b08 jdk8

# 示例：Hadoop
tar -zxvf hadoop-2.6.5.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv hadoop-2.6.5 hadoop

# 示例：MySQL
tar -zxvf mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv mysql-5.7.33-linux-glibc2.12-x86_64 mysql

# 示例：Hive
tar -zxvf apache-hive-1.1.1-bin.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv apache-hive-1.1.1-bin hive

# 示例：Spark
tar -zxvf spark-1.6.3-bin-hadoop2.6.tgz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv spark-1.6.3-bin-hadoop2.6 spark

# 示例：Kafka
tar -zxvf kafka_2.11-0.10.2.2.tgz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv kafka_2.11-0.10.2.2 kafka

# 示例：Elasticsearch
tar -zxvf elasticsearch-6.8.23.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv elasticsearch-6.8.23 elasticsearch

# 示例：Kibana
tar -zxvf kibana-6.8.23-linux-x86_64.tar.gz -C /opt/bigdata/services/
cd /opt/bigdata/services
mv kibana-6.8.23-linux-x86_64 kibana
```

---

## 部署完成验证

### 进程验证
```bash
# 查看所有Java进程
jps

# 预期看到的进程：
# NameNode（Hadoop）
# DataNode（Hadoop）
# SecondaryNameNode（Hadoop）
# ResourceManager（Hadoop）
# NodeManager（Hadoop）
# QuorumPeerMain（Zookeeper）
# Kafka（Kafka）
# Elasticsearch（ES）
# redis-server（Redis）
# jar（XXL-Job）
```

### Web UI访问验证
| 组件 | 地址 | 默认账号/密码 |
|------|------|---------------|
| HDFS NameNode | http://虚拟机IP:50070 | - |
| YARN ResourceManager | http://虚拟机IP:8088 | - |
| Elasticsearch | http://虚拟机IP:9200 | - |
| Kibana | http://虚拟机IP:5601 | - |
| XXL-Job Admin | http://虚拟机IP:8080/xxl-job-admin | admin/123456 |

### 端口验证
```bash
# 检查端口是否监听
netstat -tlnp | grep -E '50070|8088|3306|9092|6379|9200|5601|8080'
```

---

## 数据上传说明

### 原始数据位置
原始数据需要上传到 `/opt/bigdata/data/` 目录下：
```
/opt/bigdata/data/
├── user/          # 用户基础数据
│   └── user_info.csv
├── behavior/      # 用户行为数据
│   ├── user_behavior.csv
│   └── user_order.csv
└── other/         # 其他数据
```

### 数据上传方式（Windows -> 虚拟机）
```powershell
# 使用scp命令上传（在Windows PowerShell执行）
scp D:\本地数据路径\*.csv hadoop@虚拟机IP:/opt/bigdata/data/user/

# 或者使用sftp工具（如FileZilla、WinSCP）
```

### HDFS数据导入
```bash
# 数据上传到本地后，导入HDFS
hdfs dfs -mkdir -p /user/hive/warehouse/user_profile.db/
hdfs dfs -put /opt/bigdata/data/user/*.csv /user/hive/warehouse/user_profile.db/
```

---

## 重要提示

1. **运行用户**：所有组件都在 `hadoop` 用户下运行，禁止使用root用户
2. **目录权限**：确保 `/opt/bigdata` 及其子目录的所有者为 `hadoop:hadoop`
3. **防火墙**：开发环境建议关闭防火墙，或开放必要端口
4. **SELinux**：建议关闭，避免权限问题
5. **内存配置**：根据虚拟机内存大小，调整各组件的JVM参数
6. **日志排查**：所有日志都在 `/opt/bigdata/logs/` 对应组件目录下
