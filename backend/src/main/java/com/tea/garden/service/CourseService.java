package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.entity.TeaBooking;
import com.tea.garden.entity.TeaCourse;
import com.tea.garden.mapper.TeaBookingMapper;
import com.tea.garden.mapper.TeaCourseMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 体验课程与课程日历。
 *
 * 课程不预设固定场次，而是「按天可约」：日历按 capacity 与当天已预约人数算出余位，
 * 这样采茶季每天都能开课，也避免维护一堆空档期。
 */
@Service
public class CourseService {

    @Autowired private TeaCourseMapper courseMapper;
    @Autowired private TeaBookingMapper bookingMapper;

    public PageResult<Map<String, Object>> page(int page, int size, String keyword, String season, Integer status) {
        QueryWrapper<TeaCourse> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (season != null && !season.isEmpty()) w.eq("season", season);
        if (status != null) w.eq("status", status);
        w.orderByAsc("price");
        Page<TeaCourse> p = courseMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TeaCourse c : p.getRecords()) rows.add(view(c));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    /** 门户课程列表：只给开放的课 */
    public List<Map<String, Object>> publicList(String season, String keyword) {
        QueryWrapper<TeaCourse> w = new QueryWrapper<TeaCourse>().eq("status", 1);
        if (season != null && !season.isEmpty()) w.eq("season", season);
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        w.orderByAsc("price");
        List<Map<String, Object>> list = new ArrayList<>();
        for (TeaCourse c : courseMapper.selectList(w)) {
            Map<String, Object> m = view(c);
            // 卡片上直接给最近一个可约日期，用户不用点进去才知道有没有位
            m.put("nextDate", nextAvailableDate(c.getId(), c.getCapacity()));
            list.add(m);
        }
        return list;
    }

    public TeaCourse get(Long id) {
        TeaCourse c = courseMapper.selectById(id);
        if (c == null) throw new BizException(404, "课程不存在");
        return c;
    }

    public Map<String, Object> detail(Long id) {
        TeaCourse c = get(id);
        Map<String, Object> m = view(c);
        m.put("calendar", calendar(id, LocalDate.now().toString().substring(0, 7)));
        return m;
    }

    /**
     * 课程日历：给定月份逐日算余位（需求文档 3.1 课程日历）。
     * 只有今天及以后、且当天预约人数未满的日期才标可约。
     */
    public List<Map<String, Object>> calendar(Long courseId, String month) {
        TeaCourse c = get(courseId);
        LocalDate today = LocalDate.now();
        LocalDate start = (month == null || month.isEmpty())
                ? today : LocalDate.parse(month + "-01");
        if (start.isBefore(today.withDayOfMonth(1))) start = today.withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);

        // 一次查出该月所有有效预约，按日期聚合，避免 31 次查询
        List<TeaBooking> list = bookingMapper.selectList(new QueryWrapper<TeaBooking>()
                .eq("course_id", courseId)
                .ne("status", 2)
                .between("visit_date", start, end));
        Map<LocalDate, Integer> booked = new HashMap<>();
        for (TeaBooking b : list) {
            booked.merge(b.getVisitDate(), b.getPeopleCount() == null ? 0 : b.getPeopleCount(), Integer::sum);
        }

        List<Map<String, Object>> days = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            int used = booked.getOrDefault(d, 0);
            int cap = c.getCapacity() == null ? 0 : c.getCapacity();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", d);
            m.put("weekday", "周" + "一二三四五六日".charAt(d.getDayOfWeek().getValue() - 1));
            m.put("capacity", cap);
            m.put("booked", used);
            m.put("remain", Math.max(cap - used, 0));
            m.put("open", !d.isBefore(today) && used < cap);
            days.add(m);
        }
        return days;
    }

    /** 最近一个还能约的日期：从今天往后找 90 天 */
    public LocalDate nextAvailableDate(Long courseId, Integer capacity) {
        LocalDate today = LocalDate.now();
        int cap = capacity == null ? 0 : capacity;
        List<TeaBooking> list = bookingMapper.selectList(new QueryWrapper<TeaBooking>()
                .eq("course_id", courseId).ne("status", 2)
                .between("visit_date", today, today.plusDays(90)));
        Map<LocalDate, Integer> booked = new HashMap<>();
        for (TeaBooking b : list) {
            booked.merge(b.getVisitDate(), b.getPeopleCount() == null ? 0 : b.getPeopleCount(), Integer::sum);
        }
        for (int i = 0; i < 90; i++) {
            LocalDate d = today.plusDays(i);
            if (booked.getOrDefault(d, 0) < cap) return d;
        }
        return null;
    }

    public TeaCourse save(TeaCourse body) {
        if (body.getName() == null || body.getName().trim().isEmpty()) throw new BizException("请填写课程名称");
        if (body.getSeason() == null || body.getSeason().trim().isEmpty()) throw new BizException("请选择采茶季");
        if (body.getDuration() == null || body.getDuration() <= 0) throw new BizException("请填写课程时长");
        if (body.getPrice() == null || body.getPrice().compareTo(BigDecimal.ZERO) < 0) throw new BizException("请填写课程价格");
        if (body.getCapacity() == null || body.getCapacity() <= 0) throw new BizException("请填写每日可接待人数");
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getCover() == null || body.getCover().isEmpty()) body.setCover("/uploads/seed/course/01.jpg");
        if (body.getId() == null) {
            body.setCourseNo("TCR-" + LocalDate.now().getYear() + "-" +
                    String.format("%03d", courseMapper.selectCount(null) + 1));
            courseMapper.insert(body);
        } else {
            courseMapper.updateById(body);
        }
        return body;
    }

    public Map<String, Object> view(TeaCourse c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("courseNo", c.getCourseNo());
        m.put("name", c.getName());
        m.put("season", c.getSeason());
        m.put("duration", c.getDuration());
        m.put("price", c.getPrice());
        m.put("capacity", c.getCapacity());
        m.put("cover", c.getCover());
        m.put("intro", c.getIntro());
        m.put("highlights", c.getHighlights());
        m.put("status", c.getStatus());
        m.put("createTime", c.getCreateTime());
        return m;
    }
}
