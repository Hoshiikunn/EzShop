package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssConfigService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Service;

import java.util.List;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;

/**
 * OSS配置 业务实现类
 */
@Service
public class SysOssConfigServiceImpl extends BaseServiceImpl<SysOssConfigDao, SysOssConfigEntity> implements SysOssConfigService {

    @Override
    public List<SysOssConfigVO> getOssConfigList() {
        // 查询全量配置 默认优先 启用优先 最近更新优先
        List<SysOssConfigEntity> configs = this.list(Wrappers.<SysOssConfigEntity>lambdaQuery()
                .orderByDesc(SysOssConfigEntity::getIsDefault)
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
}
