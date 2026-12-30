package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.AppMemberQueryService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFileCleanVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFilePageVO;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hoshiikunn.ezshop.oss.OssUploaderType;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hoshiikunn.ezshop.oss.dao.OssFileDao;
import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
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

import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.USED;
import static cn.hoshiikunn.ezshop.oss.OssUploaderType.ADMIN;
import static cn.hoshiikunn.ezshop.oss.OssUploaderType.MEMBER;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_FILE_NOT_FOUND;

/**
 * OSS文件记录业务实现类
 *
 * @author Hoshiikunn 2026-12-13
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysOssFileServiceImpl extends BaseServiceImpl<OssFileDao, OssFileEntitySys> implements SysOssFileService {

    private final SysUserService userService;
    private final OssConfigProvider ossConfigProvider;
    private final OssStorageClientRegistry storageClientRegistry;
    private final OssUploadService ossUploadService;
    private final AppMemberQueryService appMemberQueryService;

    /**
     * 每批清理条数
     */
    private static final int CLEAN_BATCH_SIZE = 500;

    @Override
    public Page<SysOssFilePageVO> pageOssFile(SysOssFilePageDTO dto) {
        // 构建分页实体
        Page<OssFileEntitySys> page = new Page<>(dto.getCurrent(), dto.getSize());
        // 分页查询
        Page<OssFileEntitySys> result = this.page(page, this.lambdaQuery()
                .eq(StrUtil.isNotBlank(dto.getScene()), OssFileEntitySys::getScene, dto.getScene())
                .eq(dto.getUploaderType() != null, OssFileEntitySys::getUploaderType, dto.getUploaderType())
                .eq(dto.getStatus() != null, OssFileEntitySys::getStatus, dto.getStatus())
                .eq(dto.getCreator() != null, OssFileEntitySys::getCreator, dto.getCreator())
                .like(StrUtil.isNotBlank(dto.getObjectKey()), OssFileEntitySys::getObjectKey, dto.getObjectKey())
                .ge(dto.getCreateTimeBegin() != null, OssFileEntitySys::getCreateTime, dto.getCreateTimeBegin())
                .le(dto.getCreateTimeEnd() != null, OssFileEntitySys::getCreateTime, dto.getCreateTimeEnd())
                .orderByDesc(OssFileEntitySys::getCreateTime)
                .orderByDesc(OssFileEntitySys::getId)
                .getWrapper());

        // 按上传者类型分组活翻译 后台用户取用户名 前台会员取昵称
        Map<Long, String> usernameMap = userService.getUsernameMapByIds(uploaderIds(result, ADMIN));
        Map<Long, String> nicknameMap = appMemberQueryService.getNicknameMapByIds(uploaderIds(result, MEMBER));

        // 转换 VO 并回填上传人
        IPage<SysOssFilePageVO> convert = result.convert(file -> toPageVO(file, usernameMap, nicknameMap));
        return (Page<SysOssFilePageVO>) convert;
    }

    @Override
    public int cleanPendingFiles() {
        int cleanedTotal = 0;
        // 清理成功的记录会被删除 因此每轮都取第一批
        while (true) {
            List<OssFileEntitySys> files = this.page(new Page<>(1, CLEAN_BATCH_SIZE, false), this.lambdaQuery()
                    .eq(OssFileEntitySys::getStatus, PENDING_CLEAN.getValue())
                    .orderByAsc(OssFileEntitySys::getId)
                    .getWrapper()).getRecords();
            if (files.isEmpty()) {
                return cleanedTotal;
            }

            int cleaned = 0;
            for (OssFileEntitySys file : files) {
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

        List<OssFileEntitySys> files = this.listByIds(ids);
        if (files.size() != ids.size()) {
            throw new BusinessException(OSS_FILE_NOT_FOUND, "部分文件不存在或已被清理，请刷新后重试");
        }

        this.lambdaUpdate()
                .in(OssFileEntitySys::getId, ids)
                .eq(OssFileEntitySys::getStatus, USED.getValue())
                .set(OssFileEntitySys::getStatus, PENDING_CLEAN.getValue())
                .update();
    }

    @Override
    public SysOssFileCleanVO cleanManually() {
        int cleaned = this.cleanPendingFiles();
        // 清理后仍留下的待清理记录即本轮失败、等待重试的文件
        long remaining = this.count(this.lambdaQuery()
                .eq(OssFileEntitySys::getStatus, PENDING_CLEAN.getValue())
                .getWrapper());
        SysOssFileCleanVO vo = new SysOssFileCleanVO();
        vo.setCleanedCount(cleaned);
        vo.setFailedCount((int) remaining);
        return vo;
    }

    @Override
    public String signPreviewUrl(Long id) {
        OssFileEntitySys file = this.getById(id);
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
    private boolean clean(OssFileEntitySys file) {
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
     * 按上传者类型收集上传者ID集合
     *
     * @param result 分页结果
     * @param type   上传者类型
     * @return 去重后的非空上传者ID列表
     */
    private List<Long> uploaderIds(Page<OssFileEntitySys> result, OssUploaderType type) {
        return result.getRecords().stream()
                .filter(file -> type.getValue().equals(file.getUploaderType()))
                .map(OssFileEntitySys::getCreator)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 实体转分页 VO，并按上传者类型回填上传人名称
     *
     * @param file        文件记录实体
     * @param usernameMap 后台用户ID / 用户名
     * @param nicknameMap 会员ID / 昵称
     * @return 分页 VO
     */
    private SysOssFilePageVO toPageVO(OssFileEntitySys file, Map<Long, String> usernameMap, Map<Long, String> nicknameMap) {
        SysOssFilePageVO vo = BeanUtil.toBean(file, SysOssFilePageVO.class);
        // 文件表无姓名快照 按上传者类型活翻译 查不到回退常量
        if (MEMBER.getValue().equals(file.getUploaderType())) {
            vo.setCreatorName(nicknameMap.getOrDefault(file.getCreator(), "已注销会员"));
        } else {
            vo.setCreatorName(usernameMap.getOrDefault(file.getCreator(), "已注销用户"));
        }
        return vo;
    }
}
