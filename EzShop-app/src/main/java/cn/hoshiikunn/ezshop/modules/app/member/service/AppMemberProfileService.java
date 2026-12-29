package cn.hoshiikunn.ezshop.modules.app.member.service;

import cn.hoshiikunn.ezshop.modules.app.member.dto.AppMemberNicknameDTO;
import cn.hoshiikunn.ezshop.modules.app.member.vo.AppMemberProfileVO;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import org.springframework.web.multipart.MultipartFile;

/**
 * 会员个人资料业务层
 *
 * @author Hoshiikunn 2026-12-29
 */
public interface AppMemberProfileService {

    /**
     * 查看当前会员个人资料
     * <p>
     * 头像现签短期访问链接 失败降级为 null
     *
     * @return 个人资料
     */
    AppMemberProfileVO getProfile();

    /**
     * 修改当前会员昵称
     *
     * @param dto 新昵称参数
     */
    void changeNickname(AppMemberNicknameDTO dto);

    /**
     * 更换当前会员头像
     * <p>
     * 上传新头像并登记 标记旧头像 失败回收新对象
     *
     * @param file 头像文件
     * @return 对象键与签名访问 URL
     */
    OssUploadResult changeAvatar(MultipartFile file);
}
