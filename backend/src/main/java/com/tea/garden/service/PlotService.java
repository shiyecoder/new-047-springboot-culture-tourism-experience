package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.entity.FarmLog;
import com.tea.garden.entity.TeaPlot;
import com.tea.garden.entity.SysUser;
import com.tea.garden.mapper.FarmLogMapper;
import com.tea.garden.mapper.SysUserMapper;
import com.tea.garden.mapper.TeaPlotMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 茶园地块的读写。
 *
 * 地块状态只有一个口径：0 可认养 / 1 已认养 / 2 停用。
 * 状态由认养与停用动作维护，不在这里做二次推导，避免两处各判一套。
 */
@Service
public class PlotService {

    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private FarmLogMapper farmLogMapper;

    /** 管理端分页：编号/品种关键字、状态、片区 */
    public PageResult<Map<String, Object>> page(int page, int size, String keyword, Integer status, String location) {
        QueryWrapper<TeaPlot> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(x -> x.like("plot_no", keyword).or().like("variety", keyword));
        }
        if (status != null) w.eq("status", status);
        if (location != null && !location.isEmpty()) w.eq("location", location);
        w.orderByAsc("plot_no");
        Page<TeaPlot> p = plotMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TeaPlot t : p.getRecords()) rows.add(view(t));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门户可认养地块（只给 status=0） */
    public List<Map<String, Object>> available(String location, String variety) {
        QueryWrapper<TeaPlot> w = new QueryWrapper<TeaPlot>().eq("status", 0);
        if (location != null && !location.isEmpty()) w.eq("location", location);
        if (variety != null && !variety.isEmpty()) w.eq("variety", variety);
        w.orderByAsc("plot_no");
        List<Map<String, Object>> list = new ArrayList<>();
        for (TeaPlot t : plotMapper.selectList(w)) list.add(view(t));
        return list;
    }

    /** 茶农自己的地块 */
    public List<Map<String, Object>> myPlots(Long farmerId) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (TeaPlot t : plotMapper.selectList(new QueryWrapper<TeaPlot>()
                .eq("farmer_id", farmerId).orderByAsc("plot_no"))) {
            Map<String, Object> m = view(t);
            m.put("monthLogs", monthLogCount(t.getId()));
            list.add(m);
        }
        return list;
    }

    public TeaPlot get(Long id) {
        TeaPlot t = plotMapper.selectById(id);
        if (t == null) throw new BizException(404, "地块不存在");
        return t;
    }

    public Map<String, Object> detail(Long id) {
        TeaPlot t = get(id);
        Map<String, Object> m = view(t);
        m.put("monthLogs", monthLogCount(id));
        List<Map<String, Object>> logs = new ArrayList<>();
        for (FarmLog f : farmLogMapper.selectList(new QueryWrapper<FarmLog>()
                .eq("plot_id", id).orderByDesc("log_date").last("limit 8"))) {
            Map<String, Object> l = new LinkedHashMap<>();
            l.put("id", f.getId());
            l.put("stage", f.getStage());
            l.put("content", f.getContent());
            l.put("images", f.getImages());
            l.put("logDate", f.getLogDate());
            logs.add(l);
        }
        m.put("logs", logs);
        return m;
    }

    /** 本月农事记录条数：续费提醒与"待补记录"都依据它（需求文档 3.4 第 2 条） */
    public int monthLogCount(Long plotId) {
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        return Math.toIntExact(farmLogMapper.selectCount(new QueryWrapper<FarmLog>()
                .eq("plot_id", plotId)
                .ge("log_date", first)
                .lt("log_date", first.plusMonths(1))));
    }

    @Transactional
    public TeaPlot save(TeaPlot body) {
        if (body.getPlotNo() == null || body.getPlotNo().trim().isEmpty()) throw new BizException("请填写地块编号");
        if (body.getArea() == null || body.getArea().compareTo(BigDecimal.ZERO) <= 0) throw new BizException("请填写地块面积");
        if (body.getVariety() == null || body.getVariety().trim().isEmpty()) throw new BizException("请填写茶树品种");
        Long dup = plotMapper.selectCount(new QueryWrapper<TeaPlot>()
                .eq("plot_no", body.getPlotNo().trim())
                .ne(body.getId() != null, "id", body.getId()));
        if (dup != null && dup > 0) throw new BizException("地块编号已存在");
        if (body.getStatus() == null) body.setStatus(0);
        if (body.getImage() == null || body.getImage().isEmpty()) body.setImage("/uploads/seed/plot/01.jpg");
        if (body.getId() == null) plotMapper.insert(body);
        else plotMapper.updateById(body);
        return body;
    }

    /** 地块视图：带负责茶农姓名与本月记录数，前端不再二次查询 */
    public Map<String, Object> view(TeaPlot t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("plotNo", t.getPlotNo());
        m.put("area", t.getArea());
        m.put("variety", t.getVariety());
        m.put("altitude", t.getAltitude());
        m.put("location", t.getLocation());
        m.put("farmerId", t.getFarmerId());
        SysUser u = t.getFarmerId() == null ? null : userMapper.selectById(t.getFarmerId());
        m.put("farmerName", u == null ? "-" : u.getRealName());
        m.put("farmerPhone", u == null ? null : u.getPhone());
        m.put("image", t.getImage());
        m.put("status", t.getStatus());
        m.put("statusText", statusText(t.getStatus()));
        m.put("remark", t.getRemark());
        m.put("createTime", t.getCreateTime());
        return m;
    }

    public static String statusText(Integer s) {
        if (s == null) return "可认养";
        switch (s) {
            case 1: return "已认养";
            case 2: return "停用";
            default: return "可认养";
        }
    }

    public static String todayStr() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}
