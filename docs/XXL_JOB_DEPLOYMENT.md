# XXL-Job 2.3.1 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- XXL-Job Admin 安装目录：/opt/bigdata/services/xxl-job
- XXL-Job 日志目录：/opt/bigdata/logs/xxl-job
- 版本：2.3.1
- 默认端口：8080
- 默认账号：admin / 123456

---

## 前置依赖环境

- ✅ JDK 8 已安装并配置
- ✅ MySQL 5.7 已安装并运行
- ✅ Maven 3.6.3 已安装并配置（参考 MAVEN_DEPLOYMENT.md）
- ✅ hadoop 用户可用

---

## 第一部分：XXL-Job 2.3.1 部署

### 步骤1：下载 XXL-Job 源码包

```bash
cd /opt/bigdata/software

# 下载 XXL-Job 源码包
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://github.com/xuxueli/xxl-job/archive/refs/tags/2.3.1.tar.gz -O xxl-job-2.3.1.tar.gz
```

### 步骤2：解压源码包

```bash
cd /opt/bigdata/software

# 解压源码包
tar -zxvf xxl-job-2.3.1.tar.gz

# 进入源码目录
cd xxl-job
```

### 步骤3：准备 MySQL 数据库

XXL-Job 需要 MySQL 数据库存储调度信息。

#### 3.1 创建数据库

```bash
# 登录 MySQL
mysql -u root -p
# 输入密码：root123
```

在 MySQL 中执行：

```sql
-- 创建数据库
CREATE DATABASE xxl_job DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 创建用户并授权
CREATE USER 'xxl_job'@'%' IDENTIFIED BY 'xxl_job123';
GRANT ALL PRIVILEGES ON xxl_job.* TO 'xxl_job'@'%';
FLUSH PRIVILEGES;

-- 退出
EXIT;
```

#### 3.2 导入初始化 SQL 脚本

从源码中获取并导入初始化脚本：

```bash
# 导入初始化脚本（源码中已包含）
mysql -u root -p xxl_job < /opt/bigdata/software/xxl-job/doc/db/tables_xxl_job.sql
# 输入密码：root123
```

验证导入：

```bash
mysql -u root -p -e "USE xxl_job; SHOW TABLES;"
# 应该看到 xxl_job_info, xxl_job_log, xxl_job_user 等表
```

### 步骤4：修改源码配置文件

在编译之前，修改数据库配置和日志配置：

#### 4.1 修改 application.properties（数据库配置）

```bash
cd /opt/bigdata/software/xxl-job/xxl-job-admin/src/main/resources

# 备份原配置文件
cp application.properties application.properties.bak

# 修改配置文件
cat > application.properties << 'EOF'
### web
server.port=8080
server.servlet.context-path=/xxl-job-admin

### resources
spring.mvc.servlet.load-on-startup=0
spring.mvc.static-path-pattern=/static/**
spring.resources.static-locations=classpath:/static/

### freemarker
spring.freemarker.templateLoaderPath=classpath:/templates/
spring.freemarker.suffix=.ftl
spring.freemarker.charset=UTF-8
spring.freemarker.request-context-attribute=request
spring.freemarker.settings.number_format=0.##########

### mybatis
mybatis.mapper-locations=classpath:/mybatis-mapper/*Mapper.xml
#mybatis.type-aliases-package=com.xuxueli.xxl.job.admin.core.model

### datasource
spring.datasource.url=jdbc:mysql://localhost:3306/xxl_job?useUnicode=true&characterEncoding=UTF-8&autoReconnect=true&serverTimezone=Asia/Shanghai
spring.datasource.username=xxl_job
spring.datasource.password=xxl_job123
spring.datasource.driver-class-name=com.mysql.jdbc.Driver

### xxl-job, email
spring.mail.host=smtp.qq.com
spring.mail.port=25
spring.mail.username=xxx@qq.com
spring.mail.password=xxx
spring.mail.from=xxx@qq.com
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

### xxl-job, access token
xxl.job.accessToken=

### xxl-job, i18n
xxl.job.i18n=zh_CN

### xxl-job, triggerpool max size
xxl.job.triggerpool.fast.max=200
xxl.job.triggerpool.slow.max=100

### xxl-job, log retention days
xxl.job.logretentiondays=30
EOF
```

#### 4.2 修改 logback.xml（日志路径配置）

```bash
cd /opt/bigdata/software/xxl-job/xxl-job-admin/src/main/resources

# 备份原配置文件
cp logback.xml logback.xml.bak

# 修改日志路径配置
cat > logback.xml << 'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<configuration debug="false" scan="true" scanPeriod="1 seconds">

    <contextName>logback</contextName>
    <property name="log.path" value="/opt/bigdata/logs/xxl-job"/>

    <appender name="console" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} %contextName [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <appender name="file" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${log.path}/xxl-job-admin.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>${log.path}/xxl-job-admin.log.%d{yyyy-MM-dd}</fileNamePattern>
        </rollingPolicy>
        <encoder>
            <pattern>%date %level [%thread] %logger{36} [%file : %line] %msg%n</pattern>
        </encoder>
    </appender>

    <root level="info">
        <appender-ref ref="console"/>
        <appender-ref ref="file"/>
    </root>

</configuration>
EOF
```

### 步骤5：编译源码

```bash
cd /opt/bigdata/software/xxl-job

# 使用 Maven 编译打包（跳过测试）
mvn clean package -DskipTests
```

编译成功后，xxl-job-admin 的 jar 包位于：
`/opt/bigdata/software/xxl-job/xxl-job-admin/target/xxl-job-admin-2.3.1.jar`

### 步骤6：创建目录结构并部署

```bash
# 创建 XXL-Job 安装目录
mkdir -p /opt/bigdata/services/xxl-job

# 创建日志目录
mkdir -p /opt/bigdata/logs/xxl-job

# 复制编译好的 jar 包到安装目录
cp /opt/bigdata/software/xxl-job/xxl-job-admin/target/xxl-job-admin-2.3.1.jar /opt/bigdata/services/xxl-job/
```

### 步骤7：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# XXL-Job
export XXL_JOB_HOME=/opt/bigdata/services/xxl-job
export PATH=$PATH:$XXL_JOB_HOME
```

生效：

```bash
source ~/.bashrc
```

### 步骤8：启动 XXL-Job Admin

#### 方式一：前台启动（测试用）

```bash
cd /opt/bigdata/services/xxl-job

# 前台启动
java -jar xxl-job-admin-2.3.1.jar
```

如果能正常启动不报错，按 Ctrl+C 停止，再用后台方式启动。

#### 方式二：后台启动（推荐）

```bash
cd /opt/bigdata/services/xxl-job

nohup java -jar xxl-job-admin-2.3.1.jar > /opt/bigdata/logs/xxl-job/xxl-job-admin.log 2>&1 &
```

### 步骤9：验证 XXL-Job 启动

#### 9.1 检查进程

```bash
ps -ef | grep xxl-job-admin
# 应该看到 java 进程在运行
```

#### 9.2 检查端口

```bash
netstat -tlnp | grep 8080
# 应该看到 0.0.0.0:8080 处于 LISTEN 状态
```

#### 9.3 查看启动日志

```bash
tail -f /opt/bigdata/logs/xxl-job/xxl-job-admin.log
```

看到类似以下日志表示启动成功：

```
Started XxlJobAdminApplication in x.xxx seconds
```

#### 9.4 浏览器访问

在 Windows 浏览器访问：`http://虚拟机IP:8080/xxl-job-admin`

使用默认账号登录：
- 账号：admin
- 密码：123456

---

## 第二部分：XXL-Job 配置与使用

### 1. 登录 XXL-Job Admin

访问 `http://虚拟机IP:8080/xxl-job-admin`，使用 admin/123456 登录。

### 2. 配置执行器

#### 2.1 查看默认执行器

登录后，点击左侧菜单 "执行器管理"，可以看到默认的执行器：
- AppName: xxl-job-executor-sample
- 名称: 示例执行器

#### 2.2 创建项目执行器

我们需要为用户画像项目创建一个执行器：

点击 "新增" 按钮，填写：
- AppName: userprofile-executor
- 名称: 用户画像执行器
- 注册方式: 自动注册
- 机器地址: （留空，自动注册）

点击 "保存"。

### 3. 配置任务

#### 3.1 创建定时任务

点击左侧菜单 "任务管理"，点击 "新增" 按钮：

**任务1：每日用户标签更新ETL任务**
- 执行器: 用户画像执行器
- 任务描述: 每日用户标签更新ETL任务
- Cron: 0 0 2 * * ? （每天凌晨2点执行）
- 运行模式: BEAN
- JobHandler: userProfileEtlHandler
- 任务参数: （留空）
- 路由策略: 第一个
- 阻塞处理策略: 单机串行
- 失败重试次数: 3
- 任务超时时间: 3600
- 负责人: admin
- 报警邮件: （可选）

点击 "保存"。

#### 3.2 执行任务

创建任务后，可以点击 "执行一次" 按钮手动测试任务。

---

## 第三部分：SpringBoot 执行器集成（项目端）

### 1. 添加依赖

在项目的 `pom.xml` 中添加 XXL-Job 依赖：

```xml
<dependency>
    <groupId>com.xuxueli</groupId>
    <artifactId>xxl-job-core</artifactId>
    <version>2.3.1</version>
</dependency>
```

### 2. 配置 application.properties

```properties
# XXL-Job 配置
xxl.job.admin.addresses=http://localhost:8080/xxl-job-admin
xxl.job.accessToken=
xxl.job.executor.appname=userprofile-executor
xxl.job.executor.address=
xxl.job.executor.ip=
xxl.job.executor.port=9999
xxl.job.executor.logpath=/opt/bigdata/logs/xxl-job/executor
xxl.job.executor.logretentiondays=30
```

### 3. 创建配置类

```java
@Configuration
public class XxlJobConfig {

    @Value("${xxl.job.admin.addresses}")
    private String adminAddresses;

    @Value("${xxl.job.accessToken}")
    private String accessToken;

    @Value("${xxl.job.executor.appname}")
    private String appname;

    @Value("${xxl.job.executor.address}")
    private String address;

    @Value("${xxl.job.executor.ip}")
    private String ip;

    @Value("${xxl.job.executor.port}")
    private int port;

    @Value("${xxl.job.executor.logpath}")
    private String logPath;

    @Value("${xxl.job.executor.logretentiondays}")
    private int logRetentionDays;

    @Bean
    public XxlJobSpringExecutor xxlJobExecutor() {
        XxlJobSpringExecutor xxlJobSpringExecutor = new XxlJobSpringExecutor();
        xxlJobSpringExecutor.setAdminAddresses(adminAddresses);
        xxlJobSpringExecutor.setAppname(appname);
        xxlJobSpringExecutor.setAddress(address);
        xxlJobSpringExecutor.setIp(ip);
        xxlJobSpringExecutor.setPort(port);
        xxlJobSpringExecutor.setAccessToken(accessToken);
        xxlJobSpringExecutor.setLogPath(logPath);
        xxlJobSpringExecutor.setLogRetentionDays(logRetentionDays);
        return xxlJobSpringExecutor;
    }
}
```

### 4. 创建任务 Handler

```java
@Component
public class UserProfileJobHandler {

    @XxlJob("userProfileEtlHandler")
    public void userProfileEtlHandler() throws Exception {
        XxlJobHelper.log("XXL-Job, 用户标签更新ETL任务开始执行...");

        try {
            // 1. 调用 Spark ETL 任务
            // 示例：执行 spark-submit 命令
            String sparkSubmitCmd = "spark-submit " +
                "--class com.bigdata.etl.UserProfileEtl " +
                "--master local[2] " +
                "/opt/bigdata/jars/userprofile-etl.jar";

            Process process = Runtime.getRuntime().exec(sparkSubmitCmd);
            
            // 读取输出
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                XxlJobHelper.log(line);
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                XxlJobHelper.log("用户标签更新ETL任务执行成功");
            } else {
                XxlJobHelper.log("用户标签更新ETL任务执行失败，退出码：" + exitCode);
                XxlJobHelper.handleFail("任务执行失败");
            }

        } catch (Exception e) {
            XxlJobHelper.log("用户标签更新ETL任务执行异常：" + e.getMessage(), e);
            XxlJobHelper.handleFail("任务执行异常");
        }
    }

    @XxlJob("modelRetrainHandler")
    public void modelRetrainHandler() throws Exception {
        XxlJobHelper.log("XXL-Job, 模型重训练任务开始执行...");
        
        // 模型重训练逻辑
        // ...
        
        XxlJobHelper.log("模型重训练任务执行完成");
    }
}
```

### 5. 启动 SpringBoot 执行器

```bash
# 打包 SpringBoot 项目
mvn clean package -DskipTests

# 上传 jar 包到虚拟机
scp target/userprofile-service.jar hadoop@虚拟机IP:/opt/bigdata/jars/

# 在虚拟机启动执行器
cd /opt/bigdata/jars
nohup java -jar userprofile-service.jar > /opt/bigdata/logs/xxl-job/executor.log 2>&1 &
```

启动后，回到 XXL-Job Admin 页面，在 "执行器管理" 中可以看到执行器已自动注册。

---

## ⚠️ XXL-Job 常见问题

### 问题1：Maven 编译失败

**原因**：Maven 未安装或网络问题导致依赖下载失败

**解决方案**：

```bash
# 1. 检查 Maven 是否安装
mvn -version

# 2. 如果未安装或版本不对，请参考 MAVEN_DEPLOYMENT.md 部署 Maven 3.6.3

# 3. 确认 Maven 镜像配置正确（已在 MAVEN_DEPLOYMENT.md 中配置）
# 如果需要重新配置，请参考 MAVEN_DEPLOYMENT.md
```

### 问题2：启动报错 Could not resolve placeholder 'spring.mail.from'

**原因**：缺少 spring.mail.from 邮件配置项

**解决方案**：

```bash
# 在 application.properties 中添加 spring.mail.from 配置
# 已在步骤 4.1 中说明，添加配置后重新编译部署
```

### 问题3：启动报错找不到日志目录 /data/applogs/xxl-job/

**原因**：源码默认日志路径是 /data/applogs/xxl-job/，这个目录不存在

**解决方案**：

```bash
# 方案1（推荐）：修改源码 logback.xml 配置（已在步骤 4.2 中说明）
# 修改后重新编译部署

# 方案2：创建默认日志目录（临时方案）
sudo mkdir -p /data/applogs/xxl-job
sudo chown -R hadoop:hadoop /data/applogs

# 但推荐使用方案1，统一使用 /opt/bigdata/logs/xxl-job/ 目录
```

### 问题4：启动报错连接数据库失败

**原因**：数据库配置错误，或数据库未启动

**解决方案**：

```bash
# 1. 检查 MySQL 是否启动
ps -ef | grep mysql

# 2. 测试数据库连接
mysql -u xxl_job -p -h localhost xxl_job
# 输入密码：xxl_job123

# 3. 如果需要修改数据库配置，重新修改源码配置并重新编译
```

### 问题5：浏览器访问不了 XXL-Job Admin

**原因**：端口被占用，或防火墙未关闭

**解决方案**：

```bash
# 1. 检查端口
netstat -tlnp | grep 8080

# 2. 如果端口被占用，修改源码配置文件中的 server.port 并重新编译

# 3. 关闭防火墙
sudo systemctl stop firewalld
```

### 问题6：执行器注册失败

**原因**：执行器无法连接到 Admin，或 AppName 不匹配

**解决方案**：

```bash
# 1. 检查 Admin 地址配置
# 确保 xxl.job.admin.addresses 配置正确

# 2. 检查网络连通性
curl http://localhost:8080/xxl-job-admin

# 3. 检查 AppName 配置
# 确保执行器的 appname 与 Admin 中创建的执行器 AppName 一致
```

### 问题7：任务执行失败

**原因**：任务 Handler 未找到，或执行器未启动

**解决方案**：

1. 检查执行器是否正常启动并注册
2. 检查 JobHandler 名称是否正确
3. 查看任务执行日志，定位具体错误

---

## 🛑 停止服务

### 停止 XXL-Job Admin

```bash
ps -ef | grep xxl-job-admin | grep -v grep | awk '{print $2}' | xargs kill
```

### 停止 SpringBoot 执行器

```bash
ps -ef | grep userprofile-service | grep -v grep | awk '{print $2}' | xargs kill
```

---

## 🔄 重启流程

### XXL-Job Admin 重启

```bash
# 1. 停止
pkill -f xxl-job-admin

# 2. 等 5 秒
sleep 5

# 3. 重新启动
cd /opt/bigdata/services/xxl-job
nohup java -jar xxl-job-admin-2.3.1.jar > /opt/bigdata/logs/xxl-job/xxl-job-admin.log 2>&1 &

# 4. 查看日志
tail -f /opt/bigdata/logs/xxl-job/xxl-job-admin.log
```

### 重新编译部署（如果修改了配置）

```bash
# 1. 修改配置文件
cd /opt/bigdata/software/xxl-job/xxl-job-admin/src/main/resources
vim application.properties

# 2. 重新编译
cd /opt/bigdata/software/xxl-job
mvn clean package -DskipTests

# 3. 停止旧服务
pkill -f xxl-job-admin

# 4. 复制新 jar 包
cp /opt/bigdata/software/xxl-job/xxl-job-admin/target/xxl-job-admin-2.3.1.jar /opt/bigdata/services/xxl-job/

# 5. 启动新服务
cd /opt/bigdata/services/xxl-job
nohup java -jar xxl-job-admin-2.3.1.jar > /opt/bigdata/logs/xxl-job/xxl-job-admin.log 2>&1 &
```

---

## 💡 常用操作

### 查看任务执行日志

在 XXL-Job Admin 页面，点击左侧菜单 "调度日志"，可以查看所有任务的执行历史和日志。

### 手动执行任务

在 "任务管理" 页面，点击任务右侧的 "执行一次" 按钮，可以手动触发任务执行。

### 修改登录密码

1. 使用 admin 账号登录
2. 点击右上角用户名，选择 "修改密码"
3. 输入旧密码和新密码，保存

---

## ✅ 部署检查清单

### XXL-Job Admin

- [ ] 源码包已下载并解压
- [ ] 数据库 xxl_job 已创建
- [ ] 初始化 SQL 脚本已从源码导入
- [ ] 数据库用户 xxl_job 已创建并授权
- [ ] 源码中的 application.properties 已修改数据库配置
- [ ] 源码中的 logback.xml 已修改日志路径配置
- [ ] Maven 编译成功
- [ ] jar 包已复制到 /opt/bigdata/services/xxl-job/
- [ ] 环境变量已配置并生效
- [ ] 日志目录已创建
- [ ] XXL-Job Admin 服务已启动
- [ ] 端口 8080 正常监听
- [ ] 浏览器可以访问 Admin 页面
- [ ] 可以使用 admin/123456 登录

### 项目执行器

- [ ] SpringBoot 项目已添加 XXL-Job 依赖
- [ ] application.properties 已配置 XXL-Job
- [ ] XxlJobConfig 配置类已创建
- [ ] JobHandler 已实现
- [ ] 执行器已启动
- [ ] 执行器已在 Admin 中注册成功
- [ ] 任务已创建并可以正常执行

---

## 📝 项目应用

本项目中 XXL-Job 主要用于：

1. **定时调度 ETL 任务** - 每日凌晨自动执行用户标签更新ETL任务
2. **定时模型重训练** - 定期重训练用户消费能力预测模型
3. **任务监控与告警** - 监控任务执行状态，失败时告警通知

---

## 📚 参考资料

- XXL-Job 官方文档：https://www.xuxueli.com/xxl-job/
- XXL-Job GitHub：https://github.com/xuxueli/xxl-job

---

> **最后更新**：2026-04-24
> **环境**：CentOS 7.9, XXL-Job 2.3.1, MySQL 5.7, hadoop 用户
