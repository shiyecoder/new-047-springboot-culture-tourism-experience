package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;

/** 角色菜单关联 数据访问 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
}
