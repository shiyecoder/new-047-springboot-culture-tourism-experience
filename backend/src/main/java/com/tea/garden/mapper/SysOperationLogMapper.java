package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/** 操作日志 数据访问 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
