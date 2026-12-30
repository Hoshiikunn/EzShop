package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigAddDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigCredentialDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigUpdateDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigListVO;

import java.util.List;

/**
 * OSS配置 业务接口层
 *
 * @author Hoshiikunn 2026-12-02
 */
public interface SysOssConfigService extends BaseService<SysOssConfigEntitySys> {

    /**
     * 获取OSS配置列表
     *
     * @return OSS配置列表
     */
    List<SysOssConfigListVO> getOssConfigList();

    /**
     * 获取OSS配置详情
     *
     * @param id OSS配置ID
     * @return OSS配置详情
     */
    SysOssConfigInfoVO getOssConfigInfo(Long id);

    /**
     * 添加OSS配置
     *
     * @param dto OSS配置新增参数
     */
    void addOssConfig(SysOssConfigAddDTO dto);

    /**
     * 修改OSS配置
     *
     * @param dto OSS配置修改参数
     */
    void updateOssConfig(SysOssConfigUpdateDTO dto);

    /**
     * 更换OSS配置凭证
     * <p>
     * 更换 AK / SK 凭证
     *
     * @param dto OSS配置更换凭证参数
     */
    void changeOssConfigCredential(SysOssConfigCredentialDTO dto);

    /**
     * 删除OSS配置
     *
     * @param id 配置ID
     */
    void deleteOssConfig(Long id);

    /**
     * 变更OSS配置状态
     *
     * @param dto OSS配置状态参数
     */
    void changeOssConfigStatus(SysOssConfigStatusDTO dto);

    /**
     * 连通性测试
     *
     * @param id 配置ID
     */
    void checkConnectivity(Long id);
}
