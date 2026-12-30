package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOnlineService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.online.SysOnlineUserVO;
import cn.hutool.core.bean.BeanUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.ONLINE_SELF_KICK_FORBIDDEN;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.ONLINE_SUPER_ADMIN_KICK_FORBIDDEN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;

/**
 * 在线会话业务实现类
 *
 * @author Hoshiikunn 2026-12-26
 */
@Service
@RequiredArgsConstructor
public class SysOnlineServiceImpl implements SysOnlineService {

    private final TokenService tokenService;
    private final SysUserService userService;

    @Override
    public List<SysOnlineUserVO> listOnline() {
        Set<Long> userIds = tokenService.listOnlineUserIds();
        if (userIds.isEmpty()) {
            return Collections.emptyList();
        }
        return userService.listByIds(userIds).stream()
                .map(this::toVO)
                .sorted(Comparator.comparing(SysOnlineUserVO::getLastLoginTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    @Override
    public void kick(Long userId) {
        // 禁踢自己
        if (SecurityUser.requireUserId().equals(userId)) {
            throw new BusinessException(ONLINE_SELF_KICK_FORBIDDEN);
        }
        SysUserEntitySys user = userService.getById(userId);
        // 用户不存在即无会话 静默幂等
        if (user == null) {
            return;
        }
        // 禁踢超管
        if (IS_SUPER_ADMIN.getValue().equals(user.getIsSuperAdmin())) {
            throw new BusinessException(ONLINE_SUPER_ADMIN_KICK_FORBIDDEN);
        }
        tokenService.removeToken(userId);
    }

    /**
     * 实体转在线会话 VO，并回填用户ID
     *
     * @param user 用户实体
     * @return 在线会话 VO
     */
    private SysOnlineUserVO toVO(SysUserEntitySys user) {
        SysOnlineUserVO vo = BeanUtil.toBean(user, SysOnlineUserVO.class);
        // 实体 id 与 VO userId 异名 BeanUtil 不拷 手工回填
        vo.setUserId(user.getId());
        return vo;
    }
}
