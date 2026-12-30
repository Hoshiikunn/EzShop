package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.oss.dao.OssFileDao;
import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;

import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.USED;

/**
 * OSS文件记录器
 *
 * @author Hoshiikunn 2026-12-15
 */
@Component
@RequiredArgsConstructor
public class OssFileRecorder {

    private final OssFileDao ossFileDao;

    /**
     * 登记已被业务数据使用的文件
     *
     * @param scene        上传场景
     * @param objectKey    对象键
     * @param size         文件大小
     * @param uploaderType 上传者类型
     */
    public void registerUsed(OssSceneEnum scene, String objectKey, long size, OssUploaderType uploaderType) {
        OssFileEntitySys entity = new OssFileEntitySys();
        entity.setConfigKey(scene.getConfigKey());
        entity.setScene(scene.name());
        entity.setObjectKey(objectKey);
        entity.setMediaType(scene.getMediaType().name());
        // 扩展名取自对象键 与上传时的扩展名一致
        entity.setExtension(StrUtil.subAfter(objectKey, StrPool.DOT, true));
        entity.setSize(size);
        entity.setStatus(USED.getValue());
        entity.setUploaderType(uploaderType.getValue());
        ossFileDao.insert(entity);
    }

    /**
     * 将不再使用的文件标记为待清理
     *
     * @param objectKey 不再使用的对象键
     * @return 是否命中文件记录 未登记过的文件返回 {@code false}
     */
    public boolean markPendingClean(String objectKey) {
        // 仅已使用的记录会被标记
        int updated = ossFileDao.update(null, Wrappers.<OssFileEntitySys>lambdaUpdate()
                .eq(OssFileEntitySys::getObjectKey, objectKey)
                .eq(OssFileEntitySys::getStatus, USED.getValue())
                .set(OssFileEntitySys::getStatus, PENDING_CLEAN.getValue()));
        return updated > 0;
    }

    /**
     * 批量把不再使用的文件标记为待清理
     *
     * @param objectKeys 不再使用的对象键集合 为空时不做任何处理
     */
    public void markPendingClean(Collection<String> objectKeys) {
        if (objectKeys == null || objectKeys.isEmpty()) {
            return;
        }
        ossFileDao.update(null, Wrappers.<OssFileEntitySys>lambdaUpdate()
                .in(OssFileEntitySys::getObjectKey, objectKeys)
                .eq(OssFileEntitySys::getStatus, USED.getValue())
                .set(OssFileEntitySys::getStatus, PENDING_CLEAN.getValue()));
    }
}
