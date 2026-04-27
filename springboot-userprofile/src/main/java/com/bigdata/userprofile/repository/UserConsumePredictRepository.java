package com.bigdata.userprofile.repository;

import com.bigdata.userprofile.entity.UserConsumePredict;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserConsumePredictRepository extends JpaRepository<UserConsumePredict, Long> {
    UserConsumePredict findByUserId(String userId);
    List<UserConsumePredict> findAll();
}
