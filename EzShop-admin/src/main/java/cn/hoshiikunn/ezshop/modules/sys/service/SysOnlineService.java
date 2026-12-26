package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.modules.sys.vo.online.SysOnlineUserVO;

import java.util.List;

/**
 * 在线会话业务层
 *
 * @author Hoshiikunn 2026-12-26
 */
public interface SysOnlineService {

    /**
     * 列出在线会话
     *
     * @return 在线会话信息
     */
    List<SysOnlineUserVO> listOnline();

    /**
     * 强制下线
     *
     * @param userId 用户ID
     */
    void kick(Long userId);
}
