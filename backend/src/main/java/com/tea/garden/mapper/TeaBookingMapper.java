package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.TeaBooking;
import org.apache.ibatis.annotations.Mapper;

/** 体验预约 数据访问 */
@Mapper
public interface TeaBookingMapper extends BaseMapper<TeaBooking> {
}
