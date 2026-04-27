# 大数据用户画像系统

《大数据开发实战》课程期末综合实践项目

## 📚 文档导航

| 文档 | 说明 |
|------|------|
| **[SUMMARY.md](SUMMARY.md)** | 📑 **文档总览导航** - 所有文档的索引与使用建议 |
| [README.md](README.md) | 项目介绍与技术栈说明（本文档） |
| **[docs/DEPLOYMENT_TROUBLESHOOTING.md](docs/DEPLOYMENT_TROUBLESHOOTING.md)** | 🎯 **部署 & 踩坑总入口** - 所有模块化文档索引 + 通用经验 |
| **模块化部署文档** | |
| [docs/JDK8_DEPLOYMENT.md](docs/JDK8_DEPLOYMENT.md) | JDK 8 部署指南 |
| [docs/HADOOP_DEPLOYMENT.md](docs/HADOOP_DEPLOYMENT.md) | Hadoop 2.6.5 部署指南（含Web UI踩坑） |
| [docs/MYSQL_DEPLOYMENT.md](docs/MYSQL_DEPLOYMENT.md) | MySQL 5.7 部署指南（含SELinux、权限、密码重置等坑） |
| [docs/HIVE_DEPLOYMENT.md](docs/HIVE_DEPLOYMENT.md) | Hive 1.1.1 部署指南（**重点推荐**，含所有踩坑点详解） |
| [docs/SPARK_DEPLOYMENT.md](docs/SPARK_DEPLOYMENT.md) | Spark 1.6.3 部署，Spark Shell、WordCount 测试 |
| [docs/KAFKA_DEPLOYMENT.md](docs/KAFKA_DEPLOYMENT.md) | Kafka 0.10.2.2 部署，自带 ZooKeeper，生产消费测试 |
| [docs/REDIS_DEPLOYMENT.md](docs/REDIS_DEPLOYMENT.md) | Redis 6.2.14 部署指南 |
| **其他辅助文档** | |
| [docs/deployment_overview.md](docs/deployment_overview.md) | 部署架构与目录说明（旧版） |
| [docs/download_links.md](docs/download_links.md) | 所有软件包下载链接汇总 |

---

## 项目概述

基于单机环境的大数据用户画像系统，实现用户标签化、用户分层及消费能力预测，覆盖大数据离线计算、实时日志接入、机器学习模型落地的完整流程。

## 技术栈

| 组件 | 版本 | 用途 |
|------|------|------|
| JDK | 8 | Java运行环境 |
| Hadoop | 2.6.5 | 分布式存储（伪分布式） |
| Hive | 1.1.1 | 离线数仓与数据统计 |
| Spark | 1.6.3 | 数据计算与机器学习 |
| Kafka | 0.10.2.2 | 实时数据传输 |
| Redis | 6.2.14 | 热点数据缓存 |
| MySQL | 5.7 | 结构化数据存储 |
| Elasticsearch | 6.8.23 | 日志存储与检索 |
| Kibana | 6.8.23 | 日志可视化 |
| XXL-Job | 2.3.1 | 任务调度 |
| SpringBoot | 2.7.x | RESTful服务接口 |

## 项目目录结构

```
bigdata-tech-hadoop/
├── scripts/                    # 部署脚本
│   └── deploy_all.sh          # 一键部署脚本
├── docs/                       # 文档目录
│   ├── vm_deployment_guide.md # 虚拟机详细部署指南
│   ├── QUICK_START.md         # 快速开始指南
│   └── homework_requirements.txt # 作业要求
├── config/                     # 配置文件（同步到虚拟机）
│   ├── hadoop/
│   ├── hive/
│   ├── spark/
│   ├── kafka/
│   └── redis/
├── springboot-userprofile/     # SpringBoot后端项目
│   ├── src/main/java/
│   ├── src/main/resources/
│   └── pom.xml
├── spark-etl/                  # Spark ETL与机器学习
│   ├── src/main/scala/
│   ├── src/main/java/
│   └── pom.xml
├── data/                       # 模拟数据
│   ├── user/                   # 用户基础数据
│   └── behavior/               # 用户行为日志
└── sql/                        # SQL脚本
    ├── mysql/                  # MySQL建表语句
    └── hive/                   # Hive数仓建表语句
```

## 双环境说明

### Windows 11（宿主机/本机）
- **用途**：代码开发、Git版本管理、文件编辑
- **开发内容**：
  - SpringBoot Java代码
  - Spark Scala/Java代码
  - 配置文件管理
  - 项目文档编写

### CentOS 7.9（虚拟机）
- **用途**：运行所有大数据组件
- **运行用户**：hadoop
- **安装目录**：/opt/bigdata/install/
- **软件包目录**：/opt/bigdata/software/

## 快速开始

### 1. 虚拟机环境部署

详细步骤请参考 [QUICK_START.md](docs/QUICK_START.md)

**简要步骤：**
```bash
# 1. 在nvwang用户下创建hadoop用户
sudo useradd hadoop
sudo passwd hadoop
sudo chown -R hadoop:hadoop /opt/bigdata

# 2. 切换到hadoop用户
su - hadoop

# 3. 上传并执行部署脚本
# 先在Windows端通过scp上传 scripts/deploy_all.sh 到虚拟机 /tmp 目录

# 4. 执行部署
cd /tmp
chmod +x deploy_all.sh
./deploy_all.sh

# 5. 使环境变量生效
source ~/.bashrc
```

### 2. 验证环境

```bash
# 检查Java进程
jps

# 验证HDFS
hdfs dfs -ls /

# 验证Hive
hive -e "show databases;"

# 验证Spark
spark-shell -e "sc.parallelize(1 to 10).count()"
```

### 3. Web UI访问

| 组件 | 地址 |
|------|------|
| HDFS NameNode | http://虚拟机IP:50070 |
| YARN ResourceManager | http://虚拟机IP:8088 |
| Elasticsearch | http://虚拟机IP:9200 |
| Kibana | http://虚拟机IP:5601 |
| XXL-Job Admin | http://虚拟机IP:8080/xxl-job-admin |

## 核心模块

### 1. 数据采集模块
- Kafka单节点数据生产与消费
- 模拟用户订单数据生成

### 2. 离线ETL与数仓模块
- Hive三层数仓（ODS、DWD、DWS）
- Spark SQL数据清洗与标签生成

### 3. SVM模型模块
- Spark MLlib用户消费能力预测
- 模型训练、评估与持久化

### 4. 结果存储模块
- MySQL存储用户画像标签
- Redis缓存热点用户数据

### 5. 服务接口模块
- SpringBoot RESTful API
- 用户标签查询、消费能力预测接口

### 6. 任务调度模块
- XXL-Job定时任务配置
- ETL任务、模型重训练调度

### 7. 日志监控模块
- ELK日志收集与可视化
- Kibana仪表盘配置

## 默认账号密码

| 组件 | 账号 | 密码 |
|------|------|------|
| MySQL root | root | root123 |
| MySQL hive | hive | hive123 |
| Redis | - | redis123 |
| XXL-Job Admin | admin | 123456 |

## 开发说明

### Windows端开发
1. 使用IDE（IDEA/Eclipse）开发SpringBoot和Spark代码
2. 使用Git进行版本管理
3. 使用PowerShell执行文件操作

### 虚拟机端运行
1. 将打包好的jar文件上传到虚拟机
2. 在虚拟机中执行 `java -jar` 或 `spark-submit`
3. 配置文件同步更新到虚拟机

## 注意事项

1. **用户切换**：所有大数据组件都在 `hadoop` 用户下运行，不要使用root
2. **防火墙**：开发环境已关闭防火墙，生产环境需要配置
3. **内存配置**：根据虚拟机内存调整各组件的JVM参数
4. **数据备份**：重要数据定期备份，格式化NameNode会丢失数据
5. **端口冲突**：如果端口被占用，修改对应组件配置文件

## 参考文档

- [虚拟机详细部署指南](docs/vm_deployment_guide.md)
- [快速开始指南](docs/QUICK_START.md)
- [作业要求](docs/homework_requirements.txt)
