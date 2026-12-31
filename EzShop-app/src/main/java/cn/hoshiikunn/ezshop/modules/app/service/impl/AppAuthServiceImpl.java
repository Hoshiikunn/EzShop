package cn.hoshiikunn.ezshop.modules.app.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.enums.MemberStatusEnum;
import cn.hoshiikunn.ezshop.modules.app.service.AppAuthService;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.modules.app.wechat.WeChatClient;
import cn.hoshiikunn.ezshop.modules.app.wechat.WeChatSession;
import cn.hoshiikunn.ezshop.modules.security.member.SecurityMember;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_DISABLED;

/**
 * 前台认证业务实现类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Service
@RequiredArgsConstructor
public class AppAuthServiceImpl implements AppAuthService {

    private final AppMemberService appMemberService;
    private final WeChatClient weChatClient;
    private final TokenService appTokenService;

    @Override
    public AppLoginVO login(String code, HttpServletRequest request) {
        WeChatSession session = weChatClient.code2Session(code);
        String openid = session.getOpenid();

        // 按 openid 查会员 不存在则注册
        AppMemberEntity member = appMemberService.getByOpenid(openid);
        if (member == null) {
            member = new AppMemberEntity();
            member.setOpenid(openid);
            member.setUnionid(session.getUnionid());
            member.setNickname("微信用户");
            member.setStatus(MemberStatusEnum.ENABLE.getValue());
            try {
                appMemberService.save(member);
            } catch (DuplicateKeyException e) {
                // 并发首登
                member = appMemberService.getByOpenid(openid);
            }
        }

        if (MemberStatusEnum.DISABLE.getValue().equals(member.getStatus())) {
            throw new BusinessException(MEMBER_DISABLED);
        }

        AppLoginVO vo = appTokenService.issueToken(member.getId());
        vo.setMemberId(member.getId());
        vo.setNickname(member.getNickname());

        // 回写最后登录信息
        AppMemberEntity update = new AppMemberEntity();
        update.setId(member.getId());
        update.setLastLoginIp(IpUtils.getClientIp(request));
        update.setLastLoginTime(new Date());
        appMemberService.updateById(update);

        return vo;
    }

    @Override
    public void logout() {
        appTokenService.removeToken(SecurityMember.requireMemberId());
    }
}
