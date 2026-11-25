package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.TeaCourse;
import com.tea.garden.mapper.TeaCourseMapper;
import com.tea.garden.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 体验课程（需求文档 5.3 /api/course/list、3.1 课程日历） */
@RestController
@RequestMapping("/api/course")
public class CourseController {

    @Autowired private CourseService courseService;
    @Autowired private TeaCourseMapper courseMapper;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String season,
                                                        @RequestParam(required = false) Integer status) {
        return Result.ok(courseService.page(page, size, keyword, season, status));
    }

    /** 课程列表（门户） */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) String season,
                                                  @RequestParam(required = false) String keyword) {
        return Result.ok(courseService.publicList(season, keyword));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(courseService.detail(id));
    }

    /** 课程日历：按天给出余位 */
    @GetMapping("/{id}/calendar")
    public Result<List<Map<String, Object>>> calendar(@PathVariable Long id,
                                                      @RequestParam(required = false) String month) {
        return Result.ok(courseService.calendar(id, month));
    }

    @PostMapping
    @OpLog(module = "体验课程", action = "新增课程")
    public Result<TeaCourse> add(@RequestBody TeaCourse body) {
        UserContext.requireRole("operator");
        return Result.ok(courseService.save(body));
    }

    @PutMapping("/{id}")
    @OpLog(module = "体验课程", action = "修改课程")
    public Result<TeaCourse> update(@PathVariable Long id, @RequestBody TeaCourse body) {
        UserContext.requireRole("operator");
        body.setId(id);
        return Result.ok(courseService.save(body));
    }

    @PutMapping("/{id}/status")
    @OpLog(module = "体验课程", action = "课程上下架")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        UserContext.requireRole("operator");
        TeaCourse c = new TeaCourse();
        c.setId(id);
        c.setStatus(status);
        courseMapper.updateById(c);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "体验课程", action = "删除课程")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator");
        courseMapper.deleteById(id);
        return Result.ok();
    }
}
