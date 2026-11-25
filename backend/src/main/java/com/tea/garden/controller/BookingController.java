package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.service.BookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 体验预约（需求文档 5.3 POST /api/experience/book、3.1 核销） */
@RestController
@RequestMapping("/api/booking")
public class BookingController {

    @Autowired private BookingService bookingService;

    /** 预约下单：选日期与人数，支付定金 */
    @PostMapping
    @OpLog(module = "体验预约", action = "预约体验课程")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return Result.ok(bookingService.create(UserContext.id(), body));
    }

    /** 后台分页 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long courseId,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String date) {
        UserContext.requireRole("operator", "farmer");
        return Result.ok(bookingService.page(page, size, keyword, courseId, status, date));
    }

    /** 我的预约 */
    @GetMapping("/mine")
    public Result<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer status) {
        return Result.ok(bookingService.mine(page, size, status));
    }

    /** 到园核销：扫码后领取采茶工具 */
    @PostMapping("/{no}/verify")
    @OpLog(module = "预约核销", action = "到园核销")
    public Result<Map<String, Object>> verify(@PathVariable String no) {
        UserContext.requireRole("operator", "farmer");
        return Result.ok(bookingService.verify(no));
    }

    @PutMapping("/{id}/cancel")
    @OpLog(module = "体验预约", action = "取消预约")
    public Result<Map<String, Object>> cancel(@PathVariable Long id) {
        return Result.ok(bookingService.cancel(id));
    }
}
