package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/** 用户 数据访问 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
