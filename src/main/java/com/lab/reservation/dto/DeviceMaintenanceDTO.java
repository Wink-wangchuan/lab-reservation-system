package com.lab.reservation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 设备维保新增/编辑入参 DTO
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
@Schema(description = "设备维保请求")
public class DeviceMaintenanceDTO {

    /** 编辑时传递 */
    private Long id;

    @Schema(description = "设备ID")
    @NotNull(message = "请选择设备")
    private Long deviceId;

    @Schema(description = "维保类型 ROUTINE/CALIBRATION/PREVENTIVE/REPAIR/OTHER")
    @NotBlank(message = "请选择维保类型")
    private String maintenanceType;

    @Schema(description = "本次维保日期")
    @NotNull(message = "请选择维保日期")
    private LocalDate maintainDate;

    @Schema(description = "下次维保日期，留空表示无需周期性维保")
    private LocalDate nextMaintainDate;

    @Schema(description = "维保人")
    private String maintainer;

    @Schema(description = "维保费用")
    @DecimalMin(value = "0", message = "费用不能为负")
    private BigDecimal cost;

    @Schema(description = "维保内容与结果")
    private String result;

    @Schema(description = "状态 0计划中 1已完成")
    @Min(value = 0, message = "状态值不合法")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
