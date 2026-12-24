package cn.hoshiikunn.ezshop.modules.sys.dao;

import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色数据访问层
 *
 * @author Hoshiikunn
 * @date 2026-11-08
 */
@Mapper
public interface SysRoleDao extends BaseMapper<SysRoleEntity> {
}
