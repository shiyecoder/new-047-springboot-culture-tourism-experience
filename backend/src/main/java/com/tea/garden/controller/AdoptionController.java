package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.service.AdoptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 认养（需求文档 5.3 /api/adoption、/api/adoption/my） */
@RestController
@RequestMapping("/api/adoption")
public class AdoptionController {

    @Autowired private AdoptionService adoptionService;

    /** 认养下单：分配地块、生成认养号与证书号（需求文档 5.3 POST /api/adoption） */
    @PostMapping
    @OpLog(module = "认养订单", action = "认养下单")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long packageId = Long.valueOf(String.valueOf(body.get("packageId")));
        return Result.ok(adoptionService.create(UserContext.id(), packageId));
    }

    /** 后台分页：认养号/认养人关键字、套餐、状态、是否临近到期 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long packageId,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false, defaultValue = "false") boolean endingSoon) {
        UserContext.requireRole("operator");
        return Result.ok(adoptionService.page(page, size, keyword, packageId, status, endingSoon));
    }

    /** 我的认养（需求文档 5.3 GET /api/adoption/my） */
    @GetMapping("/my")
    public Result<PageResult<Map<String, Object>>> my(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adoptionService.mine(UserContext.id(), page, size));
    }

    /** 到期前 30 天续费提醒（需求文档 3.4 第 3 条） */
    @GetMapping("/renew-reminders")
    public Result<List<Map<String, Object>>> reminders() {
        UserContext.requireRole("operator");
        return Result.ok(adoptionService.renewReminders());
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(adoptionService.detail(id));
    }
}
