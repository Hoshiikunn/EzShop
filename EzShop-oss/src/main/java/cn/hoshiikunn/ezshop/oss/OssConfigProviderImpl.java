package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.dao.OssConfigDao;
import cn.hoshiikunn.ezshop.oss.entity.OssConfigEntitySys;
import cn.hutool.core.bean.BeanUtil;
import lombok.RequiredArgsConstructor;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.stereotype.Service;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;

/**
 * OSS 配置提供者实现类
 * <p>
 * 读取 sys_oss_config 并解密 SecretKey 组装客户端配置
 *
 * @author Hoshiikunn 2026-12-29
 */
@Service
@RequiredArgsConstructor
public class OssConfigProviderImpl extends BaseServiceImpl<OssConfigDao, OssConfigEntitySys>
        implements OssConfigProvider {

    private final StringEncryptor stringEncryptor;

    /**
     * 启用状态
     */
    private static final Integer ENABLE = 1;

    @Override
    public OssClientConfig getConfig(String configKey) {
        return toClientConfig(getEntityByKey(configKey));
    }

    @Override
    public OssClientConfig getEnabledConfig(String configKey) {
        OssConfigEntitySys config = getEntityByKey(configKey);
        if (!ENABLE.equals(config.getStatus())) {
            throw new BusinessException(OSS_CONFIG_DISABLED);
        }

        return toClientConfig(config);
    }

    /**
     * 按配置键取实体
     *
     * @param configKey 配置键
     * @return 配置实体
     */
    private OssConfigEntitySys getEntityByKey(String configKey) {
        OssConfigEntitySys config = this.lambdaQuery()
                .eq(OssConfigEntitySys::getConfigKey, configKey)
                .one();
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "OSS配置「" + configKey + "」不存在");
        }

        return config;
    }

    /**
     * 实体转客户端配置
     * <p>
     * 解密 SecretKey 后组装
     *
     * @param config 配置实体
     * @return 客户端配置
     */
    private OssClientConfig toClientConfig(OssConfigEntitySys config) {
        OssClientConfig clientConfig = BeanUtil.toBean(config, OssClientConfig.class);
        clientConfig.setSecretKey(stringEncryptor.decrypt(config.getSecretKey()));
        return clientConfig;
    }
}
