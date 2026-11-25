package com.tea.garden.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.entity.SysNotice;
import com.tea.garden.entity.TeaPlot;
import com.tea.garden.mapper.SysNoticeMapper;
import com.tea.garden.mapper.TeaPlotMapper;
import com.tea.garden.service.CourseService;
import com.tea.garden.service.FarmLogService;
import com.tea.garden.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 门户公开数据：首页聚合、课程、套餐、地块、公告、生长动态（无需登录） */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    @Autowired private PackageService packageService;
    @Autowired private CourseService courseService;
    @Autowired private FarmLogService farmLogService;
    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private SysNoticeMapper noticeMapper;

    /** 首页聚合：一次拿到首屏需要的全部数据 */
    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("packages", packageService.onSale());
        m.put("courses", courseService.publicList(null, null));
        m.put("logs", farmLogService.recent(6));
        m.put("notices", noticeMapper.selectList(new QueryWrapper<SysNotice>()
                .eq("publish_status", 1).orderByDesc("publish_at").last("limit 3")));
        long adopted = plotMapper.selectCount(new QueryWrapper<TeaPlot>().eq("status", 1));
        long free = plotMapper.selectCount(new QueryWrapper<TeaPlot>().eq("status", 0));
        m.put("adoptedPlots", adopted);
        m.put("freePlots", free);
        m.put("gardenName", "茶山纪");
        return Result.ok(m);
    }

    @GetMapping("/packages")
    public Result<List<Map<String, Object>>> packages() {
        return Result.ok(packageService.onSale());
    }

    @GetMapping("/package/{id}")
    public Result<Map<String, Object>> pkg(@PathVariable Long id) {
        return Result.ok(packageService.detail(id));
    }

    @GetMapping("/courses")
    public Result<List<Map<String, Object>>> courses(@RequestParam(required = false) String season) {
        return Result.ok(courseService.publicList(season, null));
    }

    @GetMapping("/course/{id}")
    public Result<Map<String, Object>> course(@PathVariable Long id) {
        return Result.ok(courseService.detail(id));
    }

    @GetMapping("/plots")
    public Result<List<Map<String, Object>>> plots() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (TeaPlot t : plotMapper.selectList(new QueryWrapper<TeaPlot>()
                .eq("status", 0).orderByAsc("plot_no"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("plotNo", t.getPlotNo());
            m.put("area", t.getArea());
            m.put("variety", t.getVariety());
            m.put("altitude", t.getAltitude());
            m.put("location", t.getLocation());
            m.put("image", t.getImage());
            list.add(m);
        }
        return Result.ok(list);
    }

    @GetMapping("/logs")
    public Result<List<Map<String, Object>>> logs(@RequestParam(defaultValue = "12") int limit) {
        return Result.ok(farmLogService.recent(limit));
    }

    @GetMapping("/notices")
    public Result<PageResult<SysNotice>> notices(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return Result.ok(PageResult.of(noticeMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size),
                new QueryWrapper<SysNotice>().eq("publish_status", 1).orderByDesc("publish_at"))));
    }

    @GetMapping("/notice/{id}")
    public Result<SysNotice> notice(@PathVariable Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) throw new BizException(404, "公告不存在");
        return Result.ok(n);
    }
}
