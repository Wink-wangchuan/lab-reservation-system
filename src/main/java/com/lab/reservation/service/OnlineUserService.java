package com.lab.reservation.service;

import com.lab.reservation.security.LoginUser;
import com.lab.reservation.vo.OnlineUserVO;

import java.util.List;

/**
 * 在线用户服务接口
 *
 * @author LabWise
 * @since 4.7.0
 */
public interface OnlineUserService {

    /** 登录成功后登记在线状态（请求信息从当前上下文获取） */
    void markOnline(LoginUser loginUser);

    /** 请求心跳：节流刷新在线状态与 TTL */
    void heartbeat(Long userId);

    /** 主动退出：移除在线记录 */
    void remove(Long userId);

    /** 强制下线：吊销该用户令牌并移除在线记录 */
    void kick(Long userId);

    /** 当前在线用户列表 */
    List<OnlineUserVO> list(String keyword);
}
