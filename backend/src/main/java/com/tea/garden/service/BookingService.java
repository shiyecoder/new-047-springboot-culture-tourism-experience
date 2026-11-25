package com.tea.garden.service;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.UserContext;
import com.tea.garden.entity.SysUser;
import com.tea.garden.entity.TeaBooking;
import com.tea.garden.entity.TeaCourse;
import com.tea.garden.mapper.SysUserMapper;
import com.tea.garden.mapper.TeaBookingMapper;
import com.tea.garden.mapper.TeaCourseMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 体验预约：选日期与人数 → 支付定金 → 到园核销（需求文档 3.1）。
 *
 * 名额口径：同一课程同一天，未取消的预约人数之和不得超过 capacity。
 * 定金口径：课程单价 × 人数 × 定金比例（app.booking-deposit-rate）。
 */
@Service
public class BookingService {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Autowired private TeaBookingMapper bookingMapper;
    @Autowired private TeaCourseMapper courseMapper;
    @Autowired private SysUserMapper userMapper;

    @Value("${app.booking-deposit-rate:0.30}")
    private BigDecimal depositRate;

    @Transactional
    public Map<String, Object> create(Long userId, Map<String, Object> body) {
        Long courseId = body.get("courseId") == null ? null : Long.valueOf(String.valueOf(body.get("courseId")));
        if (courseId == null) throw new BizException("请选择体验课程");
        TeaCourse c = courseMapper.selectById(courseId);
        if (c == null) throw new BizException(404, "课程不存在");
        if (c.getStatus() == null || c.getStatus() != 1) throw new BizException("该课程已停售");

        String dateStr = body.get("visitDate") == null ? "" : String.valueOf(body.get("visitDate")).substring(0, 10);
        if (dateStr.isEmpty()) throw new BizException("请选择到园日期");
        LocalDate visit = LocalDate.parse(dateStr);
        if (visit.isBefore(LocalDate.now())) throw new BizException("不能预约过去的日期");
        if (visit.isAfter(LocalDate.now().plusDays(90))) throw new BizException("最多可预约 90 天内的日期");

        int people = body.get("peopleCount") == null ? 1 : Integer.parseInt(String.valueOf(body.get("peopleCount")));
        if (people < 1 || people > 20) throw new BizException("人数需在 1-20 之间");

        int used = bookedOf(courseId, visit);
        int cap = c.getCapacity() == null ? 0 : c.getCapacity();
        if (used + people > cap) {
            throw new BizException("当天仅剩 " + Math.max(cap - used, 0) + " 个名额");
        }

        String name = body.get("contactName") == null ? UserContext.name() : String.valueOf(body.get("contactName")).trim();
        String phone = body.get("contactPhone") == null ? "" : String.valueOf(body.get("contactPhone")).trim();
        if (name.isEmpty()) throw new BizException("请填写联系人");
        if (!phone.matches("1\\d{10}")) throw new BizException("请填写 11 位联系电话");

        BigDecimal deposit = c.getPrice().multiply(new BigDecimal(people))
                .multiply(depositRate).setScale(2, RoundingMode.HALF_UP);

        TeaBooking b = new TeaBooking();
        b.setBookingNo("BK" + LocalDate.now().format(YMD) + String.format("%03d",
                bookingMapper.selectCount(null) + 1));
        b.setCourseId(courseId);
        b.setUserId(userId);
        b.setVisitDate(visit);
        b.setPeopleCount(people);
        b.setDeposit(deposit);
        b.setContactName(name);
        b.setContactPhone(phone);
        b.setStatus(0);
        b.setRemark(body.get("remark") == null ? null : String.valueOf(body.get("remark")));
        bookingMapper.insert(b);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("bookingNo", b.getBookingNo());
        r.put("visitDate", visit);
        r.put("peopleCount", people);
        r.put("deposit", deposit);
        r.put("courseName", c.getName());
        return r;
    }

    /** 当天已占用名额（不含已取消） */
    public int bookedOf(Long courseId, LocalDate date) {
        List<TeaBooking> list = bookingMapper.selectList(new QueryWrapper<TeaBooking>()
                .eq("course_id", courseId).eq("visit_date", date).ne("status", 2));
        int n = 0;
        for (TeaBooking b : list) n += b.getPeopleCount() == null ? 0 : b.getPeopleCount();
        return n;
    }

    /** 到园核销：扫码后由运营/茶农执行，0 待核销 → 1 已核销（需求文档 3.1 核销） */
    @Transactional
    public Map<String, Object> verify(String bookingNo) {
        TeaBooking b = bookingMapper.selectOne(new QueryWrapper<TeaBooking>()
                .eq("booking_no", bookingNo.trim()));
        if (b == null) throw new BizException(404, "预约号不存在");
        if (b.getStatus() == null || b.getStatus() != 0) {
            throw new BizException(b.getStatus() == 1 ? "该预约已核销" : "该预约已取消，不能核销");
        }
        TeaBooking upd = new TeaBooking();
        upd.setId(b.getId());
        upd.setStatus(1);
        upd.setVerifyTime(LocalDateTime.now());
        bookingMapper.updateById(upd);
        return view(bookingMapper.selectById(b.getId()));
    }

    @Transactional
    public Map<String, Object> cancel(Long id) {
        TeaBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException(404, "预约不存在");
        if (UserContext.isAdopter() && !b.getUserId().equals(UserContext.id())) {
            throw new BizException(403, "只能取消自己的预约");
        }
        if (b.getStatus() != null && b.getStatus() != 0) throw new BizException("该预约已核销或已取消");
        if (b.getVisitDate().isBefore(LocalDate.now())) throw new BizException("到园日期已过，请联系客服");
        TeaBooking upd = new TeaBooking();
        upd.setId(id);
        upd.setStatus(2);
        bookingMapper.updateById(upd);
        return view(bookingMapper.selectById(id));
    }

    public PageResult<Map<String, Object>> page(int page, int size, String keyword, Long courseId,
                                                Integer status, String date) {
        QueryWrapper<TeaBooking> w = new QueryWrapper<>();
        if (courseId != null) w.eq("course_id", courseId);
        if (status != null) w.eq("status", status);
        if (date != null && !date.isEmpty()) w.eq("visit_date", LocalDate.parse(date.substring(0, 10)));
        if (keyword != null && !keyword.isEmpty()) {
            w.and(x -> x.like("booking_no", keyword).or().like("contact_name", keyword)
                    .or().like("contact_phone", keyword));
        }
        w.orderByDesc("visit_date").orderByDesc("id");
        Page<TeaBooking> p = bookingMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TeaBooking b : p.getRecords()) rows.add(view(b));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public PageResult<Map<String, Object>> mine(int page, int size, Integer status) {
        QueryWrapper<TeaBooking> w = new QueryWrapper<TeaBooking>().eq("user_id", UserContext.id());
        if (status != null) w.eq("status", status);
        w.orderByDesc("visit_date");
        Page<TeaBooking> p = bookingMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TeaBooking b : p.getRecords()) rows.add(view(b));
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> view(TeaBooking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("bookingNo", b.getBookingNo());
        m.put("courseId", b.getCourseId());
        TeaCourse c = courseMapper.selectById(b.getCourseId());
        m.put("courseName", c == null ? "-" : c.getName());
        m.put("cover", c == null ? null : c.getCover());
        m.put("season", c == null ? null : c.getSeason());
        m.put("price", c == null ? null : c.getPrice());
        m.put("userId", b.getUserId());
        SysUser u = userMapper.selectById(b.getUserId());
        m.put("userName", u == null ? "-" : u.getRealName());
        m.put("visitDate", b.getVisitDate());
        m.put("peopleCount", b.getPeopleCount());
        m.put("deposit", b.getDeposit());
        m.put("contactName", b.getContactName());
        m.put("contactPhone", b.getContactPhone());
        m.put("status", b.getStatus());
        m.put("statusText", statusText(b.getStatus()));
        m.put("verifyTime", b.getVerifyTime());
        m.put("remark", b.getRemark());
        m.put("createTime", b.getCreateTime());
        return m;
    }

    public static String statusText(Integer s) {
        if (s == null) return "待核销";
        switch (s) {
            case 1: return "已核销";
            case 2: return "已取消";
            default: return "待核销";
        }
    }
}
