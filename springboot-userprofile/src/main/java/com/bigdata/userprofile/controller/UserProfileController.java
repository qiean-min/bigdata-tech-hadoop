package com.bigdata.userprofile.controller;

import com.bigdata.userprofile.entity.UserConsumePredict;
import com.bigdata.userprofile.entity.UserTag;
import com.bigdata.userprofile.service.UserProfileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/userprofile")
public class UserProfileController {

    @Autowired
    private UserProfileService userProfileService;

    @GetMapping("/tag/{userId}")
    public Map<String, Object> getUserTag(@PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        UserTag userTag = userProfileService.getUserTagByUserId(userId);
        
        if (userTag != null) {
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", userTag);
        } else {
            result.put("code", 404);
            result.put("message", "user not found");
        }
        
        return result;
    }

    @GetMapping("/predict/{userId}")
    public Map<String, Object> getUserConsumePredict(@PathVariable String userId) {
        Map<String, Object> result = new HashMap<>();
        UserConsumePredict predict = userProfileService.getUserConsumePredictByUserId(userId);
        
        if (predict != null) {
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", predict);
        } else {
            result.put("code", 404);
            result.put("message", "user not found");
        }
        
        return result;
    }

    @GetMapping("/tag/id/{id}")
    public Map<String, Object> getUserTagById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        UserTag userTag = userProfileService.getUserTagById(id);
        
        if (userTag != null) {
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", userTag);
        } else {
            result.put("code", 404);
            result.put("message", "user not found");
        }
        
        return result;
    }

    @GetMapping("/predict/id/{id}")
    public Map<String, Object> getUserConsumePredictById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        UserConsumePredict predict = userProfileService.getUserConsumePredictById(id);
        
        if (predict != null) {
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", predict);
        } else {
            result.put("code", 404);
            result.put("message", "user not found");
        }
        
        return result;
    }

    @PostMapping("/redis/preload/tags")
    public Map<String, Object> preloadTagsToRedis() {
        Map<String, Object> result = new HashMap<>();
        try {
            userProfileService.preloadHotUserTagsToRedis();
            result.put("code", 200);
            result.put("message", "用户标签预热成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "预热失败: " + e.getMessage());
        }
        return result;
    }

    @PostMapping("/redis/preload/predictions")
    public Map<String, Object> preloadPredictionsToRedis() {
        Map<String, Object> result = new HashMap<>();
        try {
            userProfileService.preloadHotUserPredictionsToRedis();
            result.put("code", 200);
            result.put("message", "用户预测结果预热成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "预热失败: " + e.getMessage());
        }
        return result;
    }

    @PostMapping("/redis/preload/all")
    public Map<String, Object> preloadAllToRedis() {
        Map<String, Object> result = new HashMap<>();
        try {
            userProfileService.preloadAllToRedis();
            result.put("code", 200);
            result.put("message", "所有数据预热成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "预热失败: " + e.getMessage());
        }
        return result;
    }
}
