package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.TeaPlot;
import org.apache.ibatis.annotations.Mapper;

/** 茶园地块 数据访问 */
@Mapper
public interface TeaPlotMapper extends BaseMapper<TeaPlot> {
}
