package cn.hoshiikunn.ezshop.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Shiro 过滤器链配置
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@ConfigurationProperties(prefix = "shiro")
public class ShiroFilterProperties {

    /**
     * 免认证白名单路径列表
     */
    private List<String> anonPaths = new ArrayList<>();
}
