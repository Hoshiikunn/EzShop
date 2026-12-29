package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssProperties.MediaConstraint;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

import static cn.hoshiikunn.ezshop.result.ResultCode.*;

/**
 * OSS 上传业务实现类
 *
 * @author Hoshiikunn 2026-12-10
 */
@Service
@RequiredArgsConstructor
public class OssUploadServiceImpl implements OssUploadService {

    private final OssConfigProvider ossConfigProvider;
    private final OssStorageClientRegistry storageClientRegistry;
    private final OssProperties ossProperties;

    private static final String DATE_PATH_PATTERN = "yyyy/MM/dd";
    private static final Map<String, String> EXTENSION_CONTENT_TYPES;
    private static final Map<String, byte[]> EXTENSION_MAGIC_NUMBERS;

    static {
        Map<String, String> m = new HashMap<>();
        m.put("jpg", "image/jpeg");
        m.put("jpeg", "image/jpeg");
        m.put("png", "image/png");
        EXTENSION_CONTENT_TYPES = Collections.unmodifiableMap(m);
    }

    static {
        Map<String, byte[]> m = new HashMap<>();
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
        m.put("jpg", jpeg);
        m.put("jpeg", jpeg);
        m.put("png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        EXTENSION_MAGIC_NUMBERS = Collections.unmodifiableMap(m);
    }

    @Override
    public OssUploadResult upload(MultipartFile file, OssSceneEnum scene) {
        // 先场景精准校验 再介质伞形校验
        String extension = validate(file, scene);
        // 取场景对应的启用配置 取不到直接拒绝
        OssClientConfig config = ossConfigProvider.getEnabledConfig(scene.getConfigKey());
        OssStorageClient client = route(config);
        // 对象键 = 配置前缀 / 场景目录 / 日期 / 随机文件名
        String objectKey = buildObjectKey(config.getPrefix(), scene, extension);

        try (InputStream in = file.getInputStream()) {
            client.upload(config, objectKey, in, file.getSize(),
                    EXTENSION_CONTENT_TYPES.getOrDefault(extension, "application/octet-stream"));
        } catch (IOException e) {
            throw new BusinessException(INTERNAL_SERVER_ERROR, "文件读取失败");
        }

        // 上传成功后现签一个短期 URL 供前端即时预览
        return new OssUploadResult(objectKey, client.sign(config, objectKey, ossProperties.getUrlExpire()));
    }

    @Override
    public String sign(OssSceneEnum scene, String objectKey) {
        OssClientConfig config = ossConfigProvider.getConfig(scene.getConfigKey());
        OssStorageClient client = route(config);

        return client.sign(config, objectKey, ossProperties.getUrlExpire());
    }

    @Override
    public String sign(String configKey, String objectKey) {
        OssClientConfig config = ossConfigProvider.getConfig(configKey);
        OssStorageClient client = route(config);

        return client.sign(config, objectKey, ossProperties.getUrlExpire());
    }

    @Override
    public void delete(OssSceneEnum scene, String objectKey) {
        OssClientConfig config = ossConfigProvider.getConfig(scene.getConfigKey());
        OssStorageClient client = route(config);

        client.delete(config, objectKey);
    }

    /**
     * 按配置解析服务商并取存储客户端策略
     *
     * @param config OSS 客户端配置
     * @return 存储客户端策略
     */
    private OssStorageClient route(OssClientConfig config) {
        // 库中 provider 字段解析为枚举
        OssProviderEnum provider = OssProviderEnum.fromValue(config.getProvider());
        if (provider == null) {
            throw new BusinessException(INTERNAL_SERVER_ERROR, "OSS配置服务商取值非法");
        }

        // 未接入的运营商在注册表处拒绝
        return storageClientRegistry.get(provider);
    }

    /**
     * 校验文件
     * <p>
     * 先场景精准校验 再介质伞形校验 未配置该介质约束时跳过伞形校验
     *
     * @param file  目标文件
     * @param scene 场景
     * @return 小写扩展名
     */
    private String validate(MultipartFile file, OssSceneEnum scene) {
        // 文件非空
        if (file == null || file.isEmpty()) {
            throw new BusinessException(BAD_REQUEST, "上传文件不能为空");
        }

        // 场景精准校验
        String extension = StrUtil.emptyIfNull(FileUtil.extName(file.getOriginalFilename())).toLowerCase();
        checkTypes(scene.getDesc(), scene.getAllowedTypes(), extension);
        checkSize(scene.getDesc(), scene.getMaxSize(), file.getSize());

        // 介质伞形校验
        MediaConstraint constraint = ossProperties.getUploadConstraint().get(scene.getMediaType());
        if (constraint != null) {
            checkTypes(scene.getMediaType().getDesc(), constraint.getAllowedTypes(), extension);
            checkSize(scene.getMediaType().getDesc(), constraint.getMaxSize(), file.getSize());
        }

        // 魔数校验
        checkMagic(file, extension);

        return extension;
    }

    /**
     * 校验扩展名白名单
     *
     * @param desc         描述 用于错误提示
     * @param allowedTypes 扩展名白名单
     * @param extension    实际扩展名
     */
    private void checkTypes(String desc, List<String> allowedTypes, String extension) {
        if (!allowedTypes.contains(extension)) {
            throw new BusinessException(BAD_REQUEST, desc + "仅支持 " + String.join("、", allowedTypes) + " 格式");
        }
    }

    /**
     * 校验文件大小
     *
     * @param desc    描述 用于错误提示
     * @param maxSize 大小上限
     * @param size    实际大小
     */
    private void checkSize(String desc, DataSize maxSize, long size) {
        if (size > maxSize.toBytes()) {
            throw new BusinessException(PAYLOAD_TOO_LARGE, desc + "大小不能超过 " + displaySize(maxSize));
        }
    }

    /**
     * 文件大小展示值
     * <p>
     * DataSize 的 toString 为字节数 这里按整单位换算 用于错误提示 如 "2MB"
     *
     * @param size 大小
     * @return 展示值
     */
    private String displaySize(DataSize size) {
        if (size.toBytes() % (1024L * 1024L) == 0) {
            return size.toMegabytes() + "MB";
        }
        if (size.toBytes() % 1024L == 0) {
            return size.toKilobytes() + "KB";
        }
        return size.toBytes() + "B";
    }

    /**
     * 构建对象键
     * <p>
     * 配置前缀 / 场景目录 / 日期 / 随机文件名
     *
     * @param prefix    配置前缀 (可空)
     * @param scene     场景
     * @param extension 扩展名
     * @return 对象键
     */
    private String buildObjectKey(String prefix, OssSceneEnum scene, String extension) {
        String key = scene.getPath() + StrPool.SLASH + DateUtil.format(new Date(), DATE_PATH_PATTERN)
                + StrPool.SLASH + IdUtil.fastSimpleUUID() + StrPool.DOT + extension;
        if (StrUtil.isBlank(prefix)) {
            return key;
        }
        return StrUtil.removeSuffix(prefix, StrPool.SLASH) + StrPool.SLASH + key;
    }

    /**
     * 校验文件头魔数与扩展名一致
     *
     * @param file      目标文件
     * @param extension 小写扩展名
     */
    private void checkMagic(MultipartFile file, String extension) {
        byte[] magic = EXTENSION_MAGIC_NUMBERS.get(extension);
        if (magic == null) {
            return;
        }
        byte[] header;
        try (InputStream in = file.getInputStream()) {
            header = IoUtil.readBytes(in, magic.length);
        } catch (IOException e) {
            throw new BusinessException(INTERNAL_SERVER_ERROR, "文件读取失败");
        }
        if (!Arrays.equals(header, magic)) {
            throw new BusinessException(BAD_REQUEST, "文件内容与扩展名不符");
        }
    }
}
