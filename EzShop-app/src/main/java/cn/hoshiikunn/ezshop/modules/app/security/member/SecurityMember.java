package cn.hoshiikunn.ezshop.modules.app.security.member;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;

import static cn.hoshiikunn.ezshop.result.ResultCode.UNAUTHORIZED;

/**
 * 当前登录会员工具
 *
 * @author Hoshiikunn 2026-12-28
 */
public class SecurityMember {

    private SecurityMember() {
    }

    /**
     * 获取当前 Subject
     * <p>
     * 非 Web 线程或 Shiro 上下文未绑定时返回 null
     *
     * @return 当前 Subject；不可用时返回 null
     */
    public static Subject getSubject() {
        try {
            return SecurityUtils.getSubject();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前登录会员 ID
     * <p>
     * 未认证或身份类型不符时返回 null，调用方需自行判空
     *
     * @return 当前 memberId；无登录上下文时返回 null
     */
    public static Long getMemberId() {
        Subject subject = getSubject();
        if (subject == null) {
            return null;
        }
        Object principal = subject.getPrincipal();
        return principal instanceof Long ? (Long) principal : null;
    }

    /**
     * 获取当前登录会员 ID
     * <p>
     * 必须存在登录上下文
     *
     * @return 当前 memberId
     * @throws BusinessException 登录上下文缺失或身份类型不符时抛出
     */
    public static Long requireMemberId() {
        Long memberId = getMemberId();
        if (memberId == null) {
            throw new BusinessException(UNAUTHORIZED);
        }
        return memberId;
    }
}
