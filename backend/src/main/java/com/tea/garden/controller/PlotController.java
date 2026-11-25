package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.TeaPlot;
import com.tea.garden.mapper.TeaPlotMapper;
import com.tea.garden.service.PlotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 茶园地块（需求文档 4.4 tea_plot） */
@RestController
@RequestMapping("/api/plot")
public class PlotController {

    @Autowired private PlotService plotService;
    @Autowired private TeaPlotMapper plotMapper;

    /** 管理端分页 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String location) {
        return Result.ok(plotService.page(page, size, keyword, status, location));
    }

    /** 门户可认养地块 */
    @GetMapping("/available")
    public Result<List<Map<String, Object>>> available(@RequestParam(required = false) String location,
                                                       @RequestParam(required = false) String variety) {
        return Result.ok(plotService.available(location, variety));
    }

    /** 茶农自己的工作台地块 */
    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(plotService.myPlots(UserContext.id()));
    }

    /** 片区清单，供筛选下拉 */
    @GetMapping("/locations")
    public Result<List<String>> locations() {
        List<String> list = new ArrayList<>();
        for (TeaPlot t : plotMapper.selectList(null)) {
            if (t.getLocation() != null && !list.contains(t.getLocation())) list.add(t.getLocation());
        }
        return Result.ok(list);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(plotService.detail(id));
    }

    @PostMapping
    @OpLog(module = "地块管理", action = "新增地块")
    public Result<TeaPlot> add(@RequestBody TeaPlot body) {
        UserContext.requireRole("operator");
        return Result.ok(plotService.save(body));
    }

    @PutMapping("/{id}")
    @OpLog(module = "地块管理", action = "修改地块")
    public Result<TeaPlot> update(@PathVariable Long id, @RequestBody TeaPlot body) {
        UserContext.requireRole("operator");
        body.setId(id);
        return Result.ok(plotService.save(body));
    }

    @PutMapping("/{id}/status")
    @OpLog(module = "地块管理", action = "地块状态变更")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        UserContext.requireRole("operator");
        TeaPlot t = new TeaPlot();
        t.setId(id);
        t.setStatus(status);
        plotMapper.updateById(t);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "地块管理", action = "删除地块")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator");
        plotMapper.deleteById(id);
        return Result.ok();
    }
}
