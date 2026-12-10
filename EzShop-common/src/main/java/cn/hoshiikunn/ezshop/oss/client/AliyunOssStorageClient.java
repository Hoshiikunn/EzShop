package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hutool.core.util.StrUtil;
import com.aliyun.oss.*;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Duration;
import java.util.Date;

import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;

/**
 * 阿里云 OSS 存储客户端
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
}
