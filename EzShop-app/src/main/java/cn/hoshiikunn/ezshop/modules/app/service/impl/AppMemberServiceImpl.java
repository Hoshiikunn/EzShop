package cn.hoshiikunn.ezshop.modules.app.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.dao.AppMemberDao;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.MEMBER_AVATAR;
import static cn.hoshiikunn.ezshop.oss.OssUploaderType.MEMBER;

/**
 * 会员数据业务实现类
 *
 * @author Hoshiikunn 2026-12-30
 */
@Service
@RequiredArgsConstructor
public class AppMemberServiceImpl extends BaseServiceImpl<AppMemberDao, AppMemberEntity> implements AppMemberService {

    private final OssFileRecorder ossFileRecorder;

    @Override
    public AppMemberEntity getByOpenid(String openid) {
        return this.lambdaQuery()
                .eq(AppMemberEntity::getOpenid, openid)
                .one();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String updateAvatarKey(Long memberId, String objectKey, long size) {
        // 检查会员是否存在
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
        ossFileRecorder.registerUsed(MEMBER_AVATAR, objectKey, size, MEMBER);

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
