package com.lab.reservation.controller;

import com.lab.reservation.aop.OperationLog;
import com.lab.reservation.common.Result;
import com.lab.reservation.common.ResultCode;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.security.SecurityUtil;
import com.lab.reservation.service.OnlineUserService;
import com.lab.reservation.vo.OnlineUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 在线用户管理接口
 *
 * @author LabWise
 * @since 4.7.0
 */
@Tag(name = "在线用户", description = "在线列表与强制下线")
@RestController
@RequestMapping("/api/system/online-user")
@RequiredArgsConstructor
public class OnlineUserController {

    private final OnlineUserService onlineUserService;

    @Operation(summary = "在线用户列表")
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:online:list')")
    public Result<List<OnlineUserVO>> list(@RequestParam(required = false) String keyword) {
        return Result.success(onlineUserService.list(keyword));
    }

    @Operation(summary = "强制下线")
    @DeleteMapping("/{userId}")
    @OperationLog(module = "在线用户", businessType = "delete", description = "强制用户下线")
    @PreAuthorize("hasAuthority('system:online:kick')")
    public Result<Void> kick(@PathVariable Long userId) {
        if (userId.equals(SecurityUtil.getUserId())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能强制下线当前登录账号");
        }
        onlineUserService.kick(userId);
        return Result.success("已强制下线该用户", null);
    }
}
