package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.Adoption;
import com.tea.garden.entity.Delivery;
import com.tea.garden.entity.SysUser;
import com.tea.garden.mapper.AdoptionMapper;
import com.tea.garden.mapper.DeliveryMapper;
import com.tea.garden.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 寄送：按季寄茶、回填单号、签收（需求文档 3.3 寄送管理） */
@Service
public class DeliveryService {

    @Autowired private DeliveryMapper deliveryMapper;
    @Autowired private AdoptionMapper adoptionMapper;
    @Autowired private SysUserMapper userMapper;

    public PageResult<Map<String, Object>> page(int page, int size, Integer status, String season,
                                                String keyword) {
        QueryWrapper<Delivery> w = new QueryWrapper<>();
        if (status != null) w.eq("status", status);
        if (season != null && !season.isEmpty()) w.eq("season", season);
        if (keyword != null && !keyword.isEmpty()) {
            w.and(x -> x.like("tracking_no", keyword).or().like("address", keyword));
        }
        w.orderByAsc("status").orderByDesc("id");
        Page<Delivery> p = deliveryMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Delivery d : p.getRecords()) rows.add(view(d));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 认养人的寄送记录 */
    public List<Map<String, Object>> mine() {
        List<Long> ids = new ArrayList<>();
        for (Adoption a : adoptionMapper.selectList(new QueryWrapper<Adoption>()
                .eq("user_id", UserContext.id()))) {
            ids.add(a.getId());
        }
        if (ids.isEmpty()) return new ArrayList<>();
        List<Map<String, Object>> list = new ArrayList<>();
        for (Delivery d : deliveryMapper.selectList(new QueryWrapper<Delivery>()
                .in("adoption_id", ids).orderByDesc("id"))) {
            list.add(view(d));
        }
        return list;
    }

    /** 回填快递单号并发货：0 待寄 → 1 已寄 */
    @Transactional
    public Map<String, Object> ship(Long id, String trackingNo, String company, String address) {
        Delivery d = deliveryMapper.selectById(id);
        if (d == null) throw new BizException(404, "寄送记录不存在");
        if (d.getStatus() != null && d.getStatus() != 0) throw new BizException("该批次已寄出，不能重复发货");
        if (trackingNo == null || trackingNo.trim().isEmpty()) throw new BizException("请填写快递单号");
        Delivery upd = new Delivery();
        upd.setId(id);
        upd.setTrackingNo(trackingNo.trim());
        upd.setExpressCompany(company == null || company.isEmpty() ? "顺丰速运" : company);
        if (address != null && !address.trim().isEmpty()) upd.setAddress(address.trim());
        upd.setSendTime(LocalDateTime.now());
        upd.setStatus(1);
        deliveryMapper.updateById(upd);
        return view(deliveryMapper.selectById(id));
    }

    /** 认养人确认签收：1 已寄 → 2 已签收 */
    @Transactional
    public Map<String, Object> receive(Long id) {
        Delivery d = deliveryMapper.selectById(id);
        if (d == null) throw new BizException(404, "寄送记录不存在");
        Adoption a = adoptionMapper.selectById(d.getAdoptionId());
        if (a == null) throw new BizException(404, "认养记录不存在");
        if (UserContext.isAdopter() && !a.getUserId().equals(UserContext.id())) {
            throw new BizException(403, "只能确认自己的寄送");
        }
        if (d.getStatus() == null || d.getStatus() != 1) throw new BizException("该批次尚未寄出");
        Delivery upd = new Delivery();
        upd.setId(id);
        upd.setStatus(2);
        deliveryMapper.updateById(upd);
        return view(deliveryMapper.selectById(id));
    }

    /** 新增一个寄送批次（运营在认养详情里补寄） */
    @Transactional
    public Delivery create(Map<String, Object> body) {
        Long adoptionId = Long.valueOf(String.valueOf(body.get("adoptionId")));
        Adoption a = adoptionMapper.selectById(adoptionId);
        if (a == null) throw new BizException(404, "认养记录不存在");
        String season = body.get("season") == null ? "" : String.valueOf(body.get("season")).trim();
        if (season.isEmpty()) throw new BizException("请选择季节");
        Object w = body.get("weight");
        if (w == null) throw new BizException("请填写重量");
        Delivery d = new Delivery();
        d.setAdoptionId(adoptionId);
        d.setSeason(season);
        d.setWeight(new java.math.BigDecimal(String.valueOf(w)));
        d.setStatus(0);
        if (body.get("address") != null) d.setAddress(String.valueOf(body.get("address")));
        deliveryMapper.insert(d);
        return d;
    }

    public Map<String, Object> view(Delivery d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("adoptionId", d.getAdoptionId());
        Adoption a = adoptionMapper.selectById(d.getAdoptionId());
        m.put("adoptNo", a == null ? "-" : a.getAdoptNo());
        if (a != null) {
            SysUser u = userMapper.selectById(a.getUserId());
            m.put("userName", u == null ? "-" : u.getRealName());
            m.put("userPhone", u == null ? null : u.getPhone());
            m.put("plotIds", a.getPlotIds());
        }
        m.put("season", d.getSeason());
        m.put("weight", d.getWeight());
        m.put("trackingNo", d.getTrackingNo());
        m.put("expressCompany", d.getExpressCompany());
        m.put("address", d.getAddress());
        m.put("sendTime", d.getSendTime());
        m.put("status", d.getStatus());
        m.put("statusText", AdoptionService.deliveryText(d.getStatus()));
        m.put("createTime", d.getCreateTime());
        return m;
    }
}
