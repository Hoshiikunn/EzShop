package cn.hoshiikunn.ezshop.modules.app.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.dto.AppMemberNicknameDTO;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.service.AppProfileService;
import cn.hoshiikunn.ezshop.modules.app.vo.AppMemberProfileVO;
import cn.hoshiikunn.ezshop.modules.security.member.SecurityMember;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.MEMBER_AVATAR;
import static cn.hoshiikunn.ezshop.result.ResultCode.BAD_REQUEST;
import static cn.hoshiikunn.ezshop.result.ResultCode.PAYLOAD_TOO_LARGE;

/**
 * 会员个人资料业务实现类
 *
 * @author Hoshiikunn 2026-12-29
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppProfileServiceImpl implements AppProfileService {

    private final AppMemberService appMemberService;
    private final OssUploadService ossUploadService;

    /**
     * 昵称最大长度
     */
    private static final int NICKNAME_MAX_LENGTH = 30;

    @Override
    public AppMemberProfileVO getProfile() {
        AppMemberEntity member = appMemberService.getById(SecurityMember.requireMemberId());
        if (member == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }

        AppMemberProfileVO vo = BeanUtil.toBean(member, AppMemberProfileVO.class);
        vo.setMemberId(member.getId());
        // 头像存 objectKey 组装 VO 时现签短期访问链接 失败降级为默认展示
        try {
            if (StrUtil.isNotBlank(member.getAvatarKey())) {
                vo.setAvatarKey(ossUploadService.sign(MEMBER_AVATAR, member.getAvatarKey()));
            }
        } catch (Exception e) {
            log.warn("会员头像签名失败 已降级返回 memberId={} objectKey={}", member.getId(), member.getAvatarKey(), e);
            vo.setAvatarKey(null);
        }

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeNickname(AppMemberNicknameDTO dto) {
        Long memberId = SecurityMember.requireMemberId();
        String nickname = StrUtil.trim(dto.getNewNickname());
        // 长度按码点计 上限 30
        if (nickname.codePointCount(0, nickname.length()) > NICKNAME_MAX_LENGTH) {
            throw new BusinessException(BAD_REQUEST, "昵称长度不可超过 30 个字符");
        }

        AppMemberEntity member = appMemberService.getById(memberId);
        if (member == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }
        // 昵称未变化时直接返回
        if (StrUtil.equals(member.getNickname(), nickname)) {
            return;
        }

        AppMemberEntity update = new AppMemberEntity();
        update.setId(memberId);
        update.setNickname(nickname);
        boolean updated = appMemberService.updateById(update);
        if (!updated) {
            throw new BusinessException(MEMBER_NOT_FOUND, "昵称修改失败，请刷新后重试");
        }
    }

    @Override
    public OssUploadResult changeAvatar(MultipartFile file) {
        Long memberId = SecurityMember.requireMemberId();
        // 检查会员是否存在
        if (appMemberService.getById(memberId) == null) {
            throw new BusinessException(MEMBER_NOT_FOUND);
        }

        // 上传新头像 配置禁用等按会员端语境转译
        OssUploadResult result;
        try {
            result = ossUploadService.upload(file, MEMBER_AVATAR);
        } catch (BusinessException e) {
            if (BAD_REQUEST.getCode().equals(e.getCode())
                    || PAYLOAD_TOO_LARGE.getCode().equals(e.getCode())) {
                throw e;
            }
            throw new BusinessException(e.getCode(), "头像更换失败，请重试", e);
        }

        // 落库/登记/标记同事务 失败回收新对象
        String unmarkedOldKey;
        try {
            unmarkedOldKey = appMemberService.updateAvatarKey(memberId, result.getObjectKey(), file.getSize());
        } catch (RuntimeException e) {
            deleteQuietly(result.getObjectKey());
            throw e;
        }
        // 未登记历史头像 事务外直删
        if (unmarkedOldKey != null) {
            deleteQuietly(unmarkedOldKey);
        }
        return result;
    }

    /**
     * 尽力删除对象 失败仅记录
     */
    private void deleteQuietly(String objectKey) {
        try {
            ossUploadService.delete(MEMBER_AVATAR, objectKey);
        } catch (Exception e) {
            log.warn("OSS 对象删除失败 objectKey={}", objectKey, e);
        }
    }
}
