package com.lab.reservation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.reservation.entity.SysLoginLog;

import java.time.LocalDate;

/**
 * 登录日志服务接口
 *
 * @author LabWise
 * @since 4.7.0
 */
public interface LoginLogService {

    /**
     * 记录一次登录尝试
     *
     * <p>日志写入失败不能影响登录主流程，因此实现内部吞掉异常并只打印告警。</p>
     */
    void record(String username, Long userId, String realName, boolean success, String message);

    /** 分页查询登录日志 */
    IPage<SysLoginLog> page(IPage<SysLoginLog> page, String username, Integer status,
                            LocalDate startDate, LocalDate endDate);
}
