package com.example.internship_system.common;

import com.example.internship_system.entity.OperationLog;
import com.example.internship_system.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/**
 * 操作日志切面：拦截带 @OperatorLog 的方法，记录操作人与动作
 */
@Slf4j
@Aspect
@Component
public class OperationLogAspect {

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Around("@annotation(operatorLog)")
    public Object around(ProceedingJoinPoint pjp, OperatorLog operatorLog) throws Throwable {
        Object result = pjp.proceed();
        try {
            saveLog(operatorLog, result);
        } catch (Exception e) {
            log.warn("操作日志写入失败：{}", e.getMessage());
        }
        return result;
    }

    private void saveLog(OperatorLog annotation, Object result) {
        LoginContext.CurrentUser user = LoginContext.getOrDefault();
        OperationLog logEntity = new OperationLog();
        logEntity.setOperator(user.getNo());
        logEntity.setOperatorName(user.getName());
        logEntity.setRole(user.getRole());
        logEntity.setModule(annotation.module());
        logEntity.setAction(annotation.action());
        logEntity.setDetail(buildDetail(result));
        logEntity.setIp(currentIp());
        logEntity.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(logEntity);
    }

    private String buildDetail(Object result) {
        if (result instanceof Result<?> r) {
            String msg = r.getMsg();
            if (msg != null && msg.length() > 300) {
                msg = msg.substring(0, 300);
            }
            return "结果：" + (r.getCode() != null && r.getCode() == 200 ? "成功" : "失败") + "，提示：" + msg;
        }
        return "";
    }

    private String currentIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank()) {
                ip = request.getRemoteAddr();
            }
            return ip;
        } catch (Exception e) {
            return null;
        }
    }
}
