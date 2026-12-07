package com.sumpositive.config;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.util.SecurityContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Aspect
@Component
public class AuditAspect {

    @AfterReturning(
            pointcut = "execution(* com.sumpositive..service.*ServiceImpl.create*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.update*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.assign*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.change*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.deactivate*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.resolve*(..))",
            returning = "result")
    public void logAuditableServiceMutation(JoinPoint joinPoint, Object result) {
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);
        UUID orgId = SecurityContextUtil.getCurrentOrganizationId().orElse(null);
        String methodName = joinPoint.getSignature().toShortString();

        log.info("AUDIT_EVENT | orgId={} | actor={} | operation={}", orgId, actorEmail, methodName);
    }
}