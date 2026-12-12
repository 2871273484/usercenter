package com.xr.project.aop;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.xr.project.annotation.AuthCheck;
import com.xr.project.common.ErrorCode;
import com.xr.project.constant.UserConstant;
import com.xr.project.exception.BusinessException;
import com.xr.project.model.entity.User;
import com.xr.project.service.UserService;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;


/**
 * 权限校验 AOP
 *
 * @author xr
 */
@Aspect
@Component
public class AuthInterceptor {

    @Resource
    private UserService userService;

    /**
     * 执行拦截
     *
     * @param joinPoint
     * @param authCheck
     * @return
     */
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        List<String> anyRole = Arrays.stream(authCheck.anyRole()).filter(StringUtils::isNotBlank).collect(Collectors.toList());
        String mustRole = authCheck.mustRole();
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        // 当前登录用户
        User user = userService.getLoginUser(request);
        // 拥有任意权限即通过
        if (CollectionUtils.isNotEmpty(anyRole)) {
            String userRole = user.getUserRole();
            boolean matched = anyRole.stream().anyMatch(role -> roleMatches(userRole, role));
            if (!matched) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        // 必须有所有权限才通过
        if (StringUtils.isNotBlank(mustRole)) {
            String userRole = user.getUserRole();
            if (!roleMatches(userRole, mustRole)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        // 通过权限校验，放行
        return joinPoint.proceed();
    }

    /**
     * 库里的角色是 0/1，注解里写的是 user/admin，两种都认。
     */
    private boolean roleMatches(String actual, String required) {
        if (required.equals(actual)) {
            return true;
        }
        if (UserConstant.ADMIN_ROLE.equals(required)) {
            return "1".equals(actual);
        }
        if (UserConstant.DEFAULT_ROLE.equals(required)) {
            return "0".equals(actual);
        }
        return false;
    }
}

