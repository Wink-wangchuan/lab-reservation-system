package com.lab.reservation.serviceImpl;

import cn.hutool.core.util.StrUtil;
import com.lab.reservation.config.JwtProperties;
import com.lab.reservation.constant.RedisKeyConstants;
import com.lab.reservation.security.LoginUser;
import com.lab.reservation.security.SecurityUtil;
import com.lab.reservation.service.OnlineUserService;
import com.lab.reservation.vo.OnlineUserVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线用户服务实现
 *
 * <p style="color:#c00"><b>答辩亮点：无状态令牌下的在线状态</b></p>
 * JWT 本身无状态，服务端不保存会话。这里用 Redis 维护一张「在线表」：
 * <ul>
 *   <li>登录成功登记在线详情，TTL 10 分钟；</li>
 *   <li>JWT 过滤器在认证成功时触发心跳，按用户节流 60 秒刷新，保证 TTL 不过期；</li>
 *   <li>关闭浏览器后心跳停止，10 分钟内自动从在线列表消失；</li>
 *   <li>强制下线复用令牌吊销标记，旧令牌立即失效。</li>
 * </ul>
 *
 * @author LabWise
 * @since 4.7.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OnlineUserServiceImpl implements OnlineUserService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JwtProperties jwtProperties;

    /** 在线状态有效期：超过该时长没有心跳即视为离线 */
    private static final Duration ONLINE_TTL = Duration.ofMinutes(10);

    /** 心跳写入节流：同一用户 60 秒内只刷新一次 Redis，避免每个请求都写缓存 */
    private static final long HEARTBEAT_INTERVAL_MS = 60_000L;

    /** 本地节流表：userId -> 上次心跳时间；单机部署，进程内即可 */
    private final Map<Long, Long> lastHeartbeat = new ConcurrentHashMap<>();

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void markOnline(LoginUser loginUser) {
        if (loginUser == null || loginUser.getUserId() == null) {
            return;
        }
        HttpServletRequest request = currentRequest();
        long now = System.currentTimeMillis();
        OnlineUserVO vo = new OnlineUserVO();
        vo.setUserId(loginUser.getUserId());
        vo.setUsername(loginUser.getUsername());
        vo.setRealName(loginUser.getRealName());
        vo.setAvatar(loginUser.getAvatar());
        vo.setLoginAt(now);
        vo.setLoginTime(format(now));
        vo.setLastSeenAt(now);
        vo.setLastSeen(format(now));
        if (request != null) {
            vo.setIp(resolveClientIp(request));
            vo.setUserAgent(StrUtil.maxLength(request.getHeader("User-Agent"), 255));
        }
        write(vo, now);
    }

    @Override
    public void heartbeat(Long userId) {
        if (userId == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastHeartbeat.get(userId);
        if (last != null && now - last < HEARTBEAT_INTERVAL_MS) {
            return;
        }
        lastHeartbeat.put(userId, now);
        try {
            String key = RedisKeyConstants.onlineUserKey(userId);
            if (!Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                // 详情已过期：说明离线时间超过 TTL，不在这里重建，等下次登录
                return;
            }
            Object cached = redisTemplate.opsForValue().get(key);
            if (cached instanceof OnlineUserVO vo) {
                vo.setLastSeenAt(now);
                vo.setLastSeen(format(now));
                write(vo, now);
            }
        } catch (Exception e) {
            // 在线状态是弱功能，Redis 异常不能影响正常请求
            log.debug("[在线用户] 心跳更新失败：{}", e.getMessage());
        }
    }

    @Override
    public void remove(Long userId) {
        if (userId == null) {
            return;
        }
        lastHeartbeat.remove(userId);
        try {
            redisTemplate.delete(RedisKeyConstants.onlineUserKey(userId));
            redisTemplate.opsForZSet().remove(RedisKeyConstants.ONLINE_USER_RANK, String.valueOf(userId));
        } catch (Exception e) {
            log.debug("[在线用户] 移除在线记录失败：{}", e.getMessage());
        }
    }

    @Override
    public void kick(Long userId) {
        // 令牌吊销标记需覆盖旧令牌的剩余有效期
        redisTemplate.opsForValue().set(RedisKeyConstants.revokedKey(userId), 1,
                jwtProperties.getExpiration(), java.util.concurrent.TimeUnit.MILLISECONDS);
        remove(userId);
    }

    @Override
    public List<OnlineUserVO> list(String keyword) {
        List<OnlineUserVO> result = new ArrayList<>();
        try {
            Set<Object> ids = redisTemplate.opsForZSet()
                    .range(RedisKeyConstants.ONLINE_USER_RANK, 0, -1);
            if (ids == null || ids.isEmpty()) {
                return result;
            }
            Long selfId = SecurityUtil.getUserId();
            long staleBefore = System.currentTimeMillis() - Duration.ofHours(1).toMillis();
            for (Object rawId : ids) {
                String id = String.valueOf(rawId);
                String key = RedisKeyConstants.onlineUserKey(Long.valueOf(id));
                Object cached = redisTemplate.opsForValue().get(key);
                if (!(cached instanceof OnlineUserVO vo)) {
                    // 详情已过期：顺手清理排序表中的僵尸成员
                    redisTemplate.opsForZSet().remove(RedisKeyConstants.ONLINE_USER_RANK, id);
                    continue;
                }
                Double score = redisTemplate.opsForZSet()
                        .score(RedisKeyConstants.ONLINE_USER_RANK, id);
                if (score != null && score < staleBefore) {
                    redisTemplate.opsForZSet().remove(RedisKeyConstants.ONLINE_USER_RANK, id);
                    continue;
                }
                if (StrUtil.isNotBlank(keyword)
                        && !StrUtil.containsIgnoreCase(vo.getUsername(), keyword)
                        && !StrUtil.containsIgnoreCase(vo.getRealName(), keyword)) {
                    continue;
                }
                vo.setSelf(selfId != null && selfId.equals(vo.getUserId()));
                result.add(vo);
            }
        } catch (Exception e) {
            log.warn("[在线用户] 读取在线列表失败：{}", e.getMessage());
        }
        result.sort(Comparator.comparing(OnlineUserVO::getLastSeenAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    /* ==================== 辅助逻辑 ==================== */

    private void write(OnlineUserVO vo, long now) {
        try {
            redisTemplate.opsForValue().set(
                    RedisKeyConstants.onlineUserKey(vo.getUserId()), vo, ONLINE_TTL);
            redisTemplate.opsForZSet().add(
                    RedisKeyConstants.ONLINE_USER_RANK, String.valueOf(vo.getUserId()), now);
        } catch (Exception e) {
            log.debug("[在线用户] 写入在线状态失败：{}", e.getMessage());
        }
    }

    private String format(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault())
                .format(TIME_FORMAT);
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(forwarded) && !"unknown".equalsIgnoreCase(forwarded)) {
            return StrUtil.maxLength(forwarded.split(",")[0].trim(), 60);
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StrUtil.isNotBlank(realIp) && !"unknown".equalsIgnoreCase(realIp)) {
            return StrUtil.maxLength(realIp, 60);
        }
        return StrUtil.maxLength(request.getRemoteAddr(), 60);
    }
}
