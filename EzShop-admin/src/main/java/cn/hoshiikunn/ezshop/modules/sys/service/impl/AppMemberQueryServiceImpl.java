package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.modules.sys.dao.AppMemberReadDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.AppMemberReadEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.AppMemberQueryService;
import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 前台会员只读查询业务实现类
 *
 * @author Hoshiikunn 2026-12-29
 */
@Service
public class AppMemberQueryServiceImpl extends BaseServiceImpl<AppMemberReadDao, AppMemberReadEntity>
        implements AppMemberQueryService {

    @Override
    public Map<Long, String> getNicknameMapByIds(Collection<Long> memberIds) {
        // 空集合直接返回
        if (memberIds == null || memberIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return this.listByIds(memberIds).stream()
                .filter(member -> StrUtil.isNotBlank(member.getNickname()))
                .collect(Collectors.toMap(AppMemberReadEntity::getId, AppMemberReadEntity::getNickname));
    }
}
