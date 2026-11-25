package com.tea.garden.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.SysOperationLog;
import com.tea.garden.mapper.SysOperationLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 操作日志查询（运营） */
@RestController
@RequestMapping("/api/log")
public class LogController {

    @Autowired private SysOperationLogMapper logMapper;

    @GetMapping("/list")
    public Result<PageResult<SysOperationLog>> list(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String module) {
        UserContext.requireRole("operator");
        QueryWrapper<SysOperationLog> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(x -> x.like("action", keyword).or().like("operator_name", keyword)
                    .or().like("request_uri", keyword));
        }
        if (module != null && !module.isEmpty()) w.eq("module", module);
        w.orderByDesc("create_time");
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(PageResult.of(p));
    }
}
