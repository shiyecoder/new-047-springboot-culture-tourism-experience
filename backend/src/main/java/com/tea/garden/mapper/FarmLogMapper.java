package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.FarmLog;
import org.apache.ibatis.annotations.Mapper;

/** 农事记录 数据访问 */
@Mapper
public interface FarmLogMapper extends BaseMapper<FarmLog> {
}
