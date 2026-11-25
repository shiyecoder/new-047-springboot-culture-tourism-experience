package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 认养套餐：权益与价格 */
@Data
@TableName("adopt_package")
public class AdoptPackage {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 套餐名 */
    private String name;

    /** 包含地块数 */
    private Integer plotCount;

    /** 价格 */
    private BigDecimal price;

    /** 预计年产 */
    private String yearOutput;

    /** 权益 JSON 数组 */
    private String rights;

    /** 套餐封面 */
    private String cover;

    /** 套餐说明 */
    private String intro;

    /** 1 在售 0 下架 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
