package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/** 茶园地块：可认养的最小单位（需求文档 4.4） */
@Data
@TableName("tea_plot")
public class TeaPlot {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 地块编号 */
    private String plotNo;

    /** 面积（㎡） */
    private BigDecimal area;

    /** 茶树品种 */
    private String variety;

    /** 海拔（米） */
    private Integer altitude;

    /** 所属片区 */
    private String location;

    /** 负责茶农 */
    private Long farmerId;

    /** 地块照片 */
    private String image;

    /** 0 可认养 1 已认养 2 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
