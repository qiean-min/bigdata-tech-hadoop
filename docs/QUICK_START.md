# 快速开始指南

## 环境说明

### 双环境架构
- **Windows 11（宿主机/本机）**：用于代码开发（SpringBoot Java、Scala）、Git版本管理
- **CentOS 7.9（虚拟机）**：用于运行所有大数据组件（Hadoop、Hive、Spark等）

### 虚拟机信息
- IP：请查看虚拟机IP（执行 `ip addr`）
- 默认用户：nvwang（有sudo权限）
- 运行用户：hadoop（需创建）
- 软件包目录：/opt/bigdata/software/

---

## 第一步：虚拟机基础配置（在虚拟机中执行）

### 1.1 创建hadoop用户
```bash
# 在nvwang用户下执行
sudo useradd hadoop
sudo passwd hadoop
# 输入密码：hadoop123（建议）

# 配置sudo免密
sudo echo "hadoop ALL=(ALL) NOPASSWD:ALL" | sudo tee -a /etc/sudoers

# 修改目录权限
sudo chown -R hadoop:hadoop /opt/bigdata

# 切换到hadoop用户
su - hadoop
```

### 1.2 上传部署脚本到虚拟机
**在Windows PowerShell中执行（将脚本上传到虚拟机）：**
```powershell
# 假设虚拟机IP是 192.168.x.x，替换为实际IP
# 使用scp上传
scp d:\bigdata-project\bigdata-tech-hadoop\scripts\deploy_all.sh hadoop@192.168.x.x:/tmp/

# 或者先上传到nvwang用户，再移动
scp d:\bigdata-project\bigdata-tech-hadoop\scripts\deploy_all.sh nvwang@192.168.x.x:/tmp/
```

### 1.3 在虚拟机中执行部署
```bash
# 在hadoop用户下执行
cd /tmp
chmod +x deploy_all.sh
./deploy_all.sh

# 脚本执行完成后，使环境变量生效
source ~/.bashrc
```

**注意**：如果自动脚本执行失败，可以参考 `vm_deployment_guide.md` 手动分步部署。

---

## 第二步：验证各组件状态

```bash
# 在hadoop用户下执行
jps

# 应该看到以下进程（顺序可能不同）：
# - NameNode
# - DataNode
# - SecondaryNameNode
# - ResourceManager
# - NodeManager
# - QuorumPeerMain (Zookeeper)
# - Kafka
# - Elasticsearch
# - Redis-server
# - jar (XXL-Job)
```

### Web UI验证
| 组件 | 访问地址 | 默认账号/密码 |
|------|----------|---------------|
| HDFS | http://虚拟机IP:50070 | - |
| YARN | http://虚拟机IP:8088 | - |
| Elasticsearch | http://虚拟机IP:9200 | - |
| Kibana | http://虚拟机IP:5601 | - |
| XXL-Job Admin | http://虚拟机IP:8080/xxl-job-admin | admin/123456 |

---

## 第三步：Windows端项目开发

### SpringBoot项目结构
将在本机创建SpringBoot项目，开发完成后打包上传到虚拟机运行。

### 项目目录规划
```
bigdata-tech-hadoop/
├── scripts/                    # 部署脚本
│   └── deploy_all.sh
├── docs/                       # 文档
│   ├── vm_deployment_guide.md
│   └── QUICK_START.md
├── config/                     # 配置文件（同步到虚拟机）
│   ├── hadoop/
│   ├── hive/
│   ├── spark/
│   └── kafka/
├── springboot-userprofile/     # SpringBoot项目
│   ├── src/
│   └── pom.xml
├── spark-etl/                  # Spark ETL代码（Scala/Java）
│   ├── src/
│   └── pom.xml
└── data/                       # 模拟数据
```

---

## 常见问题

### 1. 虚拟机SSH连接失败
- 检查虚拟机网络设置（桥接模式/NAT模式）
- 确认sshd服务运行：`sudo systemctl status sshd`
- 确认防火墙已关闭：`sudo systemctl stop firewalld`

### 2. Hadoop进程启动失败
- 检查Java环境：`java -version`
- 检查日志：`$HADOOP_HOME/logs/`
- 重新格式化NameNode（注意会丢失数据）：`hdfs namenode -format`

### 3. MySQL初始化失败
- 确保卸载了mariadb：`sudo yum remove -y mariadb-libs`
- 检查数据目录权限：`ls -la /opt/bigdata/install/mysql-5.7/data`
- 查看错误日志：`/opt/bigdata/install/mysql-5.7/data/localhost.err`

### 4. Redis编译失败
- 确保安装了gcc：`sudo yum install -y gcc gcc-c++ make`
- CentOS7需要升级gcc：
  ```bash
  sudo yum install -y centos-release-scl
  sudo yum install -y devtoolset-9-gcc devtoolset-9-gcc-c++ devtoolset-9-binutils
  scl enable devtoolset-9 bash
  echo "source /opt/rh/devtoolset-9/enable" >> ~/.bashrc
  ```

### 5. Elasticsearch启动失败
- 确保不是用root用户启动
- 检查系统参数：`sudo sysctl -w vm.max_map_count=262144`
- 检查日志：`/opt/bigdata/install/elasticsearch-6.8.23/logs/`
