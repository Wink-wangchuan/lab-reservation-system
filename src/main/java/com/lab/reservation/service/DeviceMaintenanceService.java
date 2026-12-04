package com.lab.reservation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.reservation.dto.DeviceMaintenanceDTO;
import com.lab.reservation.vo.DeviceMaintenanceStatsVO;
import com.lab.reservation.vo.DeviceMaintenanceVO;
import com.lab.reservation.vo.RepairDeviceOptionVO;

import java.util.List;

/**
 * 设备维保台账服务接口
 *
 * @author LabWise
 * @since 4.7.0
 */
public interface DeviceMaintenanceService {

    /** 分页查询维保记录 */
    IPage<DeviceMaintenanceVO> page(IPage<DeviceMaintenanceVO> page, String keyword, Long labId,
                                    Long deviceId, String maintenanceType, Integer status, Boolean dueSoon);

    /** 维保记录详情 */
    DeviceMaintenanceVO detail(Long id);

    /** 新增维保记录 */
    void add(DeviceMaintenanceDTO dto);

    /** 更新维保记录 */
    void update(DeviceMaintenanceDTO dto);

    /** 删除维保记录 */
    void delete(Long id);

    /** 即将到期/已逾期的维保计划（days 天内） */
    List<DeviceMaintenanceVO> dueList(int days);

    /** 维保概览统计 */
    DeviceMaintenanceStatsVO stats();

    /** 维保可选设备清单 */
    List<RepairDeviceOptionVO> deviceOptions();
}
