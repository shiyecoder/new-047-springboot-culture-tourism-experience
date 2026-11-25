package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.*;
import com.tea.garden.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 统计：运营看板 6 个 KPI + 6 组图表，以及三种角色各自的工作台数字。
 *
 * 数据量在演示规模（百级），这里统一「一次取数 + 内存聚合」，避免为每张图写一条聚合 SQL；
 * 真实生产应改为按月的物化统计表，此处的取舍在 02-consistency.md 里有说明。
 */
@Service
public class StatService {

    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy-MM");

    @Autowired private AdoptionMapper adoptionMapper;
    @Autowired private AdoptPackageMapper packageMapper;
    @Autowired private TeaPlotMapper plotMapper;
    @Autowired private FarmLogMapper farmLogMapper;
    @Autowired private DeliveryMapper deliveryMapper;
    @Autowired private TeaBookingMapper bookingMapper;
    @Autowired private TeaCourseMapper courseMapper;
    @Autowired private SysUserMapper userMapper;

    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        List<TeaPlot> plots = plotMapper.selectList(null);
        List<Adoption> adoptions = adoptionMapper.selectList(null);
        List<Delivery> deliveries = deliveryMapper.selectList(null);
        List<TeaBooking> bookings = bookingMapper.selectList(null);
        List<FarmLog> logs = farmLogMapper.selectList(null);

        int adoptedPlots = 0, freePlots = 0, stopped = 0;
        for (TeaPlot p : plots) {
            if (p.getStatus() != null && p.getStatus() == 1) adoptedPlots++;
            else if (p.getStatus() != null && p.getStatus() == 2) stopped++;
            else freePlots++;
        }

        BigDecimal seasonAmount = BigDecimal.ZERO;
        int endingSoon = 0, pendingDeliver = 0;
        for (Adoption a : adoptions) {
            if (a.getStatus() != null && a.getStatus() == 1) {
                if (a.getCreateTime() != null && a.getCreateTime().toLocalDate().isAfter(today.minusMonths(6))) {
                    seasonAmount = seasonAmount.add(a.getAmount() == null ? BigDecimal.ZERO : a.getAmount());
                }
                long days = java.time.temporal.ChronoUnit.DAYS.between(today, a.getEndDate());
                if (days >= 0 && days <= 30) endingSoon++;
            }
        }
        for (Delivery d : deliveries) {
            if (d.getStatus() == null || d.getStatus() == 0) pendingDeliver++;
        }

        int todayBookings = 0, todayPeople = 0, pendingVerify = 0;
        for (TeaBooking b : bookings) {
            if (b.getVisitDate() != null && b.getVisitDate().isEqual(today)) {
                todayBookings++;
                todayPeople += b.getPeopleCount() == null ? 0 : b.getPeopleCount();
            }
            if (b.getStatus() != null && b.getStatus() == 0
                    && b.getVisitDate() != null && !b.getVisitDate().isBefore(today)) {
                pendingVerify++;
            }
        }

        // 本月农事记录覆盖率：有 ≥2 条记录的地块 / 已认养地块（需求文档 3.4 第 2 条）
        LocalDate first = today.withDayOfMonth(1);
        Map<Long, Integer> monthCount = new HashMap<>();
        for (FarmLog f : logs) {
            if (f.getLogDate() != null && !f.getLogDate().isBefore(first)) {
                monthCount.merge(f.getPlotId(), 1, Integer::sum);
            }
        }
        int enough = 0, weak = 0;
        for (TeaPlot p : plots) {
            if (p.getStatus() != null && p.getStatus() == 1) {
                if (monthCount.getOrDefault(p.getId(), 0) >= 2) enough++;
                else weak++;
            }
        }
        int coverage = adoptedPlots == 0 ? 100 : Math.round(enough * 100f / adoptedPlots);

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("adoptedPlots", adoptedPlots);
        kpi.put("freePlots", freePlots);
        kpi.put("stoppedPlots", stopped);
        kpi.put("plotUseRate", plots.isEmpty() ? 0 : Math.round(adoptedPlots * 100f / plots.size()));
        kpi.put("seasonAmount", seasonAmount);
        kpi.put("pendingDeliver", pendingDeliver);
        kpi.put("todayBookings", todayBookings);
        kpi.put("todayPeople", todayPeople);
        kpi.put("pendingVerify", pendingVerify);
        kpi.put("endingSoon", endingSoon);
        kpi.put("coverage", coverage);
        kpi.put("weakPlots", weak);
        kpi.put("activeAdoptions", (int) adoptions.stream()
                .filter(a -> a.getStatus() != null && a.getStatus() == 1).count());

        // 图 1：近 6 月认养金额
        List<String> months = new ArrayList<>();
        List<BigDecimal> monthAmount = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            LocalDate m = today.minusMonths(i).withDayOfMonth(1);
            months.add(m.format(YM));
            BigDecimal sum = BigDecimal.ZERO;
            for (Adoption a : adoptions) {
                if (a.getPayTime() == null) continue;
                if (a.getPayTime().toLocalDate().withDayOfMonth(1).equals(m)) {
                    sum = sum.add(a.getAmount() == null ? BigDecimal.ZERO : a.getAmount());
                }
            }
            monthAmount.add(sum);
        }

        // 图 2：套餐认养占比
        Map<String, Integer> pkgCount = new LinkedHashMap<>();
        for (AdoptPackage p : packageMapper.selectList(null)) pkgCount.put(p.getName(), 0);
        for (Adoption a : adoptions) {
            if (a.getStatus() == null || a.getStatus() != 1) continue;
            AdoptPackage p = packageMapper.selectById(a.getPackageId());
            if (p != null) pkgCount.merge(p.getName(), 1, Integer::sum);
        }
        List<Map<String, Object>> pkgPie = new ArrayList<>();
        for (Map.Entry<String, Integer> e : pkgCount.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", e.getKey());
            m.put("value", e.getValue());
            pkgPie.add(m);
        }

        // 图 3：农事节点分布
        String[] stageNames = {"施肥", "修剪", "采摘", "制茶"};
        int[] stageCount = new int[4];
        for (FarmLog f : logs) {
            if (f.getStage() != null && f.getStage() >= 1 && f.getStage() <= 4) stageCount[f.getStage() - 1]++;
        }
        List<Map<String, Object>> stageBar = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", stageNames[i]);
            m.put("value", stageCount[i]);
            stageBar.add(m);
        }

        // 图 4：近 14 天预约人数趋势
        List<String> days = new ArrayList<>();
        List<Integer> dayPeople = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            days.add(d.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd")));
            int n = 0;
            for (TeaBooking b : bookings) {
                if (b.getVisitDate() != null && b.getVisitDate().isEqual(d)
                        && (b.getStatus() == null || b.getStatus() != 2)) {
                    n += b.getPeopleCount() == null ? 0 : b.getPeopleCount();
                }
            }
            dayPeople.add(n);
        }

        // 图 5：寄送批次状态
        int d0 = 0, d1 = 0, d2 = 0;
        for (Delivery d : deliveries) {
            if (d.getStatus() == null || d.getStatus() == 0) d0++;
            else if (d.getStatus() == 1) d1++;
            else d2++;
        }
        List<Map<String, Object>> delivBar = new ArrayList<>();
        delivBar.add(item("待寄", d0));
        delivBar.add(item("已寄出", d1));
        delivBar.add(item("已签收", d2));

        // 图 6：各片区认养状态
        Map<String, int[]> byLoc = new LinkedHashMap<>();
        for (TeaPlot p : plots) {
            String loc = p.getLocation() == null ? "未分区" : p.getLocation();
            int[] v = byLoc.computeIfAbsent(loc, k -> new int[2]);
            if (p.getStatus() != null && p.getStatus() == 1) v[0]++;
            else v[1]++;
        }
        List<String> locNames = new ArrayList<>(byLoc.keySet());
        List<Integer> locAdopted = new ArrayList<>();
        List<Integer> locFree = new ArrayList<>();
        for (String k : locNames) {
            locAdopted.add(byLoc.get(k)[0]);
            locFree.add(byLoc.get(k)[1]);
        }

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("months", months);
        charts.put("monthAmount", monthAmount);
        charts.put("packagePie", pkgPie);
        charts.put("stageBar", stageBar);
        charts.put("days", days);
        charts.put("dayPeople", dayPeople);
        charts.put("deliveryBar", delivBar);
        charts.put("locations", locNames);
        charts.put("locAdopted", locAdopted);
        charts.put("locFree", locFree);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("kpi", kpi);
        r.put("charts", charts);
        r.put("updatedAt", LocalDateTime.now());
        return r;
    }

    private Map<String, Object> item(String name, int value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("value", value);
        return m;
    }

    /** 三种角色各自的待办数字（顶栏与角标用） */
    public Map<String, Object> workbench() {
        Map<String, Object> m = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        if (UserContext.isFarmer()) {
            List<TeaPlot> mine = plotMapper.selectList(new QueryWrapper<TeaPlot>()
                    .eq("farmer_id", UserContext.id()));
            // 待补记录按「我负责的全部地块（停用除外）」算，和 /api/farm-log/insufficient 同一口径
            List<TeaPlot> owned = new ArrayList<>();
            int weak = 0, monthLogs = 0;
            LocalDate first = today.withDayOfMonth(1);
            for (TeaPlot p : mine) {
                if (p.getStatus() != null && p.getStatus() == 2) continue;
                owned.add(p);
                int c = Math.toIntExact(farmLogMapper.selectCount(new QueryWrapper<FarmLog>()
                        .eq("plot_id", p.getId())
                        .ge("log_date", first).lt("log_date", first.plusMonths(1))));
                monthLogs += c;
                if (c < 2) weak++;
            }
            m.put("myPlots", mine.size());
            m.put("activePlots", owned.size());
            m.put("weakPlots", weak);
            m.put("monthLogs", monthLogs);
            m.put("adoptedPlots", mine.stream()
                    .filter(p -> p.getStatus() != null && p.getStatus() == 1).count());
            return m;
        }

        if (UserContext.isOperator()) {
            int pendingVerify = Math.toIntExact(bookingMapper.selectCount(new QueryWrapper<TeaBooking>()
                    .eq("status", 0).ge("visit_date", today)));
            int pendingShip = Math.toIntExact(deliveryMapper.selectCount(new QueryWrapper<Delivery>()
                    .eq("status", 0)));
            int endingSoon = Math.toIntExact(adoptionMapper.selectCount(new QueryWrapper<Adoption>()
                    .eq("status", 1)
                    .between("end_date", today, today.plusDays(30))));
            int todayBookings = Math.toIntExact(bookingMapper.selectCount(new QueryWrapper<TeaBooking>()
                    .eq("visit_date", today).ne("status", 2)));
            m.put("pendingVerify", pendingVerify);
            m.put("pendingShip", pendingShip);
            m.put("pendingDeliver", pendingShip);
            m.put("endingSoon", endingSoon);
            m.put("todaySlots", todayBookings);
            m.put("todayBookings", todayBookings);
            return m;
        }

        // 认养人：我的认养数、最近预约、待收茶叶
        List<Adoption> mine = adoptionMapper.selectList(new QueryWrapper<Adoption>()
                .eq("user_id", UserContext.id()).eq("status", 1));
        int pendingDeliver = 0;
        for (Adoption a : mine) {
            pendingDeliver += Math.toIntExact(deliveryMapper.selectCount(new QueryWrapper<Delivery>()
                    .eq("adoption_id", a.getId()).eq("status", 0)));
        }
        int upcoming = Math.toIntExact(bookingMapper.selectCount(new QueryWrapper<TeaBooking>()
                .eq("user_id", UserContext.id()).eq("status", 0).ge("visit_date", today)));
        m.put("adoptions", mine.size());
        m.put("pendingDeliver", pendingDeliver);
        m.put("upcoming", upcoming);
        return m;
    }

    /** 课程统计：报名数、核销率（需求文档 5.3 /api/stat/course） */
    public Map<String, Object> courseStat(String month) {
        List<TeaBooking> all = bookingMapper.selectList(null);
        Map<String, int[]> byCourse = new LinkedHashMap<>();
        for (TeaCourse c : courseMapper.selectList(null)) byCourse.put(c.getName(), new int[3]);
        for (TeaBooking b : all) {
            if (month != null && !month.isEmpty() && b.getVisitDate() != null
                    && !b.getVisitDate().format(YM).equals(month)) continue;
            TeaCourse c = courseMapper.selectById(b.getCourseId());
            if (c == null) continue;
            int[] v = byCourse.get(c.getName());
            if (v == null) continue;
            v[0]++;
            v[1] += b.getPeopleCount() == null ? 0 : b.getPeopleCount();
            if (b.getStatus() != null && b.getStatus() == 1) v[2]++;
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, int[]> e : byCourse.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("courseName", e.getKey());
            m.put("bookings", e.getValue()[0]);
            m.put("people", e.getValue()[1]);
            m.put("verified", e.getValue()[2]);
            int total = e.getValue()[0];
            m.put("verifyRate", total == 0 ? 0 : Math.round(e.getValue()[2] * 100f / total));
            rows.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("rows", rows);
        r.put("totalUsers", userMapper.selectCount(new QueryWrapper<SysUser>().eq("role_code", "adopter")));
        return r;
    }
}
