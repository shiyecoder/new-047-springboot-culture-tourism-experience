package com.tea.garden.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.SysNotice;
import com.tea.garden.mapper.SysNoticeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 公告（需求文档 5.2 /api/notice/list） */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    @Autowired private SysNoticeMapper noticeMapper;

    /** 公告分页：后台看全部，门户只看已发布 */
    @GetMapping("/list")
    public Result<PageResult<SysNotice>> list(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size,
                                              @RequestParam(required = false) Integer status,
                                              @RequestParam(required = false) String keyword) {
        QueryWrapper<SysNotice> w = new QueryWrapper<>();
        boolean backOffice = UserContext.isBackOffice();
        if (!backOffice) w.eq("publish_status", 1);
        else if (status != null) w.eq("publish_status", status);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        w.orderByDesc("publish_status").orderByDesc("create_time");
        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(PageResult.of(p));
    }

    /** 门户首页取最新已发布公告 */
    @GetMapping("/latest")
    public Result<List<SysNotice>> latest() {
        return Result.ok(noticeMapper.selectList(new QueryWrapper<SysNotice>()
                .eq("publish_status", 1).orderByDesc("publish_at").last("limit 5")));
    }

    @GetMapping("/{id}")
    public Result<SysNotice> detail(@PathVariable Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) throw new BizException(404, "公告不存在");
        return Result.ok(n);
    }

    @PostMapping
    @OpLog(module = "公告管理", action = "新增公告")
    public Result<SysNotice> add(@RequestBody SysNotice body) {
        UserContext.requireRole("operator");
        if (body.getTitle() == null || body.getTitle().trim().isEmpty()) throw new BizException("请填写标题");
        if (body.getContent() == null || body.getContent().trim().isEmpty()) throw new BizException("请填写正文");
        if (body.getPublishStatus() == null) body.setPublishStatus(0);
        if (body.getPublishStatus() == 1) body.setPublishAt(LocalDateTime.now());
        body.setCreateBy(UserContext.id());
        noticeMapper.insert(body);
        return Result.ok(body);
    }

    @PutMapping("/{id}")
    @OpLog(module = "公告管理", action = "修改公告")
    public Result<Void> update(@PathVariable Long id, @RequestBody SysNotice body) {
        UserContext.requireRole("operator");
        body.setId(id);
        if (body.getPublishStatus() != null && body.getPublishStatus() == 1 && body.getPublishAt() == null) {
            body.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "公告管理", action = "删除公告")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator");
        noticeMapper.deleteById(id);
        return Result.ok();
    }
}
