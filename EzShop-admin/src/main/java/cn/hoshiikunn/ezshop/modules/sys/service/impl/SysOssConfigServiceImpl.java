package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigAddDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigCredentialDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigUpdateDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssConfigService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigListVO;
import cn.hoshiikunn.ezshop.oss.OssCheckResult;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;

/**
 * OSS配置 业务实现类
 *
 * @author Hoshiikunn 2026-12-02
 */
@Service
@RequiredArgsConstructor
public class SysOssConfigServiceImpl extends BaseServiceImpl<SysOssConfigDao, SysOssConfigEntity>
        implements SysOssConfigService, OssConfigProvider {

    private final StringEncryptor stringEncryptor;
    private final OssStorageClientRegistry ossStorageClientRegistry;

    /**
     * 凭证掩码可见前缀长度
     */
    private static final int CREDENTIAL_VISIBLE_PREFIX = 6;
    /**
     * 凭证掩码可见后缀长度
     */
    private static final int CREDENTIAL_VISIBLE_SUFFIX = 4;
    /**
     * 凭证掩码占位符
     */
    private static final String CREDENTIAL_MASK = "****";

    @Override
    public List<SysOssConfigListVO> getOssConfigList() {
        // 查询全量配置 启用优先 最近更新优先
        List<SysOssConfigEntity> configs = this.lambdaQuery()
                .orderByDesc(SysOssConfigEntity::getStatus)
                .orderByDesc(SysOssConfigEntity::getUpdateTime)
                .list();

        // 实体转换 VO
        return BeanUtil.copyToList(configs, SysOssConfigListVO.class);
    }

    @Override
    public SysOssConfigInfoVO getOssConfigInfo(Long id) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(id);
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }

        // 实体转换 VO
        SysOssConfigInfoVO vo = BeanUtil.toBean(config, SysOssConfigInfoVO.class);
        // AK 掩码
        vo.setAccessKey(maskCredential(vo.getAccessKey()));
        // SK 库中密文 解密后掩码
        vo.setSecretKey(maskCredential(stringEncryptor.decrypt(config.getSecretKey())));
        return vo;
    }

    @Override
    public void addOssConfig(SysOssConfigAddDTO dto) {
        // 检查服务商受支持
        if (OssProviderEnum.fromValue(dto.getProvider()) == null) {
            throw new BusinessException(OSS_PROVIDER_NOT_SUPPORTED);
        }

        // 检查配置键唯一性
        boolean keyExists = this.lambdaQuery()
                .eq(SysOssConfigEntity::getConfigKey, dto.getConfigKey())
                .exists();
        if (keyExists) {
            throw new BusinessException(OSS_CONFIG_KEY_EXISTS);
        }

        // DTO转实体
        SysOssConfigEntity entity = BeanUtil.toBean(dto, SysOssConfigEntity.class);
        // 去除左右空格
        entity.setAccessKey(StrUtil.trim(entity.getAccessKey()));
        entity.setSecretKey(StrUtil.trim(entity.getSecretKey()));

        // 掩码值防御 详情掩码串不可作为新凭证回写
        if (StrUtil.contains(entity.getAccessKey(), CREDENTIAL_MASK)
                || StrUtil.contains(entity.getSecretKey(), CREDENTIAL_MASK)) {
            throw new BusinessException(OSS_CREDENTIAL_MASKED);
        }

        // SK 加密
        entity.setSecretKey(stringEncryptor.encrypt(entity.getSecretKey()));
        // 归一化 空串统一为null
        entity.setRegion(StrUtil.blankToDefault(dto.getRegion(), null));
        entity.setPrefix(StrUtil.blankToDefault(dto.getPrefix(), null));
        entity.setDomain(StrUtil.blankToDefault(dto.getDomain(), null));
        entity.setRemark(StrUtil.blankToDefault(dto.getRemark(), null));
        // 初始状态启用
        entity.setStatus(ENABLE.getValue());

        // 写库
        try {
            this.save(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(OSS_CONFIG_KEY_EXISTS);
        }
    }

    @Override
    public void updateOssConfig(SysOssConfigUpdateDTO dto) {
        // 检查服务商受支持
        if (OssProviderEnum.fromValue(dto.getProvider()) == null) {
            throw new BusinessException(OSS_PROVIDER_NOT_SUPPORTED);
        }

        // 检查配置存在性
        SysOssConfigEntity config = this.getById(dto.getId());
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "被修改的OSS配置不存在");
        }

        SysOssConfigEntity updateEntity = new SysOssConfigEntity();
        updateEntity.setConfigName(dto.getConfigName());
        updateEntity.setProvider(dto.getProvider());
        updateEntity.setEndpoint(dto.getEndpoint());
        updateEntity.setBucketName(dto.getBucketName());

        boolean updated = this.update(updateEntity, Wrappers.<SysOssConfigEntity>lambdaUpdate()
                .eq(SysOssConfigEntity::getId, dto.getId())
                .set(SysOssConfigEntity::getRegion, StrUtil.blankToDefault(dto.getRegion(), null))
                .set(SysOssConfigEntity::getPrefix, StrUtil.blankToDefault(dto.getPrefix(), null))
                .set(SysOssConfigEntity::getDomain, StrUtil.blankToDefault(dto.getDomain(), null))
                .set(SysOssConfigEntity::getRemark, StrUtil.blankToDefault(dto.getRemark(), null)));

        // 更新行数为 0 说明配置已被并发删除
        if (!updated) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }
    }

    @Override
    public void changeOssConfigCredential(SysOssConfigCredentialDTO dto) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(dto.getId());
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }

        // 去首尾空白 空白字段沿用原值
        String accessKey = StrUtil.trim(dto.getAccessKey());
        String secretKey = StrUtil.trim(dto.getSecretKey());
        if (StrUtil.isBlank(accessKey) && StrUtil.isBlank(secretKey)) {
            throw new BusinessException(OSS_CREDENTIAL_REQUIRED);
        }

        // 掩码值防御 详情掩码串不可作为新凭证回写
        if (StrUtil.contains(accessKey, CREDENTIAL_MASK) || StrUtil.contains(secretKey, CREDENTIAL_MASK)) {
            throw new BusinessException(OSS_CREDENTIAL_MASKED);
        }

        // 组装要更换的凭证列
        SysOssConfigEntity updateEntity = new SysOssConfigEntity();
        updateEntity.setId(config.getId());
        if (StrUtil.isNotBlank(accessKey)) {
            updateEntity.setAccessKey(accessKey);
        }
        // SK加密
        if (StrUtil.isNotBlank(secretKey)) {
            updateEntity.setSecretKey(stringEncryptor.encrypt(secretKey));
        }

        // 更新行数为 0 说明配置已被并发删除
        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }
    }

    @Override
    public void deleteOssConfig(Long id) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(id);
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "被删除的OSS配置不存在");
        }

        boolean removed = this.removeById(id);
        if (!removed) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "被删除的OSS配置不存在");
        }
    }

    @Override
    public void changeOssConfigStatus(SysOssConfigStatusDTO dto) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(dto.getId());
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "被变更的OSS配置不存在");
        }

        // 已是目标状态就直接返回
        if (config.getStatus().equals(dto.getStatus())) {
            return;
        }

        // 变更状态
        this.lambdaUpdate()
                .eq(SysOssConfigEntity::getId, config.getId())
                .set(SysOssConfigEntity::getStatus, dto.getStatus())
                .update();
    }

    @Override
    public void checkConnectivity(Long id) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(id);
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "被测试的OSS配置不存在");
        }

        // 未接入的运营商在注册表处拒绝
        OssProviderEnum provider = OssProviderEnum.fromValue(config.getProvider());
        if (provider == null) {
            throw new BusinessException(OSS_PROVIDER_NOT_SUPPORTED);
        }
        OssStorageClient client = ossStorageClientRegistry.get(provider);

        // 连通性探测 失败转业务异常
        OssCheckResult result = client.check(toClientConfig(config));
        if (!result.isSuccess()) {
            throw new BusinessException(OSS_CONFIG_CHECK_FAILED,
                    "连通性测试未通过，请检查 OSS 配置 (" + result.getReason() + ")");
        }
    }

    /**
     * 凭证掩码
     */
    private String maskCredential(String credential) {
        if (StrUtil.isBlank(credential)) {
            return credential;
        }
        if (credential.length() <= CREDENTIAL_VISIBLE_PREFIX + CREDENTIAL_VISIBLE_SUFFIX) {
            return CREDENTIAL_MASK;
        }
        return credential.substring(0, CREDENTIAL_VISIBLE_PREFIX)
                + CREDENTIAL_MASK
                + credential.substring(credential.length() - CREDENTIAL_VISIBLE_SUFFIX);
    }

    @Override
    public OssClientConfig getConfig(String configKey) {
        // 按配置键取配置 不校验启用状态
        return toClientConfig(getEntityByKey(configKey));
    }

    @Override
    public OssClientConfig getEnabledConfig(String configKey) {
        // 取配置并校验启用状态
        SysOssConfigEntity config = getEntityByKey(configKey);
        if (!ENABLE.getValue().equals(config.getStatus())) {
            throw new BusinessException(OSS_CONFIG_DISABLED);
        }

        return toClientConfig(config);
    }

    /**
     * 按配置键取配置实体
     *
     * @param configKey 配置键
     * @return 配置实体
     */
    private SysOssConfigEntity getEntityByKey(String configKey) {
        SysOssConfigEntity config = this.lambdaQuery()
                .eq(SysOssConfigEntity::getConfigKey, configKey)
                .one();
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST, "OSS配置「" + configKey + "」不存在");
        }

        return config;
    }

    /**
     * 实体转换客户端配置 SK解密
     *
     * @param config 配置实体
     * @return 客户端配置
     */
    private OssClientConfig toClientConfig(SysOssConfigEntity config) {
        OssClientConfig clientConfig = BeanUtil.toBean(config, OssClientConfig.class);
        clientConfig.setSecretKey(stringEncryptor.decrypt(config.getSecretKey()));
        return clientConfig;
    }
}
