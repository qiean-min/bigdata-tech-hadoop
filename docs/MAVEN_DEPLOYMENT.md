# Maven 3.6.3 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- Maven 安装目录：/opt/bigdata/services/maven
- 本地仓库目录：/opt/bigdata/data/maven-repo
- 版本：3.6.3

---

## 前置依赖环境

- ✅ JDK 8 已安装并配置
- ✅ hadoop 用户可用

---

## 第一部分：Maven 3.6.3 部署

### 步骤1：下载 Maven 3.6.3

```bash
cd /opt/bigdata/software

# 下载 Maven 3.6.3
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/maven/maven-3/3.6.3/binaries/apache-maven-3.6.3-bin.tar.gz
```

### 步骤2：解压 Maven

```bash
cd /opt/bigdata/software

# 解压
tar -zxvf apache-maven-3.6.3-bin.tar.gz

# 移动到安装目录并重命名
mv apache-maven-3.6.3 /opt/bigdata/services/maven
```

### 步骤3：创建本地仓库目录

```bash
mkdir -p /opt/bigdata/data/maven-repo
```

### 步骤4：配置 settings.xml（配置国内镜像源）

```bash
cd /opt/bigdata/services/maven/conf

# 备份原配置文件
cp settings.xml settings.xml.bak

# 编辑配置文件
cat > settings.xml << 'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0
                              http://maven.apache.org/xsd/settings-1.0.0.xsd">

  <!-- 本地仓库路径 -->
  <localRepository>/opt/bigdata/data/maven-repo</localRepository>

  <pluginGroups>
  </pluginGroups>

  <proxies>
  </proxies>

  <servers>
  </servers>

  <mirrors>
    <!-- 阿里云镜像（主镜像） -->
    <mirror>
      <id>aliyun-public</id>
      <mirrorOf>*</mirrorOf>
      <name>Aliyun Public Repository</name>
      <url>https://maven.aliyun.com/repository/public</url>
    </mirror>
    
    <!-- 阿里云中央仓库（备用） -->
    <mirror>
      <id>aliyun-central</id>
      <mirrorOf>central</mirrorOf>
      <name>Aliyun Central Repository</name>
      <url>https://maven.aliyun.com/repository/central</url>
    </mirror>
    
    <!-- 华为云镜像（备用） -->
    <mirror>
      <id>huaweicloud</id>
      <mirrorOf>*</mirrorOf>
      <name>Huawei Cloud Repository</name>
      <url>https://mirrors.huaweicloud.com/repository/maven/</url>
    </mirror>
  </mirrors>

  <profiles>
    <profile>
      <id>aliyun</id>
      <repositories>
        <repository>
          <id>aliyun</id>
          <name>Aliyun Public Repository</name>
          <url>https://maven.aliyun.com/repository/public</url>
          <releases>
            <enabled>true</enabled>
          </releases>
          <snapshots>
            <enabled>true</enabled>
            <updatePolicy>always</updatePolicy>
          </snapshots>
        </repository>
        
        <repository>
          <id>aliyun-spring</id>
          <name>Aliyun Spring Repository</name>
          <url>https://maven.aliyun.com/repository/spring</url>
          <releases>
            <enabled>true</enabled>
          </releases>
          <snapshots>
            <enabled>true</enabled>
            <updatePolicy>always</updatePolicy>
          </snapshots>
        </repository>
      </repositories>
      
      <pluginRepositories>
        <pluginRepository>
          <id>aliyun-plugin</id>
          <name>Aliyun Plugin Repository</name>
          <url>https://maven.aliyun.com/repository/public</url>
          <releases>
            <enabled>true</enabled>
          </releases>
          <snapshots>
            <enabled>true</enabled>
            <updatePolicy>always</updatePolicy>
          </snapshots>
        </pluginRepository>
      </pluginRepositories>
    </profile>
  </profiles>

  <!-- 激活阿里云配置 -->
  <activeProfiles>
    <activeProfile>aliyun</activeProfile>
  </activeProfiles>

</settings>
EOF
```

### 步骤5：配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# Maven
export MAVEN_HOME=/opt/bigdata/services/maven
export PATH=$PATH:$MAVEN_HOME/bin
```

生效配置：

```bash
source ~/.bashrc
```

### 步骤6：验证 Maven 安装

```bash
# 查看 Maven 版本
mvn -version

# 预期输出：
# Apache Maven 3.6.3 (...)
# Maven home: /opt/bigdata/services/maven
# Java version: 1.8.0_xxx, vendor: ...
# Default locale: ...
# OS name: ..., version: ..., arch: ...
```

### 步骤7：测试 Maven（下载依赖测试）

```bash
# 创建测试目录
mkdir -p /tmp/maven-test
cd /tmp/maven-test

# 创建简单的 pom.xml
cat > pom.xml << 'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
                             http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.bigdata.test</groupId>
    <artifactId>maven-test</artifactId>
    <version>1.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.source>8</maven.compiler.source>
        <maven.compiler.target>8</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>junit</groupId>
            <artifactId>junit</artifactId>
            <version>4.13.2</version>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
EOF

# 执行 Maven 编译测试（会下载依赖）
mvn clean compile

# 如果成功，会看到 BUILD SUCCESS
```

### 步骤8：验证本地仓库

```bash
# 查看本地仓库目录
ls -la /opt/bigdata/data/maven-repo

# 应该能看到下载的依赖目录
```

---

## 第二部分：Maven 常用命令

### 常用命令

```bash
# 编译项目
mvn compile

# 清理编译结果
mvn clean

# 编译并打包（不运行测试）
mvn clean package -DskipTests

# 编译并打包（跳过测试）
mvn clean install -DskipTests

# 运行测试
mvn test

# 查看项目依赖树
mvn dependency:tree

# 查看 Maven 有效配置
mvn help:effective-settings

# 查看 Maven 有效 POM
mvn help:effective-pom

# 清理本地仓库中的缓存（重新下载依赖）
mvn dependency:purge-local-repository
```

### 跳过测试的几种方式

```bash
# 方式1：跳过测试执行，但不跳过测试编译
mvn package -DskipTests

# 方式2：跳过测试编译和执行（更快）
mvn package -Dmaven.test.skip=true

# 方式3：跳过某个测试类
mvn test -Dtest=!TestClassName

# 方式4：只运行某个测试类
mvn test -Dtest=TestClassName
```

---

## 第三部分：优化配置（可选）

### 1. 配置 JVM 参数（提升编译速度）

```bash
vim ~/.bashrc
```

添加：

```bash
# Maven JVM 参数
export MAVEN_OPTS="-Xms512m -Xmx1024m -XX:MetaspaceSize=256m -XX:MaxMetaspaceSize=512m"
```

生效：

```bash
source ~/.bashrc
```

### 2. 启用并行构建（多模块项目）

```bash
# 并行构建（4个线程）
mvn clean package -DskipTests -T 4

# 根据 CPU 核心数自动决定线程数
mvn clean package -DskipTests -T 1C
```

### 3. 离线模式（已下载依赖后使用）

```bash
# 离线模式（不从网络下载依赖）
mvn clean package -DskipTests -o
```

---

## ⚠️ 常见问题

### 问题1：下载依赖速度慢或失败

**原因**：网络问题或镜像源配置不正确

**解决方案**：
```bash
# 1. 检查网络连通性
ping maven.aliyun.com

# 2. 检查 settings.xml 配置是否正确
cat /opt/bigdata/services/maven/conf/settings.xml

# 3. 清理本地仓库缓存，重新下载
mvn dependency:purge-local-repository -DmanualInclude=groupId:artifactId

# 4. 如果还不行，尝试更换镜像源
# 编辑 settings.xml，注释掉阿里云，启用华为云镜像
```

### 问题2：Maven 命令找不到

**原因**：环境变量未配置或未生效

**解决方案**：
```bash
# 1. 检查环境变量
echo $MAVEN_HOME
echo $PATH

# 2. 重新生效
source ~/.bashrc

# 3. 检查 Maven 是否在 PATH 中
which mvn
```

### 问题3：编译时内存溢出

**原因**：Maven JVM 内存配置不足

**解决方案**：
```bash
# 1. 增加 MAVEN_OPTS 内存配置
export MAVEN_OPTS="-Xms1024m -Xmx2048m -XX:MetaspaceSize=512m -XX:MaxMetaspaceSize=1024m"

# 2. 如果还不行，增加到更大值
export MAVEN_OPTS="-Xms2048m -Xmx4096m -XX:MetaspaceSize=512m -XX:MaxMetaspaceSize=1024m"

# 3. 永久生效（添加到 ~/.bashrc）
echo 'export MAVEN_OPTS="-Xms1024m -Xmx2048m"' >> ~/.bashrc
source ~/.bashrc
```

### 问题4：权限问题

**原因**：目录权限不正确

**解决方案**：
```bash
# 1. 确保所有目录都是 hadoop 用户
sudo chown -R hadoop:hadoop /opt/bigdata/services/maven
sudo chown -R hadoop:hadoop /opt/bigdata/data/maven-repo

# 2. 如果使用 root 下载过，需要修改权限
sudo chown -R hadoop:hadoop /opt/bigdata/software/apache-maven-3.6.3-bin.tar.gz
```

---

## 🛑 清理与卸载

### 清理本地仓库

```bash
# 清理本地仓库（谨慎使用）
rm -rf /opt/bigdata/data/maven-repo/*

# 或者只清理特定目录
rm -rf /opt/bigdata/data/maven-repo/org/apache
```

### 重新部署 Maven

```bash
# 1. 停止所有 Maven 进程
pkill -f mvn

# 2. 备份旧配置
mv /opt/bigdata/services/maven /opt/bigdata/services/maven.backup
mv /opt/bigdata/data/maven-repo /opt/bigdata/data/maven-repo.backup

# 3. 重新解压配置
cd /opt/bigdata/software
tar -zxvf apache-maven-3.6.3-bin.tar.gz
mv apache-maven-3.6.3 /opt/bigdata/services/maven
mkdir -p /opt/bigdata/data/maven-repo

# 4. 重新配置 settings.xml（参考步骤4）

# 5. 验证
mvn -version
```

---

## ✅ 部署检查清单

- [ ] Maven 3.6.3 已下载
- [ ] Maven 已解压到 /opt/bigdata/services/maven
- [ ] 本地仓库目录 /opt/bigdata/data/maven-repo 已创建
- [ ] settings.xml 已配置（阿里云镜像源）
- [ ] 环境变量已配置并生效
- [ ] `mvn -version` 输出正确的版本信息
- [ ] `mvn clean compile` 测试成功（能从阿里云下载依赖）
- [ ] 本地仓库中有下载的依赖文件

---

## 📝 项目应用

Maven 在本项目中主要用于：

1. **XXL-Job 源码编译** - 编译 XXL-Job Admin 源码
2. **SpringBoot 项目构建** - 打包用户画像服务项目
3. **依赖管理** - 统一管理所有项目依赖（Spring Boot 2.7.x、Spark、Kafka 等）

---

## 📚 参考资料

- Maven 官方文档：https://maven.apache.org/guides/
- 阿里云 Maven 仓库：https://maven.aliyun.com/
- Maven 3.6.3 官方下载：https://archive.apache.org/dist/maven/maven-3/3.6.3/

---

> **最后更新**：2026-04-24
> **环境**：CentOS 7.9, Maven 3.6.3, JDK 8, hadoop 用户
