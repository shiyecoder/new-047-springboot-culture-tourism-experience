package com.tea.garden.controller;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tea.garden.common.BizException;
import com.tea.garden.common.PageResult;
import com.tea.garden.common.Result;
import com.tea.garden.common.UserContext;
import com.tea.garden.config.OpLog;
import com.tea.garden.entity.SysUser;
import com.tea.garden.mapper.SysUserMapper;
import com.tea.garden.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 账号管理（运营）与茶农清单（地块分配用） */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired private SysUserMapper userMapper;
    @Autowired private AuthService authService;
    @Autowired private PasswordEncoder passwordEncoder;

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String roleCode,
                                                        @RequestParam(required = false) Integer status) {
        UserContext.requireRole("operator");
        QueryWrapper<SysUser> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(x -> x.like("username", keyword).or().like("real_name", keyword).or().like("phone", keyword));
        }
        if (roleCode != null && !roleCode.isEmpty()) w.eq("role_code", roleCode);
        if (status != null) w.eq("status", status);
        w.orderByAsc("id");
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) rows.add(authService.publicUser(u));
        return Result.ok(PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize()));
    }

    /** 茶农下拉：新增/编辑地块时选负责人 */
    @GetMapping("/farmers")
    public Result<List<Map<String, Object>>> farmers() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : userMapper.selectList(new QueryWrapper<SysUser>()
                .eq("role_code", "farmer").orderByAsc("id"))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("realName", u.getRealName());
            m.put("phone", u.getPhone());
            rows.add(m);
        }
        return Result.ok(rows);
    }

    @PostMapping
    @OpLog(module = "账号管理", action = "新增账号")
    public Result<SysUser> add(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("operator");
        String username = str(body.get("username"));
        if (username.length() < 4) throw new BizException("账号至少 4 位");
        if (userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username)) > 0) {
            throw new BizException("账号已存在");
        }
        SysUser u = new SysUser();
        u.setUsername(username);
        String pwd = str(body.get("password"));
        u.setPassword(passwordEncoder.encode(pwd.isEmpty() ? "123456" : pwd));
        u.setRealName(str(body.get("realName")));
        String phone = str(body.get("phone"));
        if (!phone.isEmpty()) {
            if (!phone.matches("1\\d{10}")) throw new BizException("请填写 11 位手机号");
            if (userMapper.selectCount(new QueryWrapper<SysUser>().eq("phone", phone)) > 0) {
                throw new BizException("手机号已被使用");
            }
            u.setPhone(phone);
        }
        u.setRoleCode(str(body.get("roleCode")).isEmpty() ? "adopter" : str(body.get("roleCode")));
        u.setAvatar(str(body.get("avatar")).isEmpty() ? "/uploads/seed/avatar/03.jpg" : str(body.get("avatar")));
        u.setStatus(body.get("status") == null ? 1 : Integer.parseInt(String.valueOf(body.get("status"))));
        userMapper.insert(u);
        return Result.ok(u);
    }

    @PutMapping("/{id}")
    @OpLog(module = "账号管理", action = "修改账号")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("operator");
        SysUser u = new SysUser();
        u.setId(id);
        if (body.get("realName") != null) u.setRealName(str(body.get("realName")));
        if (body.get("phone") != null) {
            String phone = str(body.get("phone"));
            if (!phone.isEmpty()) {
                Long dup = userMapper.selectCount(new QueryWrapper<SysUser>()
                        .eq("phone", phone).ne("id", id));
                if (dup != null && dup > 0) throw new BizException("手机号已被其他账号使用");
                u.setPhone(phone);
            }
        }
        if (body.get("roleCode") != null) u.setRoleCode(str(body.get("roleCode")));
        if (body.get("status") != null) u.setStatus(Integer.parseInt(String.valueOf(body.get("status"))));
        if (body.get("avatar") != null) u.setAvatar(str(body.get("avatar")));
        userMapper.updateById(u);
        return Result.ok();
    }

    @PutMapping("/{id}/reset-password")
    @OpLog(module = "账号管理", action = "重置密码")
    public Result<Void> reset(@PathVariable Long id) {
        UserContext.requireRole("operator");
        SysUser u = new SysUser();
        u.setId(id);
        u.setPassword(passwordEncoder.encode("123456"));
        userMapper.updateById(u);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "账号管理", action = "删除账号")
    public Result<Void> remove(@PathVariable Long id) {
        UserContext.requireRole("operator");
        SysUser u = userMapper.selectById(id);
        if (u != null && "operator".equals(u.getRoleCode())) throw new BizException("运营账号不能删除");
        userMapper.deleteById(id);
        return Result.ok();
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
