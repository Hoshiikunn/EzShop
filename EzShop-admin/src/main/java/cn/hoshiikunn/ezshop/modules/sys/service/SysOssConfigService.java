package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;

import java.util.List;

/**
 * OSS配置 业务接口层
 */
public interface SysOssConfigService extends BaseService<SysOssConfigEntity> {

    /**
     * 获取OSS配置列表
     *
     * @return OSS配置列表
     */
    List<SysOssConfigVO> getOssConfigList();

    /**
     * 获取OSS配置详情
     *
     * @param id OSS配置ID
     * @return OSS配置详情
     */
    SysOssConfigVO getOssConfigInfo(Long id);

    /**
     * 添加OSS配置
     *
     * @param dto OSS配置参数
     */
    void addOssConfig(SysOssConfigDTO dto);
}
