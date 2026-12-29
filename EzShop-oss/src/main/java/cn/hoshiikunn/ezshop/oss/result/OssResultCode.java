package cn.hoshiikunn.ezshop.oss.result;

import cn.hoshiikunn.ezshop.result.IResultCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * OSS 存储业务响应码
 *
 * <h5>模块号段登记</h5>
 * <ul>
 *     <li>301 - OSS 存储模块</li>
 * </ul>
 *
 * @author Hoshiikunn 2026-12-29
 */
@Getter
@AllArgsConstructor
public enum OssResultCode implements IResultCode {

    // ==================== OSS 存储模块 - 301 ====================
    OSS_CONFIG_NOT_EXIST(301001, "OSS配置不存在"),
    OSS_CONFIG_DISABLED(301002, "OSS配置已禁用"),
    OSS_CONFIG_KEY_EXISTS(301003, "OSS配置键已存在"),
    OSS_CREDENTIAL_REQUIRED(301004, "请至少填写一项要更换的凭证"),
    OSS_PROVIDER_NOT_SUPPORTED(301005, "OSS服务商暂不支持"),
    OSS_CONFIG_CHECK_FAILED(301006, "OSS配置连通性测试失败"),
    OSS_FILE_NOT_FOUND(301007, "文件不存在"),
    OSS_CREDENTIAL_MASKED(301008, "凭证不可提交掩码值，请填写完整凭证"),

    ;

    // 响应码
    private final Integer code;
    // 消息内容
    private final String msg;
}
