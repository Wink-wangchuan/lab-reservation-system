package com.lab.reservation.config;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;

/**
 * 客户端断连日志过滤器
 *
 * <p>浏览器关闭页面、切换网络或 SSE 长连接被系统回收时，Tomcat 会向已断开的 socket
 * 写响应，抛出「断开的管道 / 连接被对方重置 / Broken pipe / Connection reset」。
 * 这属于正常的客户端行为，不是服务端故障，但 Tomcat 的 ContainerBase 会以 ERROR
 * 级别打印完整堆栈，日志里每天会出现大量无意义报错。</p>
 *
 * <p>该过滤器命中这类异常时直接丢弃日志（应用层已改为 DEBUG 记录），
 * 其它异常保持原样输出。</p>
 */
public class ClientAbortLogFilter extends Filter<ILoggingEvent> {

    private static final String[] KEYWORDS = {
            "断开的管道", "连接被对方重置", "Broken pipe", "Connection reset",
            "ClientAbortException", "Connection aborted"
    };

    @Override
    public FilterReply decide(ILoggingEvent event) {
        IThrowableProxy throwable = event.getThrowableProxy();
        while (throwable != null) {
            String className = throwable.getClassName();
            if (className != null && className.contains("ClientAbortException")) {
                return FilterReply.DENY;
            }
            String message = throwable.getMessage();
            if (message != null) {
                for (String keyword : KEYWORDS) {
                    if (message.contains(keyword)) {
                        return FilterReply.DENY;
                    }
                }
            }
            throwable = throwable.getCause();
        }
        return FilterReply.NEUTRAL;
    }
}
