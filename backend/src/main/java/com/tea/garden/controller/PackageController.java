package com.tea.garden.controller;


import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.AdoptPackage;
import com.tea.garden.mapper.AdoptPackageMapper;
import com.tea.garden.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 认养套餐（需求文档 5.3 GET /api/package/list） */
@RestController
@RequestMapping("/api/package")
public class PackageController {

    @Autowired private PackageService packageService;
    @Autowired private AdoptPackageMapper packageMapper;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Integer status) {
        return Result.ok(packageService.page(page, size, keyword, status));
    }

    /** 在售套餐（门户） */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(packageService.onSale());
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(packageService.detail(id));
    }

    @PostMapping
    @OpLog(module = "认养套餐", action = "新增套餐")
    public Result<AdoptPackage> add(@RequestBody AdoptPackage body) {
        UserContext.requireRole("operator");
        return Result.ok(packageService.save(body));
    }

    @PutMapping("/{id}")
    @OpLog(module = "认养套餐", action = "修改套餐")
    public Result<AdoptPackage> update(@PathVariable Long id, @RequestBody AdoptPackage body) {
        UserContext.requireRole("operator");
        body.setId(id);
        return Result.ok(packageService.save(body));
    }

    @PutMapping("/{id}/status")
    @OpLog(module = "认养套餐", action = "套餐上下架")
    public Result<Void> status(@PathVariable Long id, @RequestParam Integer status) {
        UserContext.requireRole("operator");
        AdoptPackage p = new AdoptPackage();
        p.setId(id);
        p.setStatus(status);
        packageMapper.updateById(p);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "认养套餐", action = "删除套餐")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator");
        packageMapper.deleteById(id);
        return Result.ok();
    }
}
