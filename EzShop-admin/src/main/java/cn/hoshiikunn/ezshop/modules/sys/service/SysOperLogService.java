package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.log.SysOperLogPageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOperLogEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.log.SysOperLogPageVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Set;

/**
 * 登录日志业务接口
 *
 * @author Hoshiikunn 2026-11-27
 */
public interface SysOperLogService extends BaseService<SysOperLogEntitySys> {

    /**
     * 操作日志分页查询
     *
     * @param dto 操作日志分页条件查询参数
     * @return 操作日志分页数据
     */
    Page<SysOperLogPageVO> pageOperLog(SysOperLogPageDTO dto);

    /**
     * 批量删除操作日志
     *
     * @param operIds 操作日志ID集合
     */
    void batchDeleteOperLogs(Set<Long> operIds);
}
