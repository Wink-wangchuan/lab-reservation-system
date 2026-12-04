package com.lab.reservation.serviceImpl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.reservation.entity.SysLoginLog;
import com.lab.reservation.mapper.SysLoginLogMapper;
import com.lab.reservation.service.LoginLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 登录日志服务实现
 *
 * @author LabWise
 * @since 4.7.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginLogServiceImpl implements LoginLogService {

    private final SysLoginLogMapper loginLogMapper;

    @Override
    public void record(String username, Long userId, String realName, boolean success, String message) {
        try {
            SysLoginLog entity = new SysLoginLog();
            entity.setUsername(StrUtil.maxLength(username, 50));
            entity.setUserId(userId);
            entity.setRealName(StrUtil.maxLength(realName, 50));
            entity.setStatus(success ? 1 : 0);
            entity.setMessage(StrUtil.maxLength(message, 255));
            entity.setLoginTime(LocalDateTime.now());

            HttpServletRequest request = currentRequest();
            if (request != null) {
                entity.setIp(resolveClientIp(request));
                entity.setUserAgent(StrUtil.maxLength(request.getHeader("User-Agent"), 255));
            }
            loginLogMapper.insert(entity);
        } catch (Exception e) {
            // 登录日志属于审计辅助能力，写入失败不能阻断登录
            log.warn("[登录日志] 写入失败：{}", e.getMessage());
        }
    }

    @Override
    public IPage<SysLoginLog> page(IPage<SysLoginLog> page, String username, Integer status,
                                   LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<SysLoginLog>()
                .like(StrUtil.isNotBlank(username), SysLoginLog::getUsername, username)
                .eq(status != null, SysLoginLog::getStatus, status)
                .ge(startDate != null, SysLoginLog::getLoginTime,
                        startDate == null ? null : startDate.atStartOfDay())
                .le(endDate != null, SysLoginLog::getLoginTime,
                        endDate == null ? null : LocalDateTime.of(endDate, LocalTime.MAX))
                .orderByDesc(SysLoginLog::getLoginTime);
        return loginLogMapper.selectPage(page, wrapper);
    }

    /* ==================== 辅助逻辑 ==================== */

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    /**
     * 解析客户端 IP：优先取反向代理头，取第一个非 unknown 地址
     */
    private String resolveClientIp(HttpServletRequest request) {
        for (String header : new String[]{"X-Forwarded-For", "X-Real-IP"}) {
            String value = request.getHeader(header);
            if (StrUtil.isNotBlank(value) && !"unknown".equalsIgnoreCase(value)) {
                return StrUtil.maxLength(value.split(",")[0].trim(), 60);
            }
        }
        return StrUtil.maxLength(request.getRemoteAddr(), 60);
    }
}
