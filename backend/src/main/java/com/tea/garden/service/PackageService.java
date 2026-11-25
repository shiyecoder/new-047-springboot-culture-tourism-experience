package com.tea.garden.service;


import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.entity.AdoptPackage;
import com.tea.garden.mapper.AdoptPackageMapper;
import com.tea.garden.mapper.AdoptionMapper;
import com.tea.garden.mapper.TeaPlotMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/** 认养套餐：门户展示权益，后台维护价格与上下架 */
@Service
public class PackageService {

    @Autowired private AdoptPackageMapper packageMapper;
    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private AdoptionMapper adoptionMapper;

    public PageResult<Map<String, Object>> page(int page, int size, String keyword, Integer status) {
        QueryWrapper<AdoptPackage> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (status != null) w.eq("status", status);
        w.orderByAsc("price");
        Page<AdoptPackage> p = packageMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AdoptPackage k : p.getRecords()) rows.add(view(k));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门户在售套餐 */
    public List<Map<String, Object>> onSale() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AdoptPackage k : packageMapper.selectList(new QueryWrapper<AdoptPackage>()
                .eq("status", 1).orderByAsc("price"))) {
            list.add(view(k));
        }
        return list;
    }

    public AdoptPackage get(Long id) {
        AdoptPackage k = packageMapper.selectById(id);
        if (k == null) throw new BizException(404, "套餐不存在");
        return k;
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> m = view(get(id));
        m.put("adoptedCount", adoptionMapper.selectCount(new QueryWrapper<com.tea.garden.entity.Adoption>()
                .eq("package_id", id).eq("status", 1)));
        return m;
    }

    public AdoptPackage save(AdoptPackage body) {
        if (body.getName() == null || body.getName().trim().isEmpty()) throw new BizException("请填写套餐名称");
        if (body.getPlotCount() == null || body.getPlotCount() <= 0) throw new BizException("请填写包含地块数");
        if (body.getPrice() == null || body.getPrice().compareTo(BigDecimal.ZERO) <= 0) throw new BizException("请填写套餐价格");
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getRights() == null || body.getRights().isEmpty()) body.setRights("[]");
        // 权益必须是合法的 JSON 数组，落库前先校验，避免前端拿到坏数据渲染空白
        try {
            JSON.parseArray(body.getRights());
        } catch (Exception e) {
            throw new BizException("权益需为 JSON 数组，例如 [\"明前 1 斤\"]");
        }
        if (body.getId() == null) packageMapper.insert(body);
        else packageMapper.updateById(body);
        return body;
    }

    public Map<String, Object> view(AdoptPackage k) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", k.getId());
        m.put("name", k.getName());
        m.put("plotCount", k.getPlotCount());
        m.put("price", k.getPrice());
        m.put("yearOutput", k.getYearOutput());
        m.put("rights", k.getRights());
        List<String> rights = new ArrayList<>();
        try {
            rights = JSON.parseArray(k.getRights(), String.class);
        } catch (Exception ignore) { }
        m.put("rightsList", rights);
        m.put("cover", k.getCover());
        m.put("intro", k.getIntro());
        m.put("status", k.getStatus());
        m.put("createTime", k.getCreateTime());
        // 剩余可认养地块数，供门户提示"还能认养几份"
        m.put("freePlots", plotMapper.selectCount(new QueryWrapper<com.tea.garden.entity.TeaPlot>()
                .eq("status", 0)));
        return m;
    }
}
