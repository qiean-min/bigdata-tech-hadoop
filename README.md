# 大数据用户画像系统

《大数据开发实战》课程期末综合实践项目 — 基于单机环境的大数据用户画像系统，实现用户标签化、用户分层及消费能力预测，覆盖大数据离线计算、实时日志接入、机器学习模型落地的完整流程。

---

## 技术栈

| 组件 | 版本 | 用途 |
|------|------|------|
| JDK | 8 | Java 运行环境 |
| Hadoop | 2.6.5 | 分布式存储（伪分布式） |
| Hive | 1.1.1 | 离线数仓与数据统计 |
| Spark | 1.6.3 | 数据计算与机器学习 |
| Kafka | 0.10.2.2 | 实时数据传输 |
| Redis | 6.2.14 | 热点数据缓存 |
| MySQL | 5.7 | 结构化数据存储 |
| Elasticsearch | 6.8.23 | 日志存储与检索 |
| Kibana | 6.8.23 | 日志可视化 |
| XXL-Job | 2.3.1 | 任务调度 |
| SpringBoot | 2.7.x | RESTful 服务接口 |

---

## 文档导航

### 入门

| 文档 | 说明 |
|------|------|
| [QUICK_START.md](docs/QUICK_START.md) | **快速开始** — 从零部署全流程，包含环境配置、组件部署顺序、验证步骤、数据上传和项目运行 |
| [DOWNLOAD_LINKS.md](docs/DOWNLOAD_LINKS.md) | **软件包下载** — 所有组件的下载链接和 wget 命令 |
| [HOMEWORK_REQUIREMENTS.md](docs/HOMEWORK_REQUIREMENTS.md) | **作业要求** — 课程期末综合实践任务说明 |

### 组件部署

每个组件一份独立文档，包含完整部署步骤和踩坑点：

| 组件 | 文档 | 关键踩坑点 |
|------|------|------------|
| JDK 8 | [JDK8_DEPLOYMENT.md](docs/JDK8_DEPLOYMENT.md) | — |
| Hadoop | [HADOOP_DEPLOYMENT.md](docs/HADOOP_DEPLOYMENT.md) | Web UI 绑定地址 |
| MySQL | [MYSQL_DEPLOYMENT.md](docs/MYSQL_DEPLOYMENT.md) | SELinux、权限、密码重置 |
| Hive | [HIVE_DEPLOYMENT.md](docs/HIVE_DEPLOYMENT.md) | jline 冲突、变量未解析、MySQL 权限 |
| Maven | [MAVEN_DEPLOYMENT.md](docs/MAVEN_DEPLOYMENT.md) | 镜像源配置 |
| Spark | [SPARK_DEPLOYMENT.md](docs/SPARK_DEPLOYMENT.md) | 模式选择、依赖冲突 |
| Kafka | [KAFKA_DEPLOYMENT.md](docs/KAFKA_DEPLOYMENT.md) | ZooKeeper 配置 |
| Redis | [REDIS_DEPLOYMENT.md](docs/REDIS_DEPLOYMENT.md) | CentOS 7 gcc 编译 |
| ELK | [ELK_DEPLOYMENT.md](docs/ELK_DEPLOYMENT.md) | root 启动限制、vm.max_map_count |
| XXL-Job | [XXL_JOB_DEPLOYMENT.md](docs/XXL_JOB_DEPLOYMENT.md) | 源码编译、数据库初始化 |

### 运维与排障

| 文档 | 说明 |
|------|------|
| [COMMAND_REFERENCE.md](docs/COMMAND_REFERENCE.md) | **命令手册** — 服务启停、一键脚本、项目编译、数据流水线、验证命令 |
| [TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md) | **踩坑指南** — 通用经验、Hive 重点坑、MySQL 表问题、HDFS 权限、Redis 连接等 |

---

## 项目目录结构

```
bigdata-tech-hadoop/
├── docs/                       # 项目文档
├── scripts/                    # 部署脚本
├── config/                     # 配置文件（同步到虚拟机）
│   ├── hadoop/
│   ├── hive/
│   ├── spark/
│   ├── kafka/
│   └── redis/
├── springboot-userprofile/     # SpringBoot 后端项目
├── spark-etl/                  # Spark ETL 与机器学习
├── data/                       # 模拟数据
│   ├── user/                   # 用户基础数据
│   └── behavior/               # 用户行为日志
└── sql/                        # SQL 脚本
    ├── mysql/                  # MySQL 建表语句
    └── hive/                   # Hive 数仓建表语句
```

---

## 双环境架构

| 环境 | 用途 | 说明 |
|------|------|------|
| Windows 11（宿主机） | 代码开发、Git 版本管理 | SpringBoot Java、Spark Scala/Java |
| CentOS 7.9（虚拟机） | 运行所有大数据组件 | 运行用户：hadoop，安装目录：`/opt/bigdata/` |

---

## 核心模块

| 模块 | 说明 |
|------|------|
| 数据采集 | Kafka 单节点数据生产与消费，模拟用户订单数据 |
| 离线 ETL 与数仓 | Hive 三层数仓（ODS/DWD/DWS），Spark SQL 清洗与标签生成 |
| SVM 模型 | Spark MLlib 用户消费能力二分类预测 |
| 结果存储 | MySQL 存储标签，Redis 缓存热点数据 |
| 服务接口 | SpringBoot RESTful API（标签查询 + 消费预测） |
| 任务调度 | XXL-Job 定时任务（ETL 更新、模型重训练） |
| 日志监控 | ELK 日志收集与 Kibana 可视化 |

---

## 默认账号密码

| 组件 | 账号 | 密码 |
|------|------|------|
| MySQL root | root | root123 |
| MySQL hive | hive | hive123 |
| Redis | — | redis123 |
| XXL-Job Admin | admin | 123456 |

---

## 快速开始

```bash
# 1. 创建 hadoop 用户（虚拟机中，nvwang 用户下）
sudo useradd hadoop && sudo passwd hadoop
sudo chown -R hadoop:hadoop /opt/bigdata && su - hadoop

# 2. 按顺序部署组件（详见 QUICK_START.md）
# JDK → Hadoop → MySQL → Hive → Spark → Kafka → Redis → ES → Kibana → XXL-Job

# 3. 验证环境
jps    # 检查所有 Java 进程

# 4. 运行数据流水线（详见 COMMAND_REFERENCE.md）
```

详见 [QUICK_START.md](docs/QUICK_START.md)。
