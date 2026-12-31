package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssProperties.MediaConstraint;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.Duration;
import java.util.Arrays;

import static cn.hoshiikunn.ezshop.result.ResultCode.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * OSS上传 测试
 *
 * @author Hoshiikunn 2026-12-10
 */
@DisplayName("OSS上传")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssUploadTest {

    private static final String SIGNED_URL = "https://hoshiikunn-ezshop-dev.oss-cn-chengdu.aliyuncs.com/admin/user/avatar/signed.jpg";

    private static final byte[] JPEG_HEADER = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private static final byte[] PNG_HEADER = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    @Mock
    private OssConfigProvider provider;

    @Mock
    private OssStorageClientRegistry registry;

    @Mock
    private OssStorageClient client;

    private OssProperties properties;

    private OssUploadServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new OssProperties();
        // 介质伞形约束对齐 yml 图片档 大小压到 1MB 便于单独触发伞形拦截
        MediaConstraint image = new MediaConstraint();
        image.setMaxSize(DataSize.ofMegabytes(1));
        image.setAllowedTypes(Arrays.asList("jpg", "jpeg", "png", "gif", "webp"));
        properties.getUploadConstraint().put(OssMediaTypeEnum.IMAGE, image);
        service = new OssUploadServiceImpl(provider, registry, properties);
    }

    @Test
    @DisplayName("空文件 拒绝")
    void shouldRejectWhenFileEmpty() {
        MultipartFile file = new MockMultipartFile("file", new byte[0]);

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("上传文件不能为空", e.getMsg());
        verifyNoInteractions(provider, registry, client);
    }

    @Test
    @DisplayName("扩展名不在场景白名单 拒绝")
    void shouldRejectWhenTypeNotSupported() {
        MultipartFile file = new MockMultipartFile("file", "avatar.gif", "image/gif", new byte[10]);

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("系统用户头像仅支持 jpg、jpeg、png 格式", e.getMsg());
        verifyNoInteractions(provider);
    }

    @Test
    @DisplayName("大小超过场景限制 拒绝")
    void shouldRejectWhenSizeOverSceneLimit() {
        MultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[3 * 1024 * 1024]);

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(PAYLOAD_TOO_LARGE.getCode(), e.getCode());
        assertEquals("系统用户头像大小不能超过 2MB", e.getMsg());
    }

    @Test
    @DisplayName("场景放行 但超过介质伞形限制 拒绝")
    void shouldRejectWhenSizeOverMediaLimit() {
        MultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[1536 * 1024]);

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(PAYLOAD_TOO_LARGE.getCode(), e.getCode());
        assertEquals("图片大小不能超过 1MB", e.getMsg());
        verifyNoInteractions(provider);
    }

    @Test
    @DisplayName("服务商取值非法 拒绝")
    void shouldRejectWhenProviderInvalid() {
        OssClientConfig config = config();
        config.setProvider("foo");
        when(provider.getEnabledConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.upload(jpegFile(), OssSceneEnum.ADMIN_AVATAR));

        assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
        assertEquals("OSS配置服务商取值非法", e.getMsg());
        verifyNoInteractions(registry, client);
    }

    @Test
    @DisplayName("运营商未接入 拒绝")
    void shouldRejectWhenProviderNotWired() {
        OssClientConfig config = config();
        config.setProvider("qcloud");
        when(provider.getEnabledConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.QCLOUD))
                .thenThrow(new BusinessException(NOT_IMPLEMENTED, "OSS服务商「qcloud」上传暂未接入"));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.upload(jpegFile(), OssSceneEnum.ADMIN_AVATAR));

        assertEquals(NOT_IMPLEMENTED.getCode(), e.getCode());
        assertEquals("OSS服务商「qcloud」上传暂未接入", e.getMsg());
        verifyNoInteractions(client);
    }

    @Test
    @DisplayName("上传成功 返回对象键与签名 URL")
    void shouldUploadAndReturnObjectKeyWithSignedUrl() {
        OssClientConfig config = config();
        when(provider.getEnabledConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.sign(eq(config), anyString(), eq(Duration.ofHours(1)))).thenReturn(SIGNED_URL);

        OssUploadResult result = service.upload(jpegFile(), OssSceneEnum.ADMIN_AVATAR);

        assertTrue(result.getObjectKey().matches(
                "^ezshop/admin/user/avatar/\\d{4}/\\d{2}/\\d{2}/[0-9a-f]{32}\\.jpg$"));
        assertEquals(SIGNED_URL, result.getUrl());
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(client).upload(eq(config), keyCaptor.capture(), any(InputStream.class), eq(3L), eq("image/jpeg"));
        assertEquals(result.getObjectKey(), keyCaptor.getValue());
        verify(client).sign(config, keyCaptor.getValue(), Duration.ofHours(1));
    }

    @Test
    @DisplayName("客户端声明 Content-Type 伪造 忽略 后端按扩展名指定")
    void shouldIgnoreClientContentType() {
        OssClientConfig config = config();
        when(provider.getEnabledConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.sign(eq(config), anyString(), eq(Duration.ofHours(1)))).thenReturn(SIGNED_URL);
        MultipartFile spoofed = new MockMultipartFile("file", "avatar.jpg", "text/html", JPEG_HEADER);

        service.upload(spoofed, OssSceneEnum.ADMIN_AVATAR);

        verify(client).upload(eq(config), anyString(), any(InputStream.class), eq(3L), eq("image/jpeg"));
    }

    @Test
    @DisplayName("jpg 名装 PNG 字节 拒绝")
    void shouldRejectWhenMagicMismatch() {
        MultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", PNG_HEADER);

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("文件内容与扩展名不符", e.getMsg());
        verifyNoInteractions(provider);
    }

    @Test
    @DisplayName("文件不足魔数长度 拒绝")
    void shouldRejectWhenHeaderTruncated() {
        MultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[]{(byte) 0xFF});

        BusinessException e = assertThrows(BusinessException.class, () -> service.upload(file, OssSceneEnum.ADMIN_AVATAR));

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("文件内容与扩展名不符", e.getMsg());
    }

    @Test
    @DisplayName("真 PNG 头上传成功 按 png 指定 Content-Type")
    void shouldUploadPngWithRealHeader() {
        OssClientConfig config = config();
        when(provider.getEnabledConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.sign(eq(config), anyString(), eq(Duration.ofHours(1)))).thenReturn(SIGNED_URL);
        MultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", PNG_HEADER);

        OssUploadResult result = service.upload(file, OssSceneEnum.ADMIN_AVATAR);

        assertTrue(result.getObjectKey().matches(
                "^ezshop/admin/user/avatar/\\d{4}/\\d{2}/\\d{2}/[0-9a-f]{32}\\.png$"));
        verify(client).upload(eq(config), anyString(), any(InputStream.class), eq(8L), eq("image/png"));
    }

    /**
     * 构造合法的头像上传文件
     */
    private MultipartFile jpegFile() {
        return new MockMultipartFile("file", "avatar.jpg", "image/jpeg", JPEG_HEADER);
    }

    /**
     * 构造一条 OSS 客户端配置
     */
    private OssClientConfig config() {
        OssClientConfig config = new OssClientConfig();
        config.setProvider("aliyun");
        config.setEndpoint("https://oss-cn-chengdu.aliyuncs.com");
        config.setBucketName("hoshiikunn-ezshop-dev");
        config.setAccessKey("ak-test");
        config.setSecretKey("sk-test");
        config.setPrefix("ezshop");
        return config;
    }
}
