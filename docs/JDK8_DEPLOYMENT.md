# JDK 8 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/jdk8

---

## 部署步骤

### 步骤1：解压JDK

```bash
cd /opt/bigdata/software

# 解压到services目录
tar -zxvf OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv jdk8u482-b08 jdk8
```

### 步骤2：配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# JDK8
export JAVA_HOME=/opt/bigdata/services/jdk8
export JRE_HOME=$JAVA_HOME/jre
export CLASSPATH=.:$JAVA_HOME/lib/dt.jar:$JAVA_HOME/lib/tools.jar:$JRE_HOME/lib
export PATH=$PATH:$JAVA_HOME/bin:$JRE_HOME/bin
```

生效配置：

```bash
source ~/.bashrc
```

### 步骤3：验证安装

```bash
java -version
# 应该显示 openjdk version "1.8.0_482"

javac -version
# 应该显示 javac 1.8.0_482

echo $JAVA_HOME
# 应该显示 /opt/bigdata/services/jdk8
```

---

## ✅ 检查清单

- [ ] JDK压缩包已解压到 `/opt/bigdata/services/jdk8`
- [ ] 环境变量已配置到 `~/.bashrc`
- [ ] `source ~/.bashrc` 已执行
- [ ] `java -version` 显示正确版本
- [ ] `javac -version` 显示正确版本
