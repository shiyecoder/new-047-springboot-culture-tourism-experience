package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 体验课程：按采茶季开放（需求文档 3.1 课程日历） */
@Data
@TableName("tea_course")
public class TeaCourse {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 课程编号 */
    private String courseNo;

    /** 课程名称 */
    private String name;

    /** 采茶季：明前/雨前/谷雨/秋茶 */
    private String season;

    /** 时长（分钟） */
    private Integer duration;

    /** 价格（元/人） */
    private BigDecimal price;

    /** 每日可接待人数 */
    private Integer capacity;

    /** 课程封面 */
    private String cover;

    /** 课程介绍 */
    private String intro;

    /** 包含内容 */
    private String highlights;

    /** 1 开放 0 停售 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
