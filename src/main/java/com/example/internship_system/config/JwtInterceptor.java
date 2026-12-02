package com.example.internship_system.config;

import com.example.internship_system.common.JwtUtils;
import com.example.internship_system.common.LoginContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录拦截器。
 * <p>
 * 处理顺序：
 * 1. 跨域预检直接放行
 * 2. 从请求头 Authorization 或参数 token 解析 JWT，成功则写入登录上下文
 * 3. 白名单接口（登录、错误页）不校验
 * 4. 其余接口：strictLogin=true 时无 token 返回 401；否则放行（兼容老页面）
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtils jwtUtils;

    /** 真正无需登录即可访问的接口 */
    private static final String[] WHITE_LIST = {
            "/auth/login", "/error"
    };

    @Value("${security.strict-login:false}")
    private boolean strictLogin;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();

        // 1. 跨域预检
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 2. 解析 token（支持请求头与 URL 参数，后者用于文件下载）
        String token = request.getHeader("Authorization");
        if (token == null || token.isBlank()) {
            token = request.getParameter("token");
        }
        Claims claims = jwtUtils.parse(token);
        if (claims != null) {
            LoginContext.setFromClaims(claims);
        }

        // 3. 白名单
        for (String white : WHITE_LIST) {
            if (path.startsWith(white)) {
                return true;
            }
        }

        // 4. 严格模式下拦截未登录请求
        if (claims == null && strictLogin) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"登录已失效，请重新登录\",\"data\":null}");
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginContext.clear();
    }
}
