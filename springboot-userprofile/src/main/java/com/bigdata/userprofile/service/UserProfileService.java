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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class UserProfileService {

    private static final Logger logger = LoggerFactory.getLogger(UserProfileService.class);

    private static final long REDIS_TTL_HOURS = 1;

    @Autowired
    private UserTagRepository userTagRepository;

    @Autowired
    private UserConsumePredictRepository userConsumePredictRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public UserTag getUserTagByUserId(String userId) {
        String redisKey = "user:tag:" + userId;

        // 优先从 Redis Hash 读取（与 spark-etl 写入格式一致）
        Map<Object, Object> hashEntries = redisTemplate.opsForHash().entries(redisKey);
        if (hashEntries != null && !hashEntries.isEmpty()) {
            return mapToUserTag(hashEntries);
        }

        // 回查 MySQL
        UserTag userTag = userTagRepository.findByUserId(userId);
        if (userTag != null) {
            cacheUserTagToRedis(userTag);
        }
        return userTag;
    }

    public UserConsumePredict getUserConsumePredictByUserId(String userId) {
        String redisKey = "user:predict:" + userId;

        // 优先从 Redis Hash 读取（与 spark-etl 写入格式一致）
        Map<Object, Object> hashEntries = redisTemplate.opsForHash().entries(redisKey);
        if (hashEntries != null && !hashEntries.isEmpty()) {
            return mapToUserConsumePredict(hashEntries);
        }

        // 回查 MySQL
        UserConsumePredict predict = userConsumePredictRepository.findByUserId(userId);
        if (predict != null) {
            cacheUserConsumePredictToRedis(predict);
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
            cacheUserTagToRedis(userTag);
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
            cacheUserConsumePredictToRedis(predict);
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

    private void cacheUserTagToRedis(UserTag userTag) {
        String redisKey = "user:tag:" + userTag.getUserId();
        Map<String, String> hash = new HashMap<>();
        hash.put("userId", userTag.getUserId());
        hash.put("userName", userTag.getUserName() != null ? userTag.getUserName() : "");
        hash.put("age", userTag.getAge() != null ? userTag.getAge().toString() : "0");
        hash.put("ageLevel", userTag.getAgeLevel() != null ? userTag.getAgeLevel() : "");
        hash.put("gender", userTag.getGender() != null ? userTag.getGender() : "");
        hash.put("activeLevel", userTag.getActiveLevel() != null ? userTag.getActiveLevel() : "");
        hash.put("totalAmount", userTag.getTotalAmount() != null ? userTag.getTotalAmount().toString() : "0.0");
        hash.put("consumeLevel", userTag.getConsumeLevel() != null ? userTag.getConsumeLevel() : "");

        redisTemplate.opsForHash().putAll(redisKey, hash);
        redisTemplate.expire(redisKey, REDIS_TTL_HOURS, TimeUnit.HOURS);
    }

    private void cacheUserConsumePredictToRedis(UserConsumePredict predict) {
        String redisKey = "user:predict:" + predict.getUserId();
        Map<String, String> hash = new HashMap<>();
        hash.put("userId", predict.getUserId());
        hash.put("predictResult", predict.getPredictResult() != null ? predict.getPredictResult().toString() : "0");
        hash.put("predictProbability", predict.getPredictProbability() != null ? predict.getPredictProbability().toString() : "0.0");

        redisTemplate.opsForHash().putAll(redisKey, hash);
        redisTemplate.expire(redisKey, REDIS_TTL_HOURS, TimeUnit.HOURS);
    }

    private UserTag mapToUserTag(Map<Object, Object> hashEntries) {
        UserTag userTag = new UserTag();
        userTag.setUserId(getStringValue(hashEntries, "userId"));
        userTag.setUserName(getStringValue(hashEntries, "userName"));
        userTag.setAge(getIntValue(hashEntries, "age"));
        userTag.setAgeLevel(getStringValue(hashEntries, "ageLevel"));
        userTag.setGender(getStringValue(hashEntries, "gender"));
        userTag.setActiveLevel(getStringValue(hashEntries, "activeLevel"));
        userTag.setTotalAmount(getDoubleValue(hashEntries, "totalAmount"));
        userTag.setConsumeLevel(getStringValue(hashEntries, "consumeLevel"));
        return userTag;
    }

    private UserConsumePredict mapToUserConsumePredict(Map<Object, Object> hashEntries) {
        UserConsumePredict predict = new UserConsumePredict();
        predict.setUserId(getStringValue(hashEntries, "userId"));
        predict.setPredictResult(getIntegerValue(hashEntries, "predictResult"));
        predict.setPredictProbability(getDoubleValue(hashEntries, "predictProbability"));
        return predict;
    }

    private String getStringValue(Map<Object, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    private Integer getIntValue(Map<Object, Object> map, String key) {
        String val = getStringValue(map, key);
        return val != null ? Integer.parseInt(val) : null;
    }

    private Integer getIntegerValue(Map<Object, Object> map, String key) {
        return getIntValue(map, key);
    }

    private Double getDoubleValue(Map<Object, Object> map, String key) {
        String val = getStringValue(map, key);
        return val != null ? Double.parseDouble(val) : null;
    }
}
