package com.lab.reservation.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.aop.OperationLog;
import com.lab.reservation.common.PageVO;
import com.lab.reservation.common.Result;
import com.lab.reservation.dto.DeviceMaintenanceDTO;
import com.lab.reservation.service.DeviceMaintenanceService;
import com.lab.reservation.vo.DeviceMaintenanceStatsVO;
import com.lab.reservation.vo.DeviceMaintenanceVO;
import com.lab.reservation.vo.RepairDeviceOptionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 设备维保台账接口
 *
 * <p>维护设备的保养/校准/维修记录，并根据「下次维保日期」提供到期与逾期提醒。</p>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Tag(name = "设备维保", description = "维保台账与到期提醒")
@RestController
@RequestMapping("/api/device/maintenance")
@RequiredArgsConstructor
public class DeviceMaintenanceController {

    private final DeviceMaintenanceService maintenanceService;

    @Operation(summary = "维保记录分页")
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('device:maintenance:list')")
    public Result<PageVO<DeviceMaintenanceVO>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) String maintenanceType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Boolean dueSoon) {
        IPage<DeviceMaintenanceVO> page = maintenanceService.page(
                new Page<>(current, size), keyword, labId, deviceId, maintenanceType, status, dueSoon);
        return Result.success(PageVO.of(page, v -> v));
    }

    @Operation(summary = "维保记录详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('device:maintenance:list')")
    public Result<DeviceMaintenanceVO> detail(@PathVariable Long id) {
        return Result.success(maintenanceService.detail(id));
    }

    @Operation(summary = "即将到期/已逾期维保计划")
    @GetMapping("/due")
    @PreAuthorize("hasAuthority('device:maintenance:list')")
    public Result<List<DeviceMaintenanceVO>> due(@RequestParam(defaultValue = "30") int days) {
        return Result.success(maintenanceService.dueList(days));
    }

    @Operation(summary = "维保概览统计")
    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('device:maintenance:list')")
    public Result<DeviceMaintenanceStatsVO> stats() {
        return Result.success(maintenanceService.stats());
    }

    @Operation(summary = "维保可选设备清单")
    @GetMapping("/device-options")
    @PreAuthorize("hasAnyAuthority('device:maintenance:list', 'device:maintenance:manage')")
    public Result<List<RepairDeviceOptionVO>> deviceOptions() {
        return Result.success(maintenanceService.deviceOptions());
    }

    @Operation(summary = "新增维保记录")
    @PostMapping
    @OperationLog(module = "设备维保", businessType = "insert", description = "新增维保记录")
    @PreAuthorize("hasAuthority('device:maintenance:manage')")
    public Result<Void> add(@Valid @RequestBody DeviceMaintenanceDTO dto) {
        maintenanceService.add(dto);
        return Result.success("维保记录已新增", null);
    }

    @Operation(summary = "更新维保记录")
    @PutMapping
    @OperationLog(module = "设备维保", businessType = "update", description = "更新维保记录")
    @PreAuthorize("hasAuthority('device:maintenance:manage')")
    public Result<Void> update(@Valid @RequestBody DeviceMaintenanceDTO dto) {
        maintenanceService.update(dto);
        return Result.success("维保记录已更新", null);
    }

    @Operation(summary = "删除维保记录")
    @DeleteMapping("/{id}")
    @OperationLog(module = "设备维保", businessType = "delete", description = "删除维保记录")
    @PreAuthorize("hasAuthority('device:maintenance:manage')")
    public Result<Void> delete(@PathVariable Long id) {
        maintenanceService.delete(id);
        return Result.success("维保记录已删除", null);
    }
}
