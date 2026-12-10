package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * OSS 配置提供者
 */
@Component
public interface OssConfigProvider {

    /**
     * 按配置键获取启用的配置
     *
     * @param configKey 配置键
     * @return 启用的配置
     * @throws BusinessException 配置不存在或未启用时抛出
     */
    OssClientConfig getEnabledConfig(String configKey);
}