package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.entity.AppMemberReadEntity;

import java.util.Collection;
import java.util.Map;

/**
 * 前台会员只读查询业务接口
 *
 * @author Hoshiikunn 2026-12-29
 */
public interface AppMemberQueryService extends BaseService<AppMemberReadEntity> {

    /**
     * 按会员ID集合批量翻译昵称
     *
     * @param memberIds 会员ID集合
     * @return 会员ID -> 昵称 空集合返回空 Map
     */
    Map<Long, String> getNicknameMapByIds(Collection<Long> memberIds);
}
