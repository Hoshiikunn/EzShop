package cn.hoshiikunn.ezshop.common.result;

import cn.hoshiikunn.ezshop.result.IResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会员端业务响应码
 *
 * <h5>模块号段登记</h5>
 * <ul>
 *     <li>201 - 会员模块</li>
 * </ul>
 *
 * @author Hoshiikunn 2026-12-28
 */
@Getter
@AllArgsConstructor
public enum AppResultCode implements IResultCode {

    // ==================== 会员模块 - 201 ====================
    WECHAT_LOGIN_FAILED(201001, "微信登录失败，请重试"),
    MEMBER_DISABLED(201002, "账号已被禁用"),
    MEMBER_NOT_FOUND(201003, "会员不存在"),

    ;

    // 响应码
    private final Integer code;
    // 消息内容
    private final String msg;
}
