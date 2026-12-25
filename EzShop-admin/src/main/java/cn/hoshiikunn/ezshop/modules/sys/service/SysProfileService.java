package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysProfilePasswordDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysProfileUsernameDTO;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.SysProfileVO;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 个人资料业务接口
 *
 * @author Hoshiikunn 2026-11-23
 */
public interface SysProfileService {

    /**
     * 查询个人资料
     */
    SysProfileVO getProfile();

    /**
     * 获取当前登录用户所绑定的角色
     *
     * @return 角色名称集合
     */
    List<String> getRoles();

    /**
     * 修改当前登录用户密码
     *
     * @param dto 修改密码参数
     */
    void changePassword(SysProfilePasswordDTO dto);

    /**
     * 修改当前登录用户用户名
     *
     * @param dto 修改用户名参数
     */
    void changeUsername(SysProfileUsernameDTO dto);

    /**
     * 获取当前登录用户权限标识
     */
    List<String> getPermissions();

    /**
     * 更换当前登录用户头像
     *
     * @param file 头像文件
     * @return 对象键与可即时预览的签名 URL
     */
    OssUploadResult changeAvatar(MultipartFile file);
}
