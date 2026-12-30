package cn.hoshiikunn.ezshop.oss.dao;

import cn.hoshiikunn.ezshop.oss.entity.OssConfigEntitySys;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * OSS 配置数据访问层
 *
 * @author Hoshiikunn 2026-12-29
 */
@Mapper
public interface OssConfigDao extends BaseMapper<OssConfigEntitySys> {
}
