package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.SysLoginLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 登录日志 Mapper
 *
 * @author LabWise
 * @since 4.7.0
 */
@Mapper
public interface SysLoginLogMapper extends BaseMapper<SysLoginLog> {
}
