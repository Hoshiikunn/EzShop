package cn.hoshiikunn.ezshop.modules.app.member.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.member.dao.AppMemberDao;
import cn.hoshiikunn.ezshop.modules.app.member.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.member.enums.MemberStatusEnum;
import cn.hoshiikunn.ezshop.modules.app.member.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.modules.app.member.wechat.WeChatClient;
import cn.hoshiikunn.ezshop.modules.app.member.wechat.WeChatSession;
import cn.hoshiikunn.ezshop.modules.app.security.member.SecurityMember;
import cn.hoshiikunn.ezshop.modules.app.security.token.TokenService;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploaderType;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_DISABLED;
import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.MEMBER_AVATAR;

/**
 * 前台会员业务实现类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Service
@RequiredArgsConstructor
public class AppMemberServiceImpl extends BaseServiceImpl<AppMemberDao, AppMemberEntity> implements AppMemberService {

    private final WeChatClient weChatClient;
    private final TokenService appTokenService;
    private final OssFileRecorder ossFileRecorder;

    @Override
    public AppLoginVO login(String code, HttpServletRequest request) {
        WeChatSession session = weChatClient.code2Session(code);
        String openid = session.getOpenid();

        // 按 openid 查会员 不存在则注册
        AppMemberEntity member = this.lambdaQuery()
                .eq(AppMemberEntity::getOpenid, openid)
                .one();
        if (member == null) {
            member = new AppMemberEntity();
            member.setOpenid(openid);
            member.setUnionid(session.getUnionid());
            member.setNickname("微信用户");
            member.setStatus(MemberStatusEnum.ENABLE.getValue());
            this.save(member);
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
        this.updateById(update);

        return vo;
    }

    @Override
    public void logout() {
        appTokenService.removeToken(SecurityMember.requireMemberId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String updateAvatarKey(Long memberId, String objectKey, long size) {
        AppMemberEntity member = this.getById(memberId);
        if (member == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }

        AppMemberEntity update = new AppMemberEntity();
        update.setId(memberId);
        update.setAvatarKey(objectKey);
        boolean updated = this.updateById(update);
        if (!updated) {
            throw new BusinessException(MEMBER_NOT_FOUND, "头像更换失败，请刷新后重试");
        }

        // 登记新头像
        ossFileRecorder.registerUsed(MEMBER_AVATAR, objectKey, size, OssUploaderType.MEMBER);

        // 旧头像标记待清理 未登记的历史头像交调用方事务外直删
        String oldObjectKey = member.getAvatarKey();
        if (StrUtil.isNotBlank(oldObjectKey) && !StrUtil.equals(oldObjectKey, objectKey)) {
            if (!ossFileRecorder.markPendingClean(oldObjectKey)) {
                return oldObjectKey;
            }
        }
        return null;
    }
}
