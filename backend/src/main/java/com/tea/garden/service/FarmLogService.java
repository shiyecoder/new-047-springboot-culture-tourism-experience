package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.FarmLog;
import com.tea.garden.entity.SysUser;
import com.tea.garden.entity.TeaPlot;
import com.tea.garden.mapper.FarmLogMapper;
import com.tea.garden.mapper.SysUserMapper;
import com.tea.garden.mapper.TeaPlotMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 农事记录：茶农上传、运营查看、认养人读取生长动态。
 * 规则：每块地每月至少 2 条（需求文档 3.4 第 2 条），不足的工作台会列出来。
 */
@Service
public class FarmLogService {

    @Autowired private FarmLogMapper logMapper;
    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private SysUserMapper userMapper;

    public PageResult<Map<String, Object>> page(int page, int size, Long plotId, Integer stage,
                                                Long farmerId, String month) {
        QueryWrapper<FarmLog> w = new QueryWrapper<>();
        if (plotId != null) w.eq("plot_id", plotId);
        if (stage != null) w.eq("stage", stage);
        if (farmerId != null) w.eq("operator_id", farmerId);
        if (month != null && !month.isEmpty()) {
            LocalDate start = LocalDate.parse(month + "-01");
            w.ge("log_date", start).lt("log_date", start.plusMonths(1));
        }
        w.orderByDesc("log_date").orderByDesc("id");
        Page<FarmLog> p = logMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (FarmLog f : p.getRecords()) rows.add(view(f));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 茶农视角：只看自己地块上的记录 */
    public PageResult<Map<String, Object>> mine(Long farmerId, int page, int size, Integer stage) {
        return page(page, size, null, stage, farmerId, null);
    }

    /** 某地块的记录时间线（认养人看生长动态用） */
    public List<Map<String, Object>> byPlot(Long plotId) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (FarmLog f : logMapper.selectList(new QueryWrapper<FarmLog>()
                .eq("plot_id", plotId).orderByDesc("log_date").orderByDesc("id"))) {
            list.add(view(f));
        }
        return list;
    }

    /** 最近的 N 条动态（门户首页） */
    public List<Map<String, Object>> recent(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (FarmLog f : logMapper.selectList(new QueryWrapper<FarmLog>()
                .orderByDesc("log_date").orderByDesc("id").last("limit " + limit))) {
            list.add(view(f));
        }
        return list;
    }

    @Transactional
    public FarmLog create(Map<String, Object> body) {
        Long plotId = body.get("plotId") == null ? null : Long.valueOf(String.valueOf(body.get("plotId")));
        if (plotId == null) throw new BizException("请选择地块");
        TeaPlot plot = plotMapper.selectById(plotId);
        if (plot == null) throw new BizException(404, "地块不存在");
        if (UserContext.isFarmer() && !UserContext.id().equals(plot.getFarmerId())) {
            throw new BizException(403, "只能为自己负责的地块上传记录");
        }
        Integer stage = body.get("stage") == null ? null : Integer.parseInt(String.valueOf(body.get("stage")));
        if (stage == null || stage < 1 || stage > 4) throw new BizException("请选择农事节点");
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content")).trim();
        if (content.isEmpty()) throw new BizException("请填写本次作业内容");
        if (content.length() > 500) throw new BizException("记录内容不能超过 500 字");

        Object images = body.get("images");
        String img = "";
        if (images instanceof List) {
            List<?> l = (List<?>) images;
            List<String> ss = new ArrayList<>();
            for (Object o : l) {
                String s = String.valueOf(o).trim();
                // 只接受本站相对路径，避免把外链写进库里（硬性要求 1）
                if (!s.isEmpty() && s.startsWith("/uploads/")) ss.add(s);
            }
            img = String.join(",", ss);
        } else if (images != null) {
            img = String.valueOf(images);
        }

        FarmLog f = new FarmLog();
        f.setPlotId(plotId);
        f.setStage(stage);
        f.setContent(content);
        f.setImages(img);
        Object dateObj = body.get("logDate");
        f.setLogDate(dateObj == null || String.valueOf(dateObj).isEmpty()
                ? LocalDate.now() : LocalDate.parse(String.valueOf(dateObj).substring(0, 10)));
        f.setOperatorId(UserContext.id());
        logMapper.insert(f);
        return f;
    }

    public void remove(Long id) {
        FarmLog f = logMapper.selectById(id);
        if (f == null) throw new BizException(404, "记录不存在");
        if (UserContext.isFarmer() && !UserContext.id().equals(f.getOperatorId())) {
            throw new BizException(403, "只能删除自己上传的记录");
        }
        logMapper.deleteById(id);
    }

    /** 本月记录不足的地块（茶农工作台、运营看板共用） */
    public List<Map<String, Object>> insufficient(int min, Long farmerId) {
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        QueryWrapper<TeaPlot> pw = new QueryWrapper<>();
        if (farmerId != null) {
            // 茶农口径：他负责的每一块地都要记录（停用的除外），不限于已认养地块
            pw.eq("farmer_id", farmerId).ne("status", 2);
        } else {
            // 运营口径：只看已认养地块，用于计算本月记录覆盖率
            pw.eq("status", 1);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (TeaPlot t : plotMapper.selectList(pw.orderByAsc("plot_no"))) {
            int c = Math.toIntExact(logMapper.selectCount(new QueryWrapper<FarmLog>()
                    .eq("plot_id", t.getId()).ge("log_date", first).lt("log_date", first.plusMonths(1))));
            if (c >= min) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("plotId", t.getId());
            m.put("plotNo", t.getPlotNo());
            m.put("variety", t.getVariety());
            m.put("location", t.getLocation());
            m.put("monthLogs", c);
            FarmLog last = logMapper.selectOne(new QueryWrapper<FarmLog>()
                    .eq("plot_id", t.getId()).orderByDesc("log_date").last("limit 1"));
            m.put("lastDate", last == null ? null : last.getLogDate());
            m.put("lastStage", last == null ? null : AdoptionService.stageText(last.getStage()));
            list.add(m);
        }
        return list;
    }

    public Map<String, Object> view(FarmLog f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("plotId", f.getPlotId());
        TeaPlot t = plotMapper.selectById(f.getPlotId());
        m.put("plotNo", t == null ? "-" : t.getPlotNo());
        m.put("location", t == null ? null : t.getLocation());
        m.put("variety", t == null ? null : t.getVariety());
        m.put("stage", f.getStage());
        m.put("stageText", AdoptionService.stageText(f.getStage()));
        m.put("content", f.getContent());
        m.put("images", f.getImages());
        m.put("logDate", f.getLogDate());
        m.put("operatorId", f.getOperatorId());
        SysUser u = userMapper.selectById(f.getOperatorId());
        m.put("operatorName", u == null ? "-" : u.getRealName());
        m.put("createTime", f.getCreateTime());
        return m;
    }
}
