package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssFileDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssFileEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFileCleanVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFilePageVO;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_FILE_NOT_FOUND;
import static cn.hoshiikunn.ezshop.modules.sys.enums.SysOssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.SysOssFileStatusEnum.USED;

/**
 * OSS文件记录业务实现类
 *
 * @author Hoshiikunn 2026-12-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysOssFileServiceImpl extends BaseServiceImpl<SysOssFileDao, SysOssFileEntity> implements SysOssFileService {

    private final SysUserService userService;
    private final OssConfigProvider ossConfigProvider;
    private final OssStorageClientRegistry storageClientRegistry;
    private final OssUploadService ossUploadService;

    /**
     * 每批清理条数
     */
    private static final int CLEAN_BATCH_SIZE = 500;

    @Override
    public Page<SysOssFilePageVO> pageOssFile(SysOssFilePageDTO dto) {
        // 构建分页实体
        Page<SysOssFileEntity> page = new Page<>(dto.getCurrent(), dto.getSize());
        // 分页查询
        Page<SysOssFileEntity> result = this.page(page, this.lambdaQuery()
                .eq(StrUtil.isNotBlank(dto.getScene()), SysOssFileEntity::getScene, dto.getScene())
                .eq(dto.getStatus() != null, SysOssFileEntity::getStatus, dto.getStatus())
                .eq(dto.getCreator() != null, SysOssFileEntity::getCreator, dto.getCreator())
                .like(StrUtil.isNotBlank(dto.getObjectKey()), SysOssFileEntity::getObjectKey, dto.getObjectKey())
                .ge(dto.getCreateTimeBegin() != null, SysOssFileEntity::getCreateTime, dto.getCreateTimeBegin())
                .le(dto.getCreateTimeEnd() != null, SysOssFileEntity::getCreateTime, dto.getCreateTimeEnd())
                .orderByDesc(SysOssFileEntity::getCreateTime)
                .orderByDesc(SysOssFileEntity::getId)
                .getWrapper());

        // 翻译上传人用户名
        Map<Long, String> usernameMap = userService.getUsernameMapByIds(
                result.getRecords().stream()
                        .map(SysOssFileEntity::getCreator)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(Collectors.toList()));

        // 转换 VO 并回填上传人
        IPage<SysOssFilePageVO> convert = result.convert(file -> toPageVO(file, usernameMap));
        return (Page<SysOssFilePageVO>) convert;
    }

    @Override
    public int cleanPendingFiles() {
        int cleanedTotal = 0;
        // 清理成功的记录会被删除 因此每轮都取第一批
        while (true) {
            List<SysOssFileEntity> files = this.page(new Page<>(1, CLEAN_BATCH_SIZE, false), this.lambdaQuery()
                    .eq(SysOssFileEntity::getStatus, PENDING_CLEAN.getValue())
                    .orderByAsc(SysOssFileEntity::getId)
                    .getWrapper()).getRecords();
            if (files.isEmpty()) {
                return cleanedTotal;
            }

            int cleaned = 0;
            for (SysOssFileEntity file : files) {
                if (clean(file)) {
                    cleaned++;
                }
            }
            // 整批都清理失败时结束本轮
            if (cleaned == 0) {
                return cleanedTotal;
            }
            cleanedTotal += cleaned;
        }
    }

    @Override
    public void batchDeleteFiles(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        List<SysOssFileEntity> files = this.listByIds(ids);
        if (files.size() != ids.size()) {
            throw new BusinessException(OSS_FILE_NOT_FOUND, "部分文件不存在或已被清理，请刷新后重试");
        }

        this.lambdaUpdate()
                .in(SysOssFileEntity::getId, ids)
                .eq(SysOssFileEntity::getStatus, USED.getValue())
                .set(SysOssFileEntity::getStatus, PENDING_CLEAN.getValue())
                .update();
    }

    @Override
    public SysOssFileCleanVO cleanManually() {
        int cleaned = this.cleanPendingFiles();
        // 清理后仍留下的待清理记录即本轮失败、等待重试的文件
        long remaining = this.count(this.lambdaQuery()
                .eq(SysOssFileEntity::getStatus, PENDING_CLEAN.getValue())
                .getWrapper());
        SysOssFileCleanVO vo = new SysOssFileCleanVO();
        vo.setCleanedCount(cleaned);
        vo.setFailedCount((int) remaining);
        return vo;
    }

    @Override
    public String signPreviewUrl(Long id) {
        SysOssFileEntity file = this.getById(id);
        if (file == null) {
            throw new BusinessException(OSS_FILE_NOT_FOUND);
        }
        return ossUploadService.sign(file.getConfigKey(), file.getObjectKey());
    }

    /**
     * 清理单个待清理文件
     * <p>
     * 先删对象再删记录 删对象失败时保留记录
     */
    private boolean clean(SysOssFileEntity file) {
        try {
            // 按记录的配置键取当前配置
            OssClientConfig config = ossConfigProvider.getConfig(file.getConfigKey());
            OssStorageClient client = storageClientRegistry.get(OssProviderEnum.fromValue(config.getProvider()));
            client.delete(config, file.getObjectKey());
            this.removeById(file.getId());
            return true;
        } catch (Exception e) {
            log.warn("OSS 文件清理失败 等待下次重试 fileId={} objectKey={}", file.getId(), file.getObjectKey(), e);
            return false;
        }
    }

    /**
     * 实体转分页 VO，并回填上传人用户名
     *
     * @param file        文件记录实体
     * @param usernameMap 上传人ID -> 用户名
     * @return 分页 VO
     */
    private SysOssFilePageVO toPageVO(SysOssFileEntity file, Map<Long, String> usernameMap) {
        SysOssFilePageVO vo = BeanUtil.toBean(file, SysOssFilePageVO.class);
        // 文件表无用户名快照，翻译不到时回退常量
        vo.setCreatorName(usernameMap.getOrDefault(file.getCreator(), "已注销用户"));
        return vo;
    }
}