package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * OSS 配置提供者
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Component
public interface OssConfigProvider {

    /**
     * 按配置键获取配置
     * <p>
     * 不校验启用状态
     *
     * @param configKey 配置键
     * @return 客户端配置
     * @throws BusinessException 配置不存在时抛出
     */
    OssClientConfig getConfig(String configKey);

    /**
     * 按配置键获取启用的配置
     *
     * @param configKey 配置键
     * @return 客户端配置
     * @throws BusinessException 配置不存在或已禁用时抛出
     */
    OssClientConfig getEnabledConfig(String configKey);
}