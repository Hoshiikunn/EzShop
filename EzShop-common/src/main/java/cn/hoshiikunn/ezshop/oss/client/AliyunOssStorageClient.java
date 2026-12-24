package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssCheckResult;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.oss.*;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.util.Date;

import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;

/**
 * 阿里云 OSS 存储客户端
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Slf4j
@Component
public class AliyunOssStorageClient implements OssStorageClient {

    @Override
    public OssProviderEnum provider() {
        return OssProviderEnum.ALIYUN;
    }

    @Override
    public void upload(OssClientConfig config, String objectKey, InputStream in, long size, String contentType) {
        // 客户端用完即关
        OSS ossClient = new OSSClientBuilder().build(config.getEndpoint(), config.getAccessKey(), config.getSecretKey());
        try {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(size);
            metadata.setContentType(StrUtil.blankToDefault(contentType, "application/octet-stream"));
            ossClient.putObject(config.getBucketName(), objectKey, in, metadata);
        } catch (OSSException | ClientException e) {
            log.error("OSS 上传失败 provider={} objectKey={}", provider().getValue(), objectKey, e);
            throw new BusinessException(INTERNAL_SERVER_ERROR, "文件上传失败，请稍后重试");
        } finally {
            ossClient.shutdown();
        }
    }

    @Override
    public String sign(OssClientConfig config, String objectKey, Duration expiration) {
        OSS ossClient = new OSSClientBuilder().build(config.getEndpoint(), config.getAccessKey(), config.getSecretKey());
        try {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(config.getBucketName(), objectKey, HttpMethod.GET);
            request.setExpiration(new Date(System.currentTimeMillis() + expiration.toMillis()));

            return ossClient.generatePresignedUrl(request).toString();
        } finally {
            ossClient.shutdown();
        }
    }

    @Override
    public void delete(OssClientConfig config, String objectKey) {
        OSS ossClient = new OSSClientBuilder().build(config.getEndpoint(), config.getAccessKey(), config.getSecretKey());
        try {
            ossClient.deleteObject(config.getBucketName(), objectKey);
        } catch (OSSException | ClientException e) {
            log.error("OSS 删除失败 provider={} objectKey={}", provider().getValue(), objectKey, e);
            throw new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试");
        } finally {
            ossClient.shutdown();
        }
    }

    @Override
    public OssCheckResult check(OssClientConfig config) {
        // 客户端用完即关
        ClientBuilderConfiguration clientConfig = new ClientBuilderConfiguration();
        clientConfig.setConnectionTimeout(5000);
        clientConfig.setSocketTimeout(5000);
        clientConfig.setMaxErrorRetry(0);
        OSS ossClient = new OSSClientBuilder().build(
                config.getEndpoint(), config.getAccessKey(), config.getSecretKey(), clientConfig);
        try {
            // 探针对象 固定目录 + 随机名 零字节 用完即删
            String probeKey = "probe/" + IdUtil.fastSimpleUUID();
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(0);
            // 先传后删 一次探测同时验证 PutObject 与 DeleteObject 权限
            ossClient.putObject(config.getBucketName(), probeKey, new ByteArrayInputStream(new byte[0]), metadata);
            try {
                ossClient.deleteObject(config.getBucketName(), probeKey);
            } catch (OSSException | ClientException e) {
                // 探针清理失败仅记录残留
                log.warn("OSS 探针对象清理失败 bucket={} objectKey={}", config.getBucketName(), probeKey, e);
            }

            return new OssCheckResult(true, null);
        } catch (OSSException e) {
            log.warn("OSS 连通性探测失败 bucket={} errorCode={}", config.getBucketName(), e.getErrorCode(), e);
            return new OssCheckResult(false, resolveProbeFailure(e));
        } catch (ClientException e) {
            log.warn("OSS 连通性探测网络异常 bucket={}", config.getBucketName(), e);
            return new OssCheckResult(false, "网络连接异常");
        } finally {
            ossClient.shutdown();
        }
    }

    /**
     * 解析探测失败原因
     * <p>
     * 按 OSS 错误码归类为面向管理员的可读文案
     *
     * @param e OSS 异常
     * @return 失败原因
     */
    private String resolveProbeFailure(OSSException e) {
        String errorCode = e.getErrorCode();
        if ("SignatureDoesNotMatch".equals(errorCode) || "InvalidAccessKeyId".equals(errorCode)) {
            return "凭证无效或错误";
        }
        if ("NoSuchBucket".equals(errorCode)) {
            return "存储桶不存在";
        }
        if ("AccessDenied".equals(errorCode)) {
            return "无访问权限";
        }
        return "探测请求失败";
    }
}
