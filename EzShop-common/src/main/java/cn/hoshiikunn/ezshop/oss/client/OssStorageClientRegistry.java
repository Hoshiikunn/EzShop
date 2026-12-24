package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static cn.hoshiikunn.ezshop.result.ResultCode.NOT_IMPLEMENTED;

/**
 * OSS 存储客户端注册表
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Component
public class OssStorageClientRegistry {

    /**
     * 运营商策略映射
     */
    private final Map<OssProviderEnum, OssStorageClient> clients;

    /**
     * 构造注册表
     *
     * @param storageClients 容器内全部存储客户端策略
     */
    public OssStorageClientRegistry(List<OssStorageClient> storageClients) {
        this.clients = new EnumMap<>(OssProviderEnum.class);
        for (OssStorageClient client : storageClients) {
            if (clients.put(client.provider(), client) != null) {
                throw new IllegalStateException("OSS 存储客户端策略重复注册: " + client.provider());
            }
        }
    }

    /**
     * 按运营商取存储客户端策略
     *
     * @param provider 运营商
     * @return 存储客户端策略
     * @throws BusinessException 运营商上传能力未接入时抛出
     */
    public OssStorageClient get(OssProviderEnum provider) {
        OssStorageClient client = clients.get(provider);
        if (client == null) {
            throw new BusinessException(NOT_IMPLEMENTED, "OSS服务商「" + provider.getValue() + "」上传暂未接入");
        }

        return client;
    }
}
