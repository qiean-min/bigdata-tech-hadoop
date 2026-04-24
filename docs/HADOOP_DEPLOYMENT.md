# Hadoop 2.6.5 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/hadoop
- 部署模式：伪分布式

---

## 前置依赖

- ✅ JDK 8 已安装并配置

---

## 部署步骤

### 步骤1：解压Hadoop

```bash
cd /opt/bigdata/software

tar -zxvf hadoop-2.6.5.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv hadoop-2.6.5 hadoop
```

### 步骤2：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Hadoop
export HADOOP_HOME=/opt/bigdata/services/hadoop
export HADOOP_CONF_DIR=$HADOOP_HOME/etc/hadoop
export PATH=$PATH:$HADOOP_HOME/bin:$HADOOP_HOME/sbin
```

生效：

```bash
source ~/.bashrc
```

### 步骤3：创建必要目录

```bash
mkdir -p /opt/bigdata/services/hadoop/data/namenode
mkdir -p /opt/bigdata/services/hadoop/data/datanode
mkdir -p /opt/bigdata/services/hadoop/tmp
```

### 步骤4：配置免密SSH

```bash
ssh-keygen -t rsa -P '' -f ~/.ssh/id_rsa
cat ~/.ssh/id_rsa.pub >> ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys

# 测试
ssh localhost
# 不需要密码即登录成功，然后 exit 退出
```

### 步骤5：修改配置文件

#### 5.1 hadoop-env.sh

```bash
vim $HADOOP_HOME/etc/hadoop/hadoop-env.sh
```

找到并修改：

```bash
export JAVA_HOME=/opt/bigdata/services/jdk8
```

#### 5.2 core-site.xml

```bash
vim $HADOOP_HOME/etc/hadoop/core-site.xml
```

在 `<configuration>` 内添加：

```xml
<property>
    <name>fs.defaultFS</name>
    <value>hdfs://localhost:9000</value>
</property>
<property>
    <name>hadoop.tmp.dir</name>
    <value>/opt/bigdata/services/hadoop/tmp</value>
</property>
```

#### 5.3 hdfs-site.xml

```bash
vim $HADOOP_HOME/etc/hadoop/hdfs-site.xml
```

添加：

```xml
<property>
    <name>dfs.replication</name>
    <value>1</value>
</property>
<property>
    <name>dfs.namenode.name.dir</name>
    <value>/opt/bigdata/services/hadoop/data/namenode</value>
</property>
<property>
    <name>dfs.datanode.data.dir</name>
    <value>/opt/bigdata/services/hadoop/data/datanode</value>
</property>
```

#### 5.4 mapred-site.xml

```bash
cp $HADOOP_HOME/etc/hadoop/mapred-site.xml.template $HADOOP_HOME/etc/hadoop/mapred-site.xml
vim $HADOOP_HOME/etc/hadoop/mapred-site.xml
```

添加：

```xml
<property>
    <name>mapreduce.framework.name</name>
    <value>yarn</value>
</property>
```

#### 5.5 yarn-site.xml

```bash
vim $HADOOP_HOME/etc/hadoop/yarn-site.xml
```

添加：

```xml
<property>
    <name>yarn.nodemanager.aux-services</name>
    <value>mapreduce_shuffle</value>
</property>
<property>
    <name>yarn.resourcemanager.hostname</name>
    <value>localhost</value>
</property>
<!-- 关键：绑定所有地址，否则YARN Web UI无法访问 -->
<property>
    <name>yarn.resourcemanager.webapp.address</name>
    <value>0.0.0.0:8088</value>
</property>
```

### 步骤6：格式化NameNode

```bash
hdfs namenode -format
```

看到 "successfully formatted" 表示成功。

### 步骤7：启动服务

```bash
start-dfs.sh
start-yarn.sh
```

### 步骤8：验证进程

```bash
jps
```

应该看到5个进程：
- NameNode
- DataNode
- SecondaryNameNode
- ResourceManager
- NodeManager

### 步骤9：验证HDFS功能

```bash
# 创建测试目录
hdfs dfs -mkdir -p /test

# 上传文件
echo "Hello Hadoop" > test.txt
hdfs dfs -put test.txt /test

# 查看文件
hdfs dfs -cat /test/test.txt
```

---

## ⚠️ Web UI 访问踩坑点

### 问题1：浏览器无法访问 http://虚拟机IP:50070

**原因**：防火墙未关闭

**解决方案**：

```bash
# 在 nvwang 用户下执行
sudo systemctl stop firewalld
sudo systemctl disable firewalld  # 永久关闭

# 验证防火墙状态
sudo systemctl status firewalld
# 应该显示 inactive (dead)
```

### 问题2：50070 能访问，但 8088 无法访问

**原因**：YARN 默认绑定 127.0.0.1，外部无法访问

**解决方案**：

在 `yarn-site.xml` 中添加：

```xml
<property>
    <name>yarn.resourcemanager.webapp.address</name>
    <value>0.0.0.0:8088</value>
</property>
```

然后重启 YARN：

```bash
stop-yarn.sh
start-yarn.sh
```

验证端口绑定：

```bash
netstat -tlnp | grep 8088
# 应该显示：0.0.0.0:8088 或 :::8088
# 而不是：127.0.0.1:8088
```

### 问题3：VMware NAT 模式下 Windows 主机无法访问

**解决方案 1：改用桥接模式（推荐，最简单）**

1. 关闭虚拟机
2. VMware → 虚拟机 → 设置 → 网络适配器
3. 选择 "桥接模式(B)"
4. 启动虚拟机，重新获取 IP
5. 用新 IP 访问

**解决方案 2：NAT 模式配置端口转发**

1. VMware → 编辑 → 虚拟网络编辑器
2. 选中 VMnet8（NAT模式）
3. 点击 "NAT设置(S)..."
4. 点击 "添加(A)..."
5. 添加端口转发规则：
   - 主机端口：50070，虚拟机 IP：xxx.xxx.xxx.xxx，虚拟机端口：50070
   - 主机端口：8088，虚拟机 IP：xxx.xxx.xxx.xxx，虚拟机端口：8088
6. 保存后，Windows 浏览器访问 `http://localhost:50070`

---

## ✅ 检查清单

- [ ] Hadoop 压缩包已解压到 `/opt/bigdata/services/hadoop`
- [ ] 环境变量已配置到 `~/.bashrc`
- [ ] 数据目录和 tmp 目录已创建
- [ ] SSH 免密登录配置成功
- [ ] 5 个配置文件已正确修改
- [ ] NameNode 格式化成功
- [ ] `start-dfs.sh` 启动成功（3个进程）
- [ ] `start-yarn.sh` 启动成功（2个进程）
- [ ] `jps` 显示所有 5 个 Hadoop 相关进程
- [ ] HDFS 文件操作正常
- [ ] HDFS Web UI（50070）可访问
- [ ] YARN Web UI（8088）可访问
