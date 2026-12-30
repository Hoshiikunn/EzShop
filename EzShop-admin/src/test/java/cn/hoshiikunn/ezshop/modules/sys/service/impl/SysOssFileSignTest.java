package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.service.AppMemberQueryService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hoshiikunn.ezshop.oss.dao.OssFileDao;
import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_FILE_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.USED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * OSS文件记录预览签名 测试
 *
 * @author Hoshiikunn 2026-12-16
 */
@DisplayName("OSS文件记录预览签名")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssFileSignTest {

    /**
     * 配置键
     */
    private static final String CONFIG_KEY = "internal";

    /**
     * 对象键
     */
    private static final String OBJECT_KEY = "admin/avatar/2026/12/10/a.jpg";

    /**
     * 签名 URL
     */
    private static final String SIGNED_URL = "https://hoshiikunn-ezshop-dev.oss-cn-chengdu.aliyuncs.com/admin/avatar/2026/12/10/a.jpg?Signature=abc";

    @Mock
    private SysUserService userService;

    @Mock
    private OssConfigProvider ossConfigProvider;

    @Mock
    private OssStorageClientRegistry storageClientRegistry;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private AppMemberQueryService appMemberQueryService;

    @Mock
    private OssFileDao dao;

    private SysOssFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssFileServiceImpl(userService, ossConfigProvider, storageClientRegistry, ossUploadService, appMemberQueryService);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", OssFileEntitySys.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                OssFileEntitySys.class);
    }

    @Test
    @DisplayName("文件不存在 拒绝")
    void shouldThrowWhenFileNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.signPreviewUrl(1L));

        assertEquals(OSS_FILE_NOT_FOUND.getCode(), e.getCode());
        assertEquals("文件不存在", e.getMsg());
        verifyNoInteractions(ossUploadService);
    }

    @Test
    @DisplayName("按记录的配置键与对象键签名")
    void shouldSignByRecordConfigKeyAndObjectKey() {
        when(dao.selectById(1L)).thenReturn(file(USED.getValue()));
        when(ossUploadService.sign(CONFIG_KEY, OBJECT_KEY)).thenReturn(SIGNED_URL);

        String url = service.signPreviewUrl(1L);

        assertEquals(SIGNED_URL, url);
        verify(ossUploadService).sign(CONFIG_KEY, OBJECT_KEY);
    }

    @Test
    @DisplayName("待清理记录仍可预览")
    void shouldSignPendingCleanFile() {
        when(dao.selectById(1L)).thenReturn(file(PENDING_CLEAN.getValue()));
        when(ossUploadService.sign(CONFIG_KEY, OBJECT_KEY)).thenReturn(SIGNED_URL);

        String url = service.signPreviewUrl(1L);

        assertEquals(SIGNED_URL, url);
    }

    @Test
    @DisplayName("配置不存在 透传异常")
    void shouldPropagateWhenConfigMissing() {
        when(dao.selectById(1L)).thenReturn(file(USED.getValue()));
        when(ossUploadService.sign(CONFIG_KEY, OBJECT_KEY))
                .thenThrow(new BusinessException(OSS_CONFIG_NOT_EXIST, "OSS配置「internal」不存在"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.signPreviewUrl(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
    }

    /**
     * 构造一条文件记录
     */
    private OssFileEntitySys file(Integer status) {
        OssFileEntitySys file = new OssFileEntitySys();
        file.setId(1L);
        file.setConfigKey(CONFIG_KEY);
        file.setObjectKey(OBJECT_KEY);
        file.setStatus(status);
        return file;
    }
}
