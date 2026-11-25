package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/** 认养记录：年度认养关系 */
@Data
@TableName("adoption")
public class Adoption {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 认养号 */
    private String adoptNo;

    /** 套餐 */
    private Long packageId;

    /** 认养人 */
    private Long userId;

    /** 地块编号（逗号分隔） */
    private String plotIds;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 1 生效 2 已到期 */
    private Integer status;

    /** 成交金额 */
    private BigDecimal amount;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 证书编号 */
    private String certificateNo;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
