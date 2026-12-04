package com.lab.reservation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 设备维保台账返回 VO
 *
 * @author LabWise
 * @since 4.7.0
 */
@Data
@Schema(description = "设备维保记录")
public class DeviceMaintenanceVO {

    private Long id;
    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private Long labId;
    private String labName;
    private String maintenanceType;
    /** 维保类型中文描述，便于前端直接展示 */
    private String maintenanceTypeDesc;
    private LocalDate maintainDate;
    private LocalDate nextMaintainDate;
    /** 距离下次维保的天数：负数表示已逾期 */
    private Long daysLeft;
    /** 是否已逾期 */
    private Boolean overdue;
    private String maintainer;
    private BigDecimal cost;
    private String result;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
