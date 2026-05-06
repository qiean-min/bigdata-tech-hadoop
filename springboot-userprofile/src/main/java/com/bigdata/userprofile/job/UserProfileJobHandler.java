package com.bigdata.userprofile.job;

import com.bigdata.userprofile.service.UserProfileService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;

@Component
public class UserProfileJobHandler {

    private static final Logger logger = LoggerFactory.getLogger(UserProfileJobHandler.class);

    @Autowired
    private UserProfileService userProfileService;

    @Value("${spark.master:local[*]}")
    private String sparkMaster;

    @Value("${spark.submit-path:/opt/bigdata/services/spark/bin/spark-submit}")
    private String sparkSubmitPath;

    @Value("${spark.etl.jar:/opt/bigdata/jars/spark-etl.jar}")
    private String sparkEtlJar;

    @XxlJob("userProfileEtlHandler")
    public void userProfileEtlHandler() {
        XxlJobHelper.log("XXL-Job, 用户标签更新ETL任务开始执行...");

        try {
            String sparkSubmitCmd = sparkSubmitPath + " " +
                    "--class com.bigdata.etl.UserProfileETL " +
                    "--master " + sparkMaster + " " +
                    sparkEtlJar;

            XxlJobHelper.log("执行命令: " + sparkSubmitCmd);

            int exitCode = executeCommand(sparkSubmitCmd);

            if (exitCode == 0) {
                XxlJobHelper.log("用户标签更新ETL任务执行成功");
            } else {
                XxlJobHelper.handleFail("任务执行失败，退出码: " + exitCode);
            }

        } catch (Exception e) {
            XxlJobHelper.log("用户标签更新ETL任务执行异常: " + e.getMessage());
            XxlJobHelper.handleFail("任务执行异常");
        }
    }

    @XxlJob("modelRetrainHandler")
    public void modelRetrainHandler() {
        XxlJobHelper.log("XXL-Job, 模型重训练任务开始执行...");

        try {
            String sparkSubmitCmd = sparkSubmitPath + " " +
                    "--class com.bigdata.etl.UserConsumePredict " +
                    "--master " + sparkMaster + " " +
                    sparkEtlJar;

            XxlJobHelper.log("执行命令: " + sparkSubmitCmd);

            int exitCode = executeCommand(sparkSubmitCmd);

            if (exitCode == 0) {
                XxlJobHelper.log("模型重训练任务执行成功");
            } else {
                XxlJobHelper.handleFail("任务执行失败，退出码: " + exitCode);
            }

        } catch (Exception e) {
            XxlJobHelper.log("模型重训练任务执行异常: " + e.getMessage());
            XxlJobHelper.handleFail("任务执行异常");
        }
    }

    @XxlJob("redisPreloadHandler")
    public void redisPreloadHandler() {
        XxlJobHelper.log("XXL-Job, Redis热点数据预热任务开始执行...");

        try {
            userProfileService.preloadAllToRedis();
            XxlJobHelper.log("Redis热点数据预热任务执行成功");
        } catch (Exception e) {
            XxlJobHelper.log("Redis热点数据预热任务执行异常: " + e.getMessage());
            XxlJobHelper.handleFail("任务执行异常");
        }
    }

    private int executeCommand(String command) throws Exception {
        Process process = Runtime.getRuntime().exec(new String[]{"/bin/bash", "-c", command});

        // 同时消费 stdout 和 stderr，防止缓冲区满导致进程阻塞
        Thread stdoutThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    XxlJobHelper.log(line);
                }
            } catch (Exception e) {
                XxlJobHelper.log("读取stdout异常: " + e.getMessage());
            }
        });

        Thread stderrThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    XxlJobHelper.log("[stderr] " + line);
                }
            } catch (Exception e) {
                XxlJobHelper.log("读取stderr异常: " + e.getMessage());
            }
        });

        stdoutThread.start();
        stderrThread.start();

        int exitCode = process.waitFor();
        stdoutThread.join();
        stderrThread.join();

        return exitCode;
    }
}
