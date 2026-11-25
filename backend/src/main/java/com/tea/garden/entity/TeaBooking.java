package com.tea.garden.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/** 体验预约：选日期与人数，支付定金，到园核销 */
@Data
@TableName("tea_booking")
public class TeaBooking {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约号 */
    private String bookingNo;

    /** 课程 */
    private Long courseId;

    /** 预约人 */
    private Long userId;

    /** 到园日期 */
    private LocalDate visitDate;

    /** 人数 */
    private Integer peopleCount;

    /** 定金 */
    private BigDecimal deposit;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 0 待核销 1 已核销 2 已取消 */
    private Integer status;

    /** 核销时间 */
    private LocalDateTime verifyTime;

    /** 备注 */
    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Integer deleted;
}
