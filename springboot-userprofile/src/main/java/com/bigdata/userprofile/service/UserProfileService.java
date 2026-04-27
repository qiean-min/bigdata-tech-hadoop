package com.bigdata.userprofile.service;

import com.bigdata.userprofile.entity.UserConsumePredict;
import com.bigdata.userprofile.entity.UserTag;
import com.bigdata.userprofile.repository.UserConsumePredictRepository;
import com.bigdata.userprofile.repository.UserTagRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class UserProfileService {

    private static final Logger logger = LoggerFactory.getLogger(UserProfileService.class);

    @Autowired
    private UserTagRepository userTagRepository;

    @Autowired
    private UserConsumePredictRepository userConsumePredictRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public UserTag getUserTagByUserId(String userId) {
        String redisKey = "user:tag:" + userId;
        
        UserTag userTag = (UserTag) redisTemplate.opsForValue().get(redisKey);
        if (userTag != null) {
            return userTag;
        }
        
        userTag = userTagRepository.findByUserId(userId);
        if (userTag != null) {
            redisTemplate.opsForValue().set(redisKey, userTag, 1, TimeUnit.HOURS);
        }
        return userTag;
    }

    public UserConsumePredict getUserConsumePredictByUserId(String userId) {
        String redisKey = "user:predict:" + userId;
        
        UserConsumePredict predict = (UserConsumePredict) redisTemplate.opsForValue().get(redisKey);
        if (predict != null) {
            return predict;
        }
        
        predict = userConsumePredictRepository.findByUserId(userId);
        if (predict != null) {
            redisTemplate.opsForValue().set(redisKey, predict, 1, TimeUnit.HOURS);
        }
        return predict;
    }

    public UserTag getUserTagById(Long id) {
        return userTagRepository.findById(id).orElse(null);
    }

    public UserConsumePredict getUserConsumePredictById(Long id) {
        return userConsumePredictRepository.findById(id).orElse(null);
    }

    public void preloadHotUserTagsToRedis() {
        logger.info("开始批量预热热点用户标签到Redis...");
        
        List<UserTag> allUserTags = userTagRepository.findAll();
        int count = 0;
        
        for (UserTag userTag : allUserTags) {
            String redisKey = "user:tag:" + userTag.getUserId();
            redisTemplate.opsForValue().set(redisKey, userTag, 1, TimeUnit.HOURS);
            count++;
            
            if (count % 100 == 0) {
                logger.info("已预热 {} 个用户标签到Redis", count);
            }
        }
        
        logger.info("用户标签预热完成，共 {} 条记录", count);
    }

    public void preloadHotUserPredictionsToRedis() {
        logger.info("开始批量预热热点用户预测结果到Redis...");
        
        List<UserConsumePredict> allPredictions = userConsumePredictRepository.findAll();
        int count = 0;
        
        for (UserConsumePredict predict : allPredictions) {
            String redisKey = "user:predict:" + predict.getUserId();
            redisTemplate.opsForValue().set(redisKey, predict, 1, TimeUnit.HOURS);
            count++;
            
            if (count % 100 == 0) {
                logger.info("已预热 {} 个用户预测结果到Redis", count);
            }
        }
        
        logger.info("用户预测结果预热完成，共 {} 条记录", count);
    }

    public void preloadAllToRedis() {
        logger.info("开始批量预热所有用户数据到Redis...");
        preloadHotUserTagsToRedis();
        preloadHotUserPredictionsToRedis();
        logger.info("所有数据预热完成");
    }
}
