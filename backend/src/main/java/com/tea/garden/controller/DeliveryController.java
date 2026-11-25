package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.Delivery;
import com.tea.garden.service.DeliveryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 寄送（需求文档 5.3 GET /api/delivery/list） */
@RestController
@RequestMapping("/api/delivery")
public class DeliveryController {

    @Autowired private DeliveryService deliveryService;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) String season,
                                                        @RequestParam(required = false) String keyword) {
        UserContext.requireRole("operator");
        return Result.ok(deliveryService.page(page, size, status, season, keyword));
    }

    /** 我的寄送（认养人） */
    @GetMapping("/mine")
    public Result<List<Map<String, Object>>> mine() {
        return Result.ok(deliveryService.mine());
    }

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(@RequestParam Long adoptionId) {
        return Result.ok(deliveryService.page(1, 100, null, null, null).getRecords());
    }

    /** 回填快递单号并发货（需求文档 3.3 寄送管理） */
    @PutMapping("/{id}/ship")
    @OpLog(module = "寄送管理", action = "回填快递单号")
    public Result<Map<String, Object>> ship(@PathVariable Long id, @RequestBody Map<String, String> body) {
        UserContext.requireRole("operator");
        return Result.ok(deliveryService.ship(id, body.get("trackingNo"),
                body.get("expressCompany"), body.get("address")));
    }

    /** 认养人确认签收 */
    @PutMapping("/{id}/receive")
    @OpLog(module = "寄送管理", action = "确认签收")
    public Result<Map<String, Object>> receive(@PathVariable Long id) {
        return Result.ok(deliveryService.receive(id));
    }

    @PostMapping
    @OpLog(module = "寄送管理", action = "新增寄送批次")
    public Result<Delivery> add(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("operator");
        return Result.ok(deliveryService.create(body));
    }
}
