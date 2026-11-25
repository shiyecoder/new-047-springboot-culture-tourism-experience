package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.Delivery;
import org.apache.ibatis.annotations.Mapper;

/** 茶叶寄送 数据访问 */
@Mapper
public interface DeliveryMapper extends BaseMapper<Delivery> {
}
