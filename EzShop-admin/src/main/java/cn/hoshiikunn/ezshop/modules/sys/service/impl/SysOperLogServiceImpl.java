package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOperLogDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.log.SysOperLogPageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOperLogEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOperLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.log.SysOperLogPageVO;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 操作日志业务实现类
 *
 * @author Hoshiikunn 2026-11-27
 */
@Service
@RequiredArgsConstructor
public class SysOperLogServiceImpl extends BaseServiceImpl<SysOperLogDao, SysOperLogEntitySys>
        implements SysOperLogService {

    private final SysUserService userService;

    @Override
    public Page<SysOperLogPageVO> pageOperLog(SysOperLogPageDTO dto) {
        // 构建分页实体
        Page<SysOperLogEntitySys> page = new Page<>(dto.getCurrent(), dto.getSize());

        // 分页查询并转换 VO
        Page<SysOperLogEntitySys> result = this.page(page, this.lambdaQuery()
                .like(StrUtil.isNotBlank(dto.getModule()), SysOperLogEntitySys::getModule, dto.getModule())
                .like(StrUtil.isNotBlank(dto.getOperation()), SysOperLogEntitySys::getOperation, dto.getOperation())
                .like(StrUtil.isNotBlank(dto.getUsername()), SysOperLogEntitySys::getUsername, dto.getUsername())
                .like(StrUtil.isNotBlank(dto.getIp()), SysOperLogEntitySys::getIp, dto.getIp())
                .eq(dto.getStatus() != null, SysOperLogEntitySys::getStatus, dto.getStatus())
                .ge(dto.getCreateTimeBegin() != null, SysOperLogEntitySys::getCreateTime, dto.getCreateTimeBegin())
                .le(dto.getCreateTimeEnd() != null, SysOperLogEntitySys::getCreateTime, dto.getCreateTimeEnd())
                .orderByDesc(SysOperLogEntitySys::getCreateTime)
                .orderByDesc(SysOperLogEntitySys::getId)
                .getWrapper());

        // 翻译操作人当前用户名
        Map<Long, String> usernameMap = userService.getUsernameMapByIds(
                result.getRecords().stream()
                        .map(SysOperLogEntitySys::getUserId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList()));

        // 转换 VO 并回填操作人
        return (Page<SysOperLogPageVO>) result.convert(log -> {
            SysOperLogPageVO vo = BeanUtil.toBean(log, SysOperLogPageVO.class);
            // 翻译不到时回退落库快照
            vo.setUsername(usernameMap.getOrDefault(log.getUserId(), log.getUsername()));
            return vo;
        });
    }

    @Override
    public void batchDeleteOperLogs(Set<Long> operIds) {
        if (operIds == null || operIds.isEmpty()) {
            return;
        }
        this.removeByIds(operIds);
    }
}
