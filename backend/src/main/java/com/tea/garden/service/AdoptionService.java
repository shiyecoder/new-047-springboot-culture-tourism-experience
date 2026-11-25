package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.*;
import com.tea.garden.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 认养：下单、地块分配、证书、续费提醒。
 *
 * 关键业务规则（需求文档 3.4）：
 * 1) 同一地块同一年度只能被一人认养 —— 分配时只从 status=0 的地块里取，并在落库前二次校验；
 * 3) 认养到期前 30 天推送续费 —— renewReminders 按 end_date 与今天的差值筛。
 */
@Service
public class AdoptionService {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Autowired private AdoptionMapper adoptionMapper;
    @Autowired private AdoptPackageMapper packageMapper;
    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private FarmLogMapper farmLogMapper;
    @Autowired private DeliveryMapper deliveryMapper;

    @Value("${app.renew-remind-days:30}")
    private int renewDays;

    /**
     * 认养下单：按套餐地块数从可认养地块中顺序分配，生成认养号与证书号，
     * 同时把地块置为已认养、按季生成待寄记录（需求文档 1.4 第 2、5 步）。
     */
    @Transactional
    public Map<String, Object> create(Long userId, Long packageId) {
        AdoptPackage pkg = packageMapper.selectById(packageId);
        if (pkg == null) throw new BizException(404, "套餐不存在");
        if (pkg.getStatus() == null || pkg.getStatus() != 1) throw new BizException("该套餐已下架");

        // 同一人同一套餐在有效期内不重复下单，避免误点两次占用两批地块
        Long dup = adoptionMapper.selectCount(new QueryWrapper<Adoption>()
                .eq("user_id", userId).eq("package_id", packageId).eq("status", 1));
        if (dup != null && dup > 0) throw new BizException("你已有该套餐在生效中，到期后再认养新的一份");

        List<TeaPlot> free = plotMapper.selectList(new QueryWrapper<TeaPlot>()
                .eq("status", 0).orderByAsc("plot_no").last("limit " + pkg.getPlotCount()));
        if (free.size() < pkg.getPlotCount()) {
            throw new BizException("当前可认养地块不足，仅剩 " + free.size() + " 块，请选择更小的套餐");
        }

        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(364);

        // 二次校验：同年内该地块不得已有生效认养（防止并发下两人拿到同一块地）
        List<String> nos = new ArrayList<>();
        for (TeaPlot t : free) {
            Long used = countActiveByPlot(t.getPlotNo());
            if (used != null && used > 0) throw new BizException("地块 " + t.getPlotNo() + " 刚被他人认养，请重试");
            nos.add(t.getPlotNo());
        }

        Adoption a = new Adoption();
        long seq = adoptionMapper.selectCount(null) + 1;
        a.setAdoptNo("AD" + start.format(YMD) + String.format("%04d", seq));
        a.setCertificateNo("TSC-" + start.getYear() + "-" + String.format("%03d", seq));
        a.setPackageId(packageId);
        a.setUserId(userId);
        a.setPlotIds(String.join(",", nos));
        a.setStartDate(start);
        a.setEndDate(end);
        a.setStatus(1);
        a.setAmount(pkg.getPrice());
        a.setPayTime(LocalDateTime.now());
        adoptionMapper.insert(a);

        for (TeaPlot t : free) {
            TeaPlot upd = new TeaPlot();
            upd.setId(t.getId());
            upd.setStatus(1);
            plotMapper.updateById(upd);
        }

        // 按季生成寄送记录：明前、雨前两季（需求文档 1.4 第 5 步）
        int[] weights = splitWeight(pkg.getYearOutput(), pkg.getPlotCount());
        String[] seasons = {"明前", "雨前"};
        for (int i = 0; i < seasons.length; i++) {
            Delivery d = new Delivery();
            d.setAdoptionId(a.getId());
            d.setSeason(seasons[i]);
            d.setWeight(new BigDecimal(weights[i]));
            d.setStatus(0);
            deliveryMapper.insert(d);
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("adoptNo", a.getAdoptNo());
        r.put("certificateNo", a.getCertificateNo());
        r.put("plotIds", a.getPlotIds());
        r.put("startDate", a.getStartDate());
        r.put("endDate", a.getEndDate());
        r.put("amount", a.getAmount());
        return r;
    }

    /** 有效认养里有多少条占用了这块地 */
    public Long countActiveByPlot(String plotNo) {
        return adoptionMapper.selectCount(new QueryWrapper<Adoption>()
                .eq("status", 1)
                .apply("FIND_IN_SET({0}, plot_ids)", plotNo));
    }

    /** 年限产字符串（如 "6 斤"）按两季拆分，取不到数字时按地块数兜底 */
    private int[] splitWeight(String yearOutput, int plotCount) {
        int total = plotCount * 2;
        if (yearOutput != null) {
            String num = yearOutput.replaceAll("[^0-9]", "");
            if (!num.isEmpty()) total = Integer.parseInt(num);
        }
        int first = Math.max(1, total / 2);
        int second = Math.max(1, total - first);
        return new int[]{first, second};
    }

    public PageResult<Map<String, Object>> page(int page, int size, String keyword, Long packageId,
                                                Integer status, boolean endingSoon) {
        QueryWrapper<Adoption> w = new QueryWrapper<>();
        if (packageId != null) w.eq("package_id", packageId);
        if (status != null) w.eq("status", status);
        if (endingSoon) {
            w.eq("status", 1).between("end_date", LocalDate.now(),
                    LocalDate.now().plusDays(renewDays));
        }
        if (keyword != null && !keyword.isEmpty()) {
            List<Long> uids = new ArrayList<>();
            for (SysUser u : userMapper.selectList(new QueryWrapper<SysUser>()
                    .like("real_name", keyword).or().like("username", keyword))) {
                uids.add(u.getId());
            }
            w.and(x -> {
                x.like("adopt_no", keyword);
                if (!uids.isEmpty()) x.or().in("user_id", uids);
            });
        }
        w.orderByDesc("create_time");
        Page<Adoption> p = adoptionMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Adoption a : p.getRecords()) rows.add(view(a, true));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 我的认养（认养人端） */
    public PageResult<Map<String, Object>> mine(Long userId, int page, int size) {
        Page<Adoption> p = adoptionMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<Adoption>().eq("user_id", userId).orderByDesc("create_time"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Adoption a : p.getRecords()) rows.add(view(a, true));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Adoption get(Long id) {
        Adoption a = adoptionMapper.selectById(id);
        if (a == null) throw new BizException(404, "认养记录不存在");
        return a;
    }

    /** 详情：认养 + 套餐 + 地块 + 生长记录 + 寄送 */
    public Map<String, Object> detail(Long id) {
        Adoption a = get(id);
        if (UserContext.isAdopter() && !a.getUserId().equals(UserContext.id())) {
            throw new BizException(403, "只能查看自己的认养");
        }
        Map<String, Object> m = view(a, true);
        List<Map<String, Object>> logs = new ArrayList<>();
        for (String no : a.getPlotIds().split(",")) {
            TeaPlot t = plotMapper.selectOne(new QueryWrapper<TeaPlot>().eq("plot_no", no.trim()));
            if (t == null) continue;
            for (FarmLog f : farmLogMapper.selectList(new QueryWrapper<FarmLog>()
                    .eq("plot_id", t.getId()).orderByDesc("log_date").last("limit 10"))) {
                Map<String, Object> l = new LinkedHashMap<>();
                l.put("id", f.getId());
                l.put("plotNo", t.getPlotNo());
                l.put("stage", f.getStage());
                l.put("stageText", stageText(f.getStage()));
                l.put("content", f.getContent());
                l.put("images", f.getImages());
                l.put("logDate", f.getLogDate());
                SysUser op = userMapper.selectById(f.getOperatorId());
                l.put("operatorName", op == null ? "-" : op.getRealName());
                logs.add(l);
            }
        }
        logs.sort((x, y) -> String.valueOf(y.get("logDate")).compareTo(String.valueOf(x.get("logDate"))));
        m.put("logs", logs);
        m.put("deliveries", deliveries(a.getId()));
        return m;
    }

    public List<Map<String, Object>> deliveries(Long adoptionId) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Delivery d : deliveryMapper.selectList(new QueryWrapper<Delivery>()
                .eq("adoption_id", adoptionId).orderByAsc("id"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("season", d.getSeason());
            m.put("weight", d.getWeight());
            m.put("trackingNo", d.getTrackingNo());
            m.put("expressCompany", d.getExpressCompany());
            m.put("address", d.getAddress());
            m.put("sendTime", d.getSendTime());
            m.put("status", d.getStatus());
            m.put("statusText", deliveryText(d.getStatus()));
            list.add(m);
        }
        return list;
    }

    /** 到期前 N 天需要续费提醒的认养（需求文档 3.4 第 3 条） */
    public List<Map<String, Object>> renewReminders() {
        List<Map<String, Object>> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Adoption a : adoptionMapper.selectList(new QueryWrapper<Adoption>()
                .eq("status", 1)
                .between("end_date", today, today.plusDays(renewDays))
                .orderByAsc("end_date"))) {
            Map<String, Object> m = view(a, true);
            m.put("daysLeft", ChronoUnit.DAYS.between(today, a.getEndDate()));
            list.add(m);
        }
        return list;
    }

    /** 认养视图：套餐名、认养人、地块列表、剩余天数、农事覆盖 */
    public Map<String, Object> view(Adoption a, boolean withPlots) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("adoptNo", a.getAdoptNo());
        m.put("packageId", a.getPackageId());
        AdoptPackage pkg = packageMapper.selectById(a.getPackageId());
        m.put("packageName", pkg == null ? "-" : pkg.getName());
        m.put("cover", pkg == null ? null : pkg.getCover());
        m.put("userId", a.getUserId());
        SysUser u = userMapper.selectById(a.getUserId());
        m.put("userName", u == null ? "-" : u.getRealName());
        m.put("userPhone", u == null ? null : u.getPhone());
        m.put("plotIds", a.getPlotIds());
        m.put("startDate", a.getStartDate());
        m.put("endDate", a.getEndDate());
        m.put("status", a.getStatus());
        m.put("statusText", a.getStatus() != null && a.getStatus() == 2 ? "已到期" : "生效中");
        m.put("amount", a.getAmount());
        m.put("payTime", a.getPayTime());
        m.put("certificateNo", a.getCertificateNo());
        m.put("createTime", a.getCreateTime());
        long days = ChronoUnit.DAYS.between(LocalDate.now(), a.getEndDate());
        m.put("daysLeft", days);
        if (withPlots) {
            List<Map<String, Object>> plots = new ArrayList<>();
            int logCount = 0;
            for (String no : a.getPlotIds().split(",")) {
                TeaPlot t = plotMapper.selectOne(new QueryWrapper<TeaPlot>().eq("plot_no", no.trim()));
                if (t == null) continue;
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("plotNo", t.getPlotNo());
                pm.put("area", t.getArea());
                pm.put("variety", t.getVariety());
                pm.put("altitude", t.getAltitude());
                pm.put("location", t.getLocation());
                pm.put("image", t.getImage());
                pm.put("monthLogs", monthLogs(t.getId()));
                logCount += monthLogs(t.getId());
                plots.add(pm);
            }
            m.put("plots", plots);
            // 本月农事记录总量：低于"地块数×2"就算记录不足，前端标黄提示
            m.put("monthLogTotal", logCount);
            m.put("logEnough", logCount >= plots.size() * 2);
        }
        return m;
    }

    private int monthLogs(Long plotId) {
        LocalDate first = LocalDate.now().withDayOfMonth(1);
        return Math.toIntExact(farmLogMapper.selectCount(new QueryWrapper<FarmLog>()
                .eq("plot_id", plotId).ge("log_date", first).lt("log_date", first.plusMonths(1))));
    }

    public static String stageText(Integer s) {
        if (s == null) return "农事";
        switch (s) {
            case 1: return "施肥";
            case 2: return "修剪";
            case 3: return "采摘";
            case 4: return "制茶";
            default: return "农事";
        }
    }

    public static String deliveryText(Integer s) {
        if (s == null) return "待寄";
        switch (s) {
            case 1: return "已寄出";
            case 2: return "已签收";
            default: return "待寄";
        }
    }
}
