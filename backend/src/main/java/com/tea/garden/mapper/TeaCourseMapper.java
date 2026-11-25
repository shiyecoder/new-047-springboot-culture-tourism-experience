package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.TeaCourse;
import org.apache.ibatis.annotations.Mapper;

/** 体验课程 数据访问 */
@Mapper
public interface TeaCourseMapper extends BaseMapper<TeaCourse> {
}
