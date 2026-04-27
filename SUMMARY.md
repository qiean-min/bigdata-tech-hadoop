# 大数据用户画像系统 - 文档导航

## 📚 文档总览

本项目包含6个核心文档，从项目介绍到具体部署，形成完整的文档体系。

---

## 📑 文档导航

### 1. 项目首页

**[README.md](README.md)** - 项目总览

包含内容：
- 项目概述与目标
- 完整技术栈说明
- 项目目录结构
- 双环境架构说明（Windows+CentOS）
- 快速开始步骤
- 核心模块介绍
- 默认账号密码
- 开发说明与注意事项

> **作用**：新人入门第一站，了解项目全貌。

---

### 2. 模块化部署 & 踩坑指南（核心文档）

**[docs/DEPLOYMENT_TROUBLESHOOTING.md](docs/DEPLOYMENT_TROUBLESHOOTING.md)** - 大数据环境部署总览 & 踩坑指南

这是部署文档的核心入口，包含：
- 📚 所有模块化部署文档索引
- 🎯 通用经验总结（权限问题、日志、网络排查等）
- 📋 各组件部署顺序建议
- 🚩 Hive重点坑提醒（jline冲突、变量未解析等）
- 💡 最佳实践建议

> **作用**：所有部署文档的总入口，先看这里获得全局认知。

---

### 3. 各组件独立部署文档（模块化）

| 组件 | 文档 | 说明 |
|------|------|------|
| **JDK 8** | [docs/JDK8_DEPLOYMENT.md](docs/JDK8_DEPLOYMENT.md) | Java运行环境，所有组件的基础 |
| **Hadoop 2.6.5** | [docs/HADOOP_DEPLOYMENT.md](docs/HADOOP_DEPLOYMENT.md) | HDFS分布式存储 + YARN资源调度，含Web UI踩坑点 |
| **MySQL 5.7** | [docs/MYSQL_DEPLOYMENT.md](docs/MYSQL_DEPLOYMENT.md) | Hive元数据存储，详细记录初始化权限问题、SELinux坑、密码重置方法等 |
| **Hive 1.1.1** | [docs/HIVE_DEPLOYMENT.md](docs/HIVE_DEPLOYMENT.md) | 数据仓库，**重点推荐**，详细记录了jline版本冲突、系统变量未解析、MySQL hive@localhost用户缺失等全部踩坑点和解决方案 |
| **Spark 1.6.3** | [docs/SPARK_DEPLOYMENT.md](docs/SPARK_DEPLOYMENT.md) | 计算引擎，支持本地模式、Standalone模式、YARN模式，附WordCount测试 |
| **Kafka 0.10.2.2** | [docs/KAFKA_DEPLOYMENT.md](docs/KAFKA_DEPLOYMENT.md) | 消息队列，含自带 ZooKeeper 配置，生产消费测试 |
| **Redis 6.2.14** | [docs/REDIS_DEPLOYMENT.md](docs/REDIS_DEPLOYMENT.md) | 热点数据缓存，CentOS7 gcc 4.8.5编译说明 |
| **Elasticsearch & Kibana 6.8.23** | [docs/ELK_DEPLOYMENT.md](docs/ELK_DEPLOYMENT.md) | 全文检索与日志可视化 |

> **作用**：每个组件独立成档，部署哪个就看哪个，方便查阅。

---

### 4. 部署总览（旧版，保留参考）

**[docs/deployment_overview.md](docs/deployment_overview.md)** - 环境部署架构总览

包含目录结构说明、部署路径对应表、通用解压命令等。

---

### 5. 快速开始（旧版，保留参考）

**[docs/QUICK_START.md](docs/QUICK_START.md)** - 快速开始指南

---

### 6. 完整部署指南（旧版，保留参考）

**[docs/vm_deployment_guide.md](docs/vm_deployment_guide.md)** - 虚拟机环境完整部署指南（旧版汇总）

---

### 7. 下载链接

**[docs/download_links.md](docs/download_links.md)** - 所有软件包下载链接：
  - JDK8（清华镜像）
  - MySQL 5.7（华为云镜像）
  - Redis 6.2.14（官方）
  - Hadoop 2.6.5（Apache归档）
  - Hive 1.1.1（Apache归档）
  - Spark 1.6.3（Apache归档）
  - Kafka 0.10.2.2（Apache归档）
  - Elasticsearch 6.8.23（官方）
  - Kibana 6.8.23（官方）
- 编译依赖验证命令

> **作用**：软件包下载，统一来源，避免版本不一致。

---

## 🗂 文档使用建议

### 按阶段选择文档

| 阶段 | 推荐文档 |
|------|----------|
| 了解项目 | README.md |
| 了解架构 | deployment_overview.md |
| 下载软件包 | download_links.md |
| 快速部署 | QUICK_START.md |
| 详细部署 | vm_deployment_guide.md |
| Redis问题 | redis_deployment_guide.md |

### 推荐阅读顺序

```
1. README.md（了解项目）
   ↓
2. deployment_overview.md（了解目录架构）
   ↓
3. download_links.md（下载所需软件包）
   ↓
4. QUICK_START.md（快速开始部署）
   ↓
5. vm_deployment_guide.md（详细部署步骤参考）
   ↓
6. redis_deployment_guide.md（Redis专项，如需要）
```

---

## 📋 部署检查清单

### 前置检查
- [ ] 虚拟机CentOS 7.9正常运行
- [ ] nvwang用户有sudo权限
- [ ] 9个软件包已下载到 `/opt/bigdata/software/`
- [ ] 已创建hadoop用户并配置权限

### 部署进度
- [ ] JDK8 安装配置完成
- [ ] Hadoop 伪分布式部署完成
- [ ] MySQL 5.7 安装配置完成
- [ ] Hive 1.1.1 部署完成
- [ ] Spark 1.6.3 部署完成
- [ ] Kafka 部署完成
- [ ] Redis 6.2.14 编译部署完成
- [ ] Elasticsearch 部署完成
- [ ] Kibana 部署完成
- [ ] XXL-Job 部署完成

### 验证检查
- [ ] `jps` 命令显示所有预期进程
- [ ] HDFS Web UI (50070) 可访问
- [ ] YARN Web UI (8088) 可访问
- [ ] Redis `ping` 返回 PONG
- [ ] Elasticsearch 9200端口正常返回
- [ ] Kibana 5601端口可访问
- [ ] XXL-Job Admin 8080端口可登录

---

## 🔗 相关链接

- [作业要求](docs/homework_requirements.txt) - 课程作业具体要求
- [部署脚本目录](scripts/) - 一键部署脚本、启动停止脚本
- [SQL脚本目录](sql/) - MySQL、Hive建表语句
- [配置文件目录](config/) - 各组件配置文件模板

---

## 💡 提示

1. **文档版本**：所有文档基于当前项目目录结构，如有目录变更请同步更新文档
2. **问题排查**：优先查看对应组件的详细文档，再查看logs目录下的日志文件
3. **用户权限**：所有大数据组件必须在 `hadoop` 用户下运行，禁止使用root
4. **数据备份**：重要配置和数据定期备份，格式化NameNode前务必确认
