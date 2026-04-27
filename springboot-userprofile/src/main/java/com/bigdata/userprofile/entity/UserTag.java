package com.bigdata.userprofile.entity;

import lombok.Data;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "user_tag")
@Data
public class UserTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    private String userName;

    private Integer age;

    private String ageLevel;

    private String gender;

    private String activeLevel;

    private Double totalAmount;

    private String consumeLevel;

    private Date createTime;

    private Date updateTime;
}
