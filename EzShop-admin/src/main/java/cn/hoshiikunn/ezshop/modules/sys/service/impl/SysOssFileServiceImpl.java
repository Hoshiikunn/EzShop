package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssFileDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssFilePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssFileEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssFilePageVO;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * OSS文件记录业务实现类
 */
@Service
@RequiredArgsConstructor
public class SysOssFileServiceImpl extends BaseServiceImpl<SysOssFileDao, SysOssFileEntity> implements SysOssFileService {

    private final SysUserService userService;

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