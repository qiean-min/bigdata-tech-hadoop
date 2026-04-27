# 大数据环境部署 - 总览 & 踩坑指南

> **说明**：本文档汇总了所有组件的部署文档索引，以及通用经验总结。所有配置均采用 `vim` 手动编辑方式，不使用 scp 等文件传输工具。

---

## 📚 模块化部署文档索引

| 组件 | 文档链接 | 说明 |
|------|---------|------|
| JDK 8 | [JDK8_DEPLOYMENT.md](JDK8_DEPLOYMENT.md) | Java 运行环境，所有大数据组件的基础 |
| Hadoop 2.6.5 | [HADOOP_DEPLOYMENT.md](HADOOP_DEPLOYMENT.md) | HDFS 分布式存储 + YARN 资源调度 |
| MySQL 5.7 | [MYSQL_DEPLOYMENT.md](MYSQL_DEPLOYMENT.md) | Hive 元数据存储，含大量权限踩坑点 |
| Hive 1.1.1 | [HIVE_DEPLOYMENT.md](HIVE_DEPLOYMENT.md) | 数据仓库，含 jline 冲突、变量未解析等经典坑 |
| Spark 1.6.3 | [SPARK_DEPLOYMENT.md](SPARK_DEPLOYMENT.md) | 计算引擎，支持本地模式、Standalone模式、YARN模式 |
| Kafka 0.10.2.2 | [KAFKA_DEPLOYMENT.md](KAFKA_DEPLOYMENT.md) | 消息队列，含自带 ZooKeeper 配置 |
| Redis 6.2.14 | [REDIS_DEPLOYMENT.md](REDIS_DEPLOYMENT.md) | 热点数据缓存 |

---

## 🎯 通用经验总结

### 1. 权限问题是最大的坑

- **MySQL 必须用 `mysql:mysql` 所有者**
  - 数据目录、日志目录、安装目录都要 `chown -R mysql:mysql`
  - 建议用 root 身份执行 `mysqld --initialize`，100% 成功

- **所有大数据组件都用 `hadoop` 用户运行**
  - 不要用 root 启动 Hadoop、Hive、Redis 等

- **开发环境建议直接关闭 SELinux**
  ```bash
  sudo setenforce 0  # 临时关闭
  # 永久关闭：修改 /etc/selinux/config 中的 SELINUX=disabled
  ```

- **防火墙也要关闭**
  ```bash
  sudo systemctl stop firewalld
  sudo systemctl disable firewalld
  ```

### 2. 日志文件是救命稻草

- 所有服务出错，第一时间看日志
- **MySQL 特殊**：配置了 `log-error` 后，初始化的临时密码不会显示在屏幕上，要去日志里找
  ```bash
  sudo cat /opt/bigdata/logs/mysql/mysql-error.log | grep "A temporary password"
  ```

### 3. 网络访问三步走

1. 进程是否启动（`jps` / `ps`）
2. 端口是否监听（`netstat -tlnp`）
3. 防火墙是否关闭（`systemctl status firewalld`）

### 4. YARN Web UI 必须配置绑定 0.0.0.0

否则默认只绑定 127.0.0.1，外部无法访问：

```xml
<property>
    <name>yarn.resourcemanager.webapp.address</name>
    <value>0.0.0.0:8088</value>
</property>
```

### 5. VMware 网络访问问题

- **NAT 模式**：需要配置端口转发，或者直接改用桥接模式
- **桥接模式**（推荐）：虚拟机会获得独立 IP，宿主机可直接访问

---

## 📋 各组件部署顺序建议

1. **JDK 8** → 所有组件的基础
2. **Hadoop 2.6.5** → 分布式存储和计算框架
3. **MySQL 5.7** → Hive 元数据存储
4. **Hive 1.1.1** → 数据仓库（依赖 Hadoop + MySQL）
5. **Redis 6.2.14** → 缓存（可随时部署）

---

## 🚩 Hive 重点提醒（坑最多）

Hive 1.x + Hadoop 2.x 组合是出了名的坑多：

| 坑点 | 出现概率 | 解决方案位置 |
|------|---------|-------------|
| jline 版本冲突 | 100% | [HIVE_DEPLOYMENT.md > 坑点 2](HIVE_DEPLOYMENT.md#坑点-2jline-版本冲突---found-class-jlineterminal-but-interface-was-expected) |
| `${system:java.io.tmpdir}` 未解析 | 100% | [HIVE_DEPLOYMENT.md > 坑点 3](HIVE_DEPLOYMENT.md#坑点-3系统变量未解析---relative-path-in-absolute-uri) |
| MySQL hive@localhost 用户缺失 | 80% | [HIVE_DEPLOYMENT.md > 坑点 1](HIVE_DEPLOYMENT.md#坑点-1mysql-连接错误---access-denied-for-user-hivelocalhost) |

**建议**：部署 Hive 前先通读一遍 [HIVE_DEPLOYMENT.md](HIVE_DEPLOYMENT.md) 中的踩坑点部分。

---

## 💡 最佳实践

1. **先看文档后操作**：部署每个组件前，先看完对应文档的全部内容，特别是踩坑点部分
2. **步骤记录**：每完成一个步骤，在文档的检查清单上打勾，避免遗漏
3. **遇到错误先看日志**：不要乱猜，错误信息都在日志里
4. **环境变量生效**：修改 `~/.bashrc` 后，一定要执行 `source ~/.bashrc`
5. **配置文件修改后要重启服务**：很多人改了配置忘了重启

---

> **最后更新**：2026-04-23
> **环境**：CentOS 7.9，VMware Workstation，NAT/桥接模式
