package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 茶叶寄送：按季寄送到家 */
@Data
@TableName("delivery")
public class Delivery {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 认养记录 */
    private Long adoptionId;

    /** 季节：明前/雨前/谷雨 */
    private String season;

    /** 重量（斤） */
    private BigDecimal weight;

    /** 快递单号 */
    private String trackingNo;

    /** 快递公司 */
    private String expressCompany;

    /** 收件地址 */
    private String address;

    /** 寄出时间 */
    private LocalDateTime sendTime;

    /** 0 待寄 1 已寄 2 已签收 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
