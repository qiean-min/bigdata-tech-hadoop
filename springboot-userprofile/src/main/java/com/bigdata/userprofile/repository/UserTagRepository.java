package com.bigdata.userprofile.repository;

import com.bigdata.userprofile.entity.UserTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserTagRepository extends JpaRepository<UserTag, Long> {
    UserTag findByUserId(String userId);
    List<UserTag> findAll();
}
