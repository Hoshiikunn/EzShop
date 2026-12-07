package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssConfigService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_KEY_EXISTS;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;

/**
 * OSS配置 业务实现类
 */
@Service
public class SysOssConfigServiceImpl extends BaseServiceImpl<SysOssConfigDao, SysOssConfigEntity> implements SysOssConfigService {

    @Override
    public List<SysOssConfigVO> getOssConfigList() {
        // 查询全量配置 启用优先 最近更新优先
        List<SysOssConfigEntity> configs = this.list(Wrappers.<SysOssConfigEntity>lambdaQuery()
                .orderByDesc(SysOssConfigEntity::getStatus)
                .orderByDesc(SysOssConfigEntity::getUpdateTime));

        // 实体转换 VO
        return BeanUtil.copyToList(configs, SysOssConfigVO.class);
    }

    @Override
    public SysOssConfigVO getOssConfigInfo(Long id) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(id);
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }

        // 实体转换 VO
        return BeanUtil.toBean(config, SysOssConfigVO.class);
    }

    @Override
    public void addOssConfig(SysOssConfigDTO dto) {
        // 检查配置键唯一性
        long keyCount = this.count(Wrappers.<SysOssConfigEntity>lambdaQuery()
                .eq(SysOssConfigEntity::getConfigKey, dto.getConfigKey()));
        if (keyCount > 0) {
            throw new BusinessException(OSS_CONFIG_KEY_EXISTS);
        }

        // DTO转实体
        SysOssConfigEntity entity = BeanUtil.toBean(dto, SysOssConfigEntity.class);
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
    public void updateOssConfig(SysOssConfigDTO dto) {
        // 检查配置存在性
        SysOssConfigEntity config = this.getById(dto.getId());
        if (config == null) {
            throw new BusinessException(OSS_CONFIG_NOT_EXIST);
        }

        // DTO转实体 凭证与配置键不拷贝 沿用落库原值
        SysOssConfigEntity updateEntity = BeanUtil.toBean(dto, SysOssConfigEntity.class);
        // 归一化 空串统一为null
        updateEntity.setRegion(StrUtil.blankToDefault(dto.getRegion(), null));
        updateEntity.setPrefix(StrUtil.blankToDefault(dto.getPrefix(), null));
        updateEntity.setDomain(StrUtil.blankToDefault(dto.getDomain(), null));
        updateEntity.setRemark(StrUtil.blankToDefault(dto.getRemark(), null));

        // 写库
        this.updateById(updateEntity);
    }
}
