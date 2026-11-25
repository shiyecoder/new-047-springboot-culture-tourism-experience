package com.tea.garden.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tea.garden.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;

/** 菜单 数据访问 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {
}
