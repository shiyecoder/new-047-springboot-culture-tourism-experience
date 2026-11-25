package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.FarmLog;
import com.tea.garden.mapper.FarmLogMapper;
import com.tea.garden.service.FarmLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 农事记录（需求文档 5.3 POST /api/farm-log） */
@RestController
@RequestMapping("/api/farm-log")
public class FarmLogController {

    @Autowired private FarmLogService farmLogService;
    @Autowired private FarmLogMapper logMapper;

    @Value("${app.farm-log-monthly-min:2}")
    private int monthlyMin;

    /** 后台分页：茶农只看自己的记录 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Long plotId,
                                                        @RequestParam(required = false) Integer stage,
                                                        @RequestParam(required = false) String month) {
        Long farmerId = UserContext.isFarmer() ? UserContext.id() : null;
        return Result.ok(farmLogService.page(page, size, plotId, stage, farmerId, month));
    }

    /** 茶农：我的农事记录 */
    @GetMapping("/mine")
    public Result<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer stage) {
        return Result.ok(farmLogService.mine(UserContext.id(), page, size, stage));
    }

    /** 某地块的生长动态（认养人可见） */
    @GetMapping("/by-plot/{plotId}")
    public Result<List<Map<String, Object>>> byPlot(@PathVariable Long plotId) {
        return Result.ok(farmLogService.byPlot(plotId));
    }

    @GetMapping("/recent")
    public Result<List<Map<String, Object>>> recent(@RequestParam(defaultValue = "6") int limit) {
        return Result.ok(farmLogService.recent(limit));
    }

    /** 本月记录不足的地块：茶农看自己，运营看全园 */
    @GetMapping("/insufficient")
    public Result<List<Map<String, Object>>> insufficient() {
        Long farmerId = UserContext.isFarmer() ? UserContext.id() : null;
        if (UserContext.isAdopter()) UserContext.requireRole("operator", "farmer");
        return Result.ok(farmLogService.insufficient(monthlyMin, farmerId));
    }

    /** 上传农事记录（茶农按节点拍照记录，需求文档 3.3） */
    @PostMapping
    @OpLog(module = "农事记录", action = "上传农事记录")
    public Result<FarmLog> add(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("operator", "farmer");
        return Result.ok(farmLogService.create(body));
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "农事记录", action = "删除农事记录")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator", "farmer");
        farmLogService.remove(id);
        return Result.ok();
    }
}
