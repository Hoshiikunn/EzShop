package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssFileEntity;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssFilePageVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * OSS文件记录业务接口
 */
public interface SysOssFileService extends BaseService<SysOssFileEntity> {

    /**
     * 文件记录分页查询
     *
     * @param dto 文件记录分页条件查询参数
     * @return 文件记录分页数据
     */
    Page<SysOssFilePageVO> pageOssFile(SysOssFilePageDTO dto);
}