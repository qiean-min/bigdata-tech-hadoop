package com.bigdata.userprofile.entity;

import lombok.Data;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "user_consume_predict")
@Data
public class UserConsumePredict {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    private Integer predictResult;

    private Double predictProbability;

    private Date createTime;
}
