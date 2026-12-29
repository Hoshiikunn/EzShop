package cn.hoshiikunn.ezshop.oss;

/**
 * OSS 配置提供者
 *
 * @author Hoshiikunn 2026-12-10
 */
public interface OssConfigProvider {

    /**
     * 按配置键获取配置
     * <p>
     * 不校验启用状态
     *
     * @param configKey 配置键
     * @return 客户端配置
     */
    OssClientConfig getConfig(String configKey);

    /**
     * 按配置键获取启用的配置
     *
     * @param configKey 配置键
     * @return 客户端配置
     */
    OssClientConfig getEnabledConfig(String configKey);
}
