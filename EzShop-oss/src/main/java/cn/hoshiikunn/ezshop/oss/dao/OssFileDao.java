package cn.hoshiikunn.ezshop.oss.dao;

import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * OSS文件记录 DAO
 *
 * @author Hoshiikunn 2026-11-08
 */
@Mapper
public interface OssFileDao extends BaseMapper<OssFileEntitySys> {
}
