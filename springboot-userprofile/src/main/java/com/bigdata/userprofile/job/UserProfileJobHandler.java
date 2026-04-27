package com.bigdata.userprofile.job;

import com.bigdata.userprofile.service.UserProfileService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UserProfileJobHandler {

    private static final Logger logger = LoggerFactory.getLogger(UserProfileJobHandler.class);

    @Autowired
    private UserProfileService userProfileService;

    @XxlJob("userProfileEtlHandler")
    public void userProfileEtlHandler() {
        XxlJobHelper.log("XXL-Job, 用户标签更新ETL任务开始执行...");
        
        try {
            String sparkSubmitCmd = "/opt/bigdata/services/spark/bin/spark-submit " +
                    "--class com.bigdata.etl.UserProfileETL " +
                    "--master local[2] " +
                    "/opt/bigdata/jars/spark-etl.jar";
            
            XxlJobHelper.log("执行命令: " + sparkSubmitCmd);
            
            Process process = Runtime.getRuntime().exec(sparkSubmitCmd);
            
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                XxlJobHelper.log(line);
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                XxlJobHelper.log("用户标签更新ETL任务执行成功");
            } else {
                XxlJobHelper.handleFail("任务执行失败，退出码: " + exitCode);
            }
            
        } catch (Exception e) {
            XxlJobHelper.log("用户标签更新ETL任务执行异常", e);
            XxlJobHelper.handleFail("任务执行异常");
        }
    }

    @XxlJob("modelRetrainHandler")
    public void modelRetrainHandler() {
        XxlJobHelper.log("XXL-Job, 模型重训练任务开始执行...");
        
        try {
            String sparkSubmitCmd = "/opt/bigdata/services/spark/bin/spark-submit " +
                    "--class com.bigdata.etl.UserConsumePredict " +
                    "--master local[2] " +
                    "/opt/bigdata/jars/spark-etl.jar";
            
            XxlJobHelper.log("执行命令: " + sparkSubmitCmd);
            
            Process process = Runtime.getRuntime().exec(sparkSubmitCmd);
            
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                XxlJobHelper.log(line);
            }
            
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                XxlJobHelper.log("模型重训练任务执行成功");
            } else {
                XxlJobHelper.handleFail("任务执行失败，退出码: " + exitCode);
            }
            
        } catch (Exception e) {
            XxlJobHelper.log("模型重训练任务执行异常", e);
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
            XxlJobHelper.log("Redis热点数据预热任务执行异常", e);
            XxlJobHelper.handleFail("任务执行异常");
        }
    }
}
