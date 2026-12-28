package cn.hoshiikunn.ezshop.modules.app.security.shiro;

import cn.hoshiikunn.ezshop.result.Result;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.authc.AuthenticationException;
import org.apache.shiro.authc.AuthenticationToken;
import org.apache.shiro.web.filter.authc.AuthenticatingFilter;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

import static cn.hoshiikunn.ezshop.result.ResultCode.UNAUTHORIZED;

/**
 * JWT 认证过滤器
 * <p>
 * 提取 Bearer 令牌 → 封装 JwtToken → Shiro 校验 → 失败写回 401
 *
 * @author Hoshiikunn 2026-12-28
 */
@Slf4j
public class JwtFilter extends AuthenticatingFilter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected boolean isAccessAllowed(ServletRequest request, ServletResponse response, Object mappedValue) {
        // 跨域预检请求不携带自定义头，直接放行
        return "OPTIONS".equals(((HttpServletRequest) request).getMethod());
    }

    @Override
    protected boolean onAccessDenied(ServletRequest request, ServletResponse response) throws Exception {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String token = getRequestToken(httpRequest);
        if (token == null) {
            log.warn("请求未携带令牌 | uri = {}", httpRequest.getRequestURI());
            responseUnauthorized(response);
            return false;
        }
        return executeLogin(request, response);
    }

    @Override
    protected AuthenticationToken createToken(ServletRequest request, ServletResponse response) {
        return new JwtToken(getRequestToken((HttpServletRequest) request));
    }

    @Override
    protected boolean onLoginFailure(AuthenticationToken token, AuthenticationException e,
                                     ServletRequest request, ServletResponse response) {
        log.warn("会员令牌校验失败 | uri = {}", ((HttpServletRequest) request).getRequestURI());
        responseUnauthorized(response);
        return false;
    }

    private String getRequestToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StrUtil.isNotBlank(bearerToken) && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    private void responseUnauthorized(ServletResponse response) {
        try {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setContentType("application/json;charset=UTF-8");
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.getWriter().write(OBJECT_MAPPER.writeValueAsString(Result.error(UNAUTHORIZED)));
        } catch (IOException e) {
            throw new RuntimeException("401 响应写入失败", e);
        }
    }
}
