package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.Adoption;
import org.apache.ibatis.annotations.Mapper;

/** 认养记录 数据访问 */
@Mapper
public interface AdoptionMapper extends BaseMapper<Adoption> {
}
