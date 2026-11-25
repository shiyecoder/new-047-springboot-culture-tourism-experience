package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/** 农事记录：生长动态，是复购关键 */
@Data
@TableName("farm_log")
public class FarmLog {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 地块 */
    private Long plotId;

    /** 1 施肥 2 修剪 3 采摘 4 制茶 */
    private Integer stage;

    /** 记录内容 */
    private String content;

    /** 照片（逗号分隔） */
    private String images;

    /** 作业日期 */
    private LocalDate logDate;

    /** 记录人（茶农） */
    private Long operatorId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
