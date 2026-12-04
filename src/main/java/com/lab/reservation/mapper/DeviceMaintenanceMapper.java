package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.DeviceMaintenance;
import org.apache.ibatis.annotations.Mapper;

/**
 * 设备维保台账 Mapper
 *
 * @author LabWise
 * @since 4.7.0
 */
@Mapper
public interface DeviceMaintenanceMapper extends BaseMapper<DeviceMaintenance> {
}
