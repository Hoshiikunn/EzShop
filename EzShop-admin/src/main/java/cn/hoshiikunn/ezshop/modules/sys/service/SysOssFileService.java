package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssFileEntity;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFileCleanVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFilePageVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Set;

/**
 * OSS文件记录业务接口
 *
 * @author Hoshiikunn 2026-12-13
 */
public interface SysOssFileService extends BaseService<SysOssFileEntity> {

    /**
     * 文件记录分页查询
     *
     * @param dto 文件记录分页条件查询参数
     * @return 文件记录分页数据
     */
    Page<SysOssFilePageVO> pageOssFile(SysOssFilePageDTO dto);

    /**
     * 清理待清理文件
     * <p>
     * 删除对象成功后删除文件记录
     *
     * @return 本次清理成功的文件数
     */
    int cleanPendingFiles();

    /**
     * 批量删除文件记录
     *
     * @param fileIds 文件ID集合
     */
    void batchDeleteFiles(Set<Long> fileIds);

    /**
     * 手动对账清理
     *
     * @return 手动对账清理结果
     */
    SysOssFileCleanVO cleanManually();

    /**
     * 签名预览 URL
     *
     * @param id 文件ID
     * @return 预览 URL
     */
    String signPreviewUrl(Long id);
}