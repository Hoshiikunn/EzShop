package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssCheckResult;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import com.aliyun.oss.*;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URL;
import java.time.Duration;

import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 阿里云OSS存储客户端 测试
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@DisplayName("阿里云OSS存储客户端")
public class AliyunOssStorageClientTest {

    private static final String ENDPOINT = "https://oss-cn-chengdu.aliyuncs.com";
    private static final String ACCESS_KEY = "ak-test";
    private static final String SECRET_KEY = "sk-test";
    private static final String BUCKET = "hoshiikunn-ezshop-dev";
    private static final String OBJECT_KEY = "admin/avatar/2026/12/10/a.jpg";

    private final AliyunOssStorageClient client = new AliyunOssStorageClient();

    @Test
    @DisplayName("上传对象 客户端用完即关")
    void shouldUploadObject() {
        OSS oss = mock(OSS.class);
        InputStream in = new ByteArrayInputStream(new byte[5]);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            client.upload(config(), OBJECT_KEY, in, 5L, "image/jpeg");

            OSSClientBuilder builder = mocked.constructed().get(0);
            verify(builder).build(ENDPOINT, ACCESS_KEY, SECRET_KEY);
            ArgumentCaptor<ObjectMetadata> metadata = ArgumentCaptor.forClass(ObjectMetadata.class);
            verify(oss).putObject(eq(BUCKET), eq(OBJECT_KEY), same(in), metadata.capture());
            assertEquals(5L, metadata.getValue().getContentLength());
            assertEquals("image/jpeg", metadata.getValue().getContentType());
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("介质类型缺省 回退 application/octet-stream")
    void shouldUseDefaultContentTypeWhenBlank() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            client.upload(config(), OBJECT_KEY, new ByteArrayInputStream(new byte[1]), 1L, null);

            ArgumentCaptor<ObjectMetadata> metadata = ArgumentCaptor.forClass(ObjectMetadata.class);
            verify(oss).putObject(eq(BUCKET), eq(OBJECT_KEY), any(InputStream.class), metadata.capture());
            assertEquals("application/octet-stream", metadata.getValue().getContentType());
        }
    }

    @Test
    @DisplayName("上传 OSS 异常 转业务异常")
    void shouldTranslateOssExceptionOnUpload() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            doThrow(mock(OSSException.class)).when(oss)
                    .putObject(anyString(), anyString(), any(InputStream.class), any(ObjectMetadata.class));

            BusinessException e = assertThrows(BusinessException.class,
                    () -> client.upload(config(), OBJECT_KEY, new ByteArrayInputStream(new byte[1]), 1L, "image/jpeg"));

            assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
            assertEquals("文件上传失败，请稍后重试", e.getMsg());
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("上传 Client 异常 转业务异常")
    void shouldTranslateClientExceptionOnUpload() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            doThrow(new ClientException("network down")).when(oss)
                    .putObject(anyString(), anyString(), any(InputStream.class), any(ObjectMetadata.class));

            BusinessException e = assertThrows(BusinessException.class,
                    () -> client.upload(config(), OBJECT_KEY, new ByteArrayInputStream(new byte[1]), 1L, "image/jpeg"));

            assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
            assertEquals("文件上传失败，请稍后重试", e.getMsg());
        }
    }

    @Test
    @DisplayName("生成签名 URL 携带桶 对象键 GET 与有效期")
    void shouldGenerateSignedUrl() throws Exception {
        OSS oss = mock(OSS.class);
        URL signed = new URL("https://hoshiikunn-ezshop-dev.oss-cn-chengdu.aliyuncs.com/" + OBJECT_KEY + "?Expires=1&Signature=abc");
        when(oss.generatePresignedUrl(any(GeneratePresignedUrlRequest.class))).thenReturn(signed);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            long before = System.currentTimeMillis();
            String url = client.sign(config(), OBJECT_KEY, Duration.ofHours(1));
            long after = System.currentTimeMillis();

            assertEquals(signed.toString(), url);
            ArgumentCaptor<GeneratePresignedUrlRequest> request = ArgumentCaptor.forClass(GeneratePresignedUrlRequest.class);
            verify(oss).generatePresignedUrl(request.capture());
            assertEquals(BUCKET, request.getValue().getBucketName());
            assertEquals(OBJECT_KEY, request.getValue().getKey());
            assertEquals(HttpMethod.GET, request.getValue().getMethod());
            long hour = Duration.ofHours(1).toMillis();
            assertTrue(request.getValue().getExpiration().getTime() >= before + hour);
            assertTrue(request.getValue().getExpiration().getTime() <= after + hour);
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("删除对象")
    void shouldDeleteObject() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            client.delete(config(), OBJECT_KEY);

            verify(oss).deleteObject(BUCKET, OBJECT_KEY);
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("删除异常 转业务异常")
    void shouldTranslateExceptionOnDelete() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(oss))) {
            doThrow(mock(OSSException.class)).when(oss).deleteObject(anyString(), anyString());

            BusinessException e = assertThrows(BusinessException.class, () -> client.delete(config(), OBJECT_KEY));

            assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
            assertEquals("文件删除失败，请稍后重试", e.getMsg());
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("连通性探测 上传并清理探针对象")
    void shouldProbeWithPutAndDelete() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString(),
                        any(ClientBuilderConfiguration.class))).thenReturn(oss))) {
            OssCheckResult result = client.check(config());

            assertTrue(result.isSuccess());
            assertNull(result.getReason());
            ArgumentCaptor<String> probeKey = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<ObjectMetadata> metadata = ArgumentCaptor.forClass(ObjectMetadata.class);
            verify(oss).putObject(eq(BUCKET), probeKey.capture(), any(InputStream.class), metadata.capture());
            assertTrue(probeKey.getValue().startsWith("probe/"));
            assertEquals(0L, metadata.getValue().getContentLength());
            verify(oss).deleteObject(BUCKET, probeKey.getValue());
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("连通性探测 凭证无效 失败原因可定位")
    void shouldTranslateInvalidCredentialsOnProbe() {
        OSS oss = mock(OSS.class);
        OSSException invalid = mock(OSSException.class);
        when(invalid.getErrorCode()).thenReturn("SignatureDoesNotMatch");

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString(),
                        any(ClientBuilderConfiguration.class))).thenReturn(oss))) {
            doThrow(invalid).when(oss)
                    .putObject(anyString(), anyString(), any(InputStream.class), any(ObjectMetadata.class));

            OssCheckResult result = client.check(config());

            assertFalse(result.isSuccess());
            assertEquals("凭证无效或错误", result.getReason());
            verify(oss).shutdown();
        }
    }

    @Test
    @DisplayName("连通性探测 网络异常 失败原因可定位")
    void shouldTranslateNetworkErrorOnProbe() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString(),
                        any(ClientBuilderConfiguration.class))).thenReturn(oss))) {
            doThrow(new ClientException("connect timeout")).when(oss)
                    .putObject(anyString(), anyString(), any(InputStream.class), any(ObjectMetadata.class));

            OssCheckResult result = client.check(config());

            assertFalse(result.isSuccess());
            assertEquals("网络连接异常", result.getReason());
        }
    }

    @Test
    @DisplayName("连通性探测 客户端携带超时与重试配置")
    void shouldConfigureProbeTimeoutsAndRetries() {
        OSS oss = mock(OSS.class);

        try (MockedConstruction<OSSClientBuilder> mocked = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString(),
                        any(ClientBuilderConfiguration.class))).thenReturn(oss))) {
            client.check(config());

            OSSClientBuilder builder = mocked.constructed().get(0);
            ArgumentCaptor<ClientBuilderConfiguration> captor = ArgumentCaptor.forClass(ClientBuilderConfiguration.class);
            verify(builder).build(eq(ENDPOINT), eq(ACCESS_KEY), eq(SECRET_KEY), captor.capture());
            assertEquals(5000, captor.getValue().getConnectionTimeout());
            assertEquals(5000, captor.getValue().getSocketTimeout());
            assertEquals(0, captor.getValue().getMaxErrorRetry());
            verify(oss).shutdown();
        }
    }

    /**
     * 构造一条 OSS 客户端配置
     */
    private OssClientConfig config() {
        OssClientConfig config = new OssClientConfig();
        config.setProvider("aliyun");
        config.setEndpoint(ENDPOINT);
        config.setBucketName(BUCKET);
        config.setAccessKey(ACCESS_KEY);
        config.setSecretKey(SECRET_KEY);
        return config;
    }
}
