# MySQL 配置文件说明

## 配置文件

| 文件名 | 说明 |
|--------|------|
| my.cnf | MySQL主配置文件 |

## 部署到虚拟机

将 `my.cnf` 上传到虚拟机的 `/etc/` 目录（需要root权限）：

```bash
# 先上传到hadoop用户目录
scp d:\bigdata-project\bigdata-tech-hadoop\config\mysql\my.cnf hadoop@192.168.242.129:/tmp/

# 在虚拟机中移动到/etc目录（需要sudo）
sudo cp /tmp/my.cnf /etc/my.cnf
sudo chown root:root /etc/my.cnf
```

---

## MySQL初始化SQL

### 修改root密码
```sql
ALTER USER 'root'@'localhost' IDENTIFIED BY 'root123';
CREATE USER 'root'@'%' IDENTIFIED BY 'root123';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%' WITH GRANT OPTION;
FLUSH PRIVILEGES;
```

### 创建Hive元数据库
```sql
CREATE DATABASE hive DEFAULT CHARSET utf8mb4;
CREATE USER 'hive'@'%' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'%';
FLUSH PRIVILEGES;
```

---

## 目录结构

```
/opt/bigdata/services/mysql/
├── bin/         # 命令行工具
├── data/        # 数据目录（需要创建）
└── support-files/  # 启动脚本

/opt/bigdata/logs/mysql/
└── mysql-error.log  # 错误日志
```
