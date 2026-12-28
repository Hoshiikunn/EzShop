package cn.hoshiikunn.ezshop.common.config;

import cn.hoshiikunn.ezshop.modules.app.security.shiro.JwtFilter;
import cn.hoshiikunn.ezshop.modules.app.security.shiro.JwtRealm;
import org.apache.shiro.mgt.SecurityManager;
import org.apache.shiro.spring.security.interceptor.AuthorizationAttributeSourceAdvisor;
import org.apache.shiro.spring.web.ShiroFilterFactoryBean;
import org.apache.shiro.web.config.ShiroFilterConfiguration;
import org.apache.shiro.web.mgt.DefaultWebSecurityManager;
import org.apache.shiro.web.session.mgt.DefaultWebSessionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.servlet.Filter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shiro 配置类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Configuration
public class ShiroConfig {

    /**
     * 会话管理器
     * <p>
     * JWT 无状态，关闭所有 Session 相关能力
     */
    @Bean
    public DefaultWebSessionManager sessionManager() {
        DefaultWebSessionManager sessionManager = new DefaultWebSessionManager();
        sessionManager.setSessionValidationSchedulerEnabled(false);
        sessionManager.setSessionIdUrlRewritingEnabled(false);
        sessionManager.setSessionIdCookieEnabled(false);
        return sessionManager;
    }

    /**
     * 安全管理器
     */
    @Bean("securityManager")
    public DefaultWebSecurityManager securityManager(JwtRealm appJwtRealm, DefaultWebSessionManager sessionManager) {
        DefaultWebSecurityManager securityManager = new DefaultWebSecurityManager();
        securityManager.setRealm(appJwtRealm);
        securityManager.setSessionManager(sessionManager);
        securityManager.setRememberMeManager(null);
        return securityManager;
    }

    /**
     * Shiro 过滤器工厂
     * <p>
     * 注册 JwtFilter 并构建过滤链，yml 白名单 anon 放行，其余请求一律走 jwt 认证
     */
    @Bean("shiroFilterFactoryBean")
    public ShiroFilterFactoryBean shiroFilterFactoryBean(
            SecurityManager securityManager,
            ShiroFilterProperties filterProperties) {
        ShiroFilterConfiguration config = new ShiroFilterConfiguration();
        config.setFilterOncePerRequest(true);

        ShiroFilterFactoryBean shiroFilter = new ShiroFilterFactoryBean();
        shiroFilter.setSecurityManager(securityManager);
        shiroFilter.setShiroFilterConfiguration(config);

        Map<String, Filter> filters = new HashMap<>();
        filters.put("jwt", new JwtFilter());
        shiroFilter.setFilters(filters);

        shiroFilter.setFilterChainDefinitionMap(buildFilterChain(filterProperties));
        return shiroFilter;
    }

    /**
     * 注册授权切面
     */
    @Bean
    public AuthorizationAttributeSourceAdvisor authorizationAttributeSourceAdvisor(SecurityManager securityManager) {
        AuthorizationAttributeSourceAdvisor advisor = new AuthorizationAttributeSourceAdvisor();
        advisor.setSecurityManager(securityManager);
        return advisor;
    }

    /**
     * 构建过滤器链
     * <p>
     * yml 白名单按序 anon，其余路径兜底 jwt
     */
    private Map<String, String> buildFilterChain(ShiroFilterProperties filterProperties) {
        Map<String, String> filterMap = new LinkedHashMap<>();
        List<String> anonPaths = filterProperties.getAnonPaths();
        if (anonPaths != null) {
            for (String path : anonPaths) {
                filterMap.put(path, "anon");
            }
        }
        filterMap.put("/**", "jwt");
        return filterMap;
    }
}
