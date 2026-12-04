package com.lab.reservation.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.OptimisticLockGuard;
import com.lab.reservation.common.ResultCode;
import com.lab.reservation.dto.DeviceMaintenanceDTO;
import com.lab.reservation.entity.Device;
import com.lab.reservation.entity.DeviceMaintenance;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.DeviceMaintenanceMapper;
import com.lab.reservation.mapper.DeviceMapper;
import com.lab.reservation.service.DeviceMaintenanceService;
import com.lab.reservation.vo.DeviceMaintenanceStatsVO;
import com.lab.reservation.vo.DeviceMaintenanceVO;
import com.lab.reservation.vo.RepairDeviceOptionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cn.hutool.core.util.StrUtil;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * 设备维保台账服务实现
 *
 * <p style="color:#c00"><b>答辩亮点：维保到期提醒</b></p>
 * 每条维保记录可填写「下次维保日期」，系统据此计算剩余天数：
 * 逾期显示为红色警告，30 天内到期进入待办清单，避免设备超期未保养。</p>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Service
@RequiredArgsConstructor
public class DeviceMaintenanceServiceImpl implements DeviceMaintenanceService {

    private final DeviceMaintenanceMapper maintenanceMapper;
    private final DeviceMapper deviceMapper;

    /** 维保类型中文名：与前端下拉保持一致 */
    private static final Map<String, String> TYPE_NAMES = Map.of(
            "ROUTINE", "例行保养",
            "CALIBRATION", "校准",
            "PREVENTIVE", "预防性维护",
            "REPAIR", "故障维修",
            "OTHER", "其他");

    /** 到期提醒窗口（天） */
    private static final int DUE_WINDOW_DAYS = 30;

    @Override
    public IPage<DeviceMaintenanceVO> page(IPage<DeviceMaintenanceVO> page, String keyword, Long labId,
                                           Long deviceId, String maintenanceType, Integer status, Boolean dueSoon) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<DeviceMaintenance> wrapper = new LambdaQueryWrapper<DeviceMaintenance>()
                .eq(labId != null, DeviceMaintenance::getLabId, labId)
                .eq(deviceId != null, DeviceMaintenance::getDeviceId, deviceId)
                .eq(StrUtil.isNotBlank(maintenanceType), DeviceMaintenance::getMaintenanceType, maintenanceType)
                .eq(status != null, DeviceMaintenance::getStatus, status)
                .and(StrUtil.isNotBlank(keyword), w -> w
                        .like(DeviceMaintenance::getDeviceName, keyword)
                        .or().like(DeviceMaintenance::getDeviceCode, keyword)
                        .or().like(DeviceMaintenance::getMaintainer, keyword))
                // 到期筛选：下次维保日期已进入提醒窗口（含逾期）
                .isNotNull(Boolean.TRUE.equals(dueSoon), DeviceMaintenance::getNextMaintainDate)
                .le(Boolean.TRUE.equals(dueSoon), DeviceMaintenance::getNextMaintainDate,
                        today.plusDays(DUE_WINDOW_DAYS))
                .orderByDesc(DeviceMaintenance::getMaintainDate)
                .orderByDesc(DeviceMaintenance::getId);

        Page<DeviceMaintenance> entityPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<DeviceMaintenance> result = maintenanceMapper.selectPage(entityPage, wrapper);

        Page<DeviceMaintenanceVO> voResult = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voResult.setRecords(result.getRecords().stream().map(this::convert).toList());
        return voResult;
    }

    @Override
    public DeviceMaintenanceVO detail(Long id) {
        DeviceMaintenance record = maintenanceMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "维保记录不存在");
        }
        return convert(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(DeviceMaintenanceDTO dto) {
        DeviceMaintenance record = new DeviceMaintenance();
        BeanUtils.copyProperties(dto, record);
        record.setId(null);
        record.setVersion(null);
        fillDeviceSnapshot(record, dto.getDeviceId());
        if (record.getStatus() == null) {
            record.setStatus(1);
        }
        maintenanceMapper.insert(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(DeviceMaintenanceDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "维保记录ID不能为空");
        }
        DeviceMaintenance record = maintenanceMapper.selectById(dto.getId());
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "维保记录不存在");
        }
        BeanUtils.copyProperties(dto, record);
        fillDeviceSnapshot(record, dto.getDeviceId());
        OptimisticLockGuard.check(maintenanceMapper.updateById(record), "该维保记录");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        DeviceMaintenance record = maintenanceMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "维保记录不存在");
        }
        maintenanceMapper.deleteById(id);
    }

    @Override
    public List<DeviceMaintenanceVO> dueList(int days) {
        LocalDate today = LocalDate.now();
        int window = days <= 0 ? DUE_WINDOW_DAYS : days;
        return maintenanceMapper.selectList(new LambdaQueryWrapper<DeviceMaintenance>()
                        .isNotNull(DeviceMaintenance::getNextMaintainDate)
                        .le(DeviceMaintenance::getNextMaintainDate, today.plusDays(window))
                        .orderByAsc(DeviceMaintenance::getNextMaintainDate))
                .stream().map(this::convert).toList();
    }

    @Override
    public DeviceMaintenanceStatsVO stats() {
        LocalDate today = LocalDate.now();
        DeviceMaintenanceStatsVO vo = new DeviceMaintenanceStatsVO();
        vo.setTotal(maintenanceMapper.selectCount(null));
        vo.setDueSoon(maintenanceMapper.selectCount(new LambdaQueryWrapper<DeviceMaintenance>()
                .isNotNull(DeviceMaintenance::getNextMaintainDate)
                .le(DeviceMaintenance::getNextMaintainDate, today.plusDays(DUE_WINDOW_DAYS))));
        vo.setOverdue(maintenanceMapper.selectCount(new LambdaQueryWrapper<DeviceMaintenance>()
                .isNotNull(DeviceMaintenance::getNextMaintainDate)
                .lt(DeviceMaintenance::getNextMaintainDate, today)));
        LocalDate monthStart = today.withDayOfMonth(1);
        vo.setThisMonth(maintenanceMapper.selectCount(new LambdaQueryWrapper<DeviceMaintenance>()
                .ge(DeviceMaintenance::getMaintainDate, monthStart)
                .le(DeviceMaintenance::getMaintainDate, today.withDayOfMonth(today.lengthOfMonth()))));
        return vo;
    }

    @Override
    public List<RepairDeviceOptionVO> deviceOptions() {
        return deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                        .ne(Device::getStatus, 2)
                        .orderByAsc(Device::getLabName)
                        .orderByAsc(Device::getDeviceName))
                .stream().map(device -> {
                    RepairDeviceOptionVO vo = new RepairDeviceOptionVO();
                    vo.setId(device.getId());
                    vo.setDeviceCode(device.getDeviceCode());
                    vo.setDeviceName(device.getDeviceName());
                    vo.setLabId(device.getLabId());
                    vo.setLabName(device.getLabName());
                    vo.setFaultStatus(device.getFaultStatus());
                    return vo;
                }).toList();
    }

    /* ==================== 辅助逻辑 ==================== */

    /** 回填设备快照：设备改名/转移后历史维保记录仍保留当时的归属信息 */
    private void fillDeviceSnapshot(DeviceMaintenance record, Long deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ResultCode.DEVICE_NOT_FOUND);
        }
        record.setDeviceId(device.getId());
        record.setDeviceCode(device.getDeviceCode());
        record.setDeviceName(device.getDeviceName());
        record.setLabId(device.getLabId());
        record.setLabName(device.getLabName());
    }

    private DeviceMaintenanceVO convert(DeviceMaintenance record) {
        DeviceMaintenanceVO vo = new DeviceMaintenanceVO();
        BeanUtils.copyProperties(record, vo);
        vo.setMaintenanceTypeDesc(TYPE_NAMES.getOrDefault(record.getMaintenanceType(), record.getMaintenanceType()));
        if (record.getNextMaintainDate() != null) {
            long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), record.getNextMaintainDate());
            vo.setDaysLeft(daysLeft);
            vo.setOverdue(daysLeft < 0);
        } else {
            vo.setOverdue(false);
        }
        return vo;
    }
}
