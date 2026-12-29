package cn.hoshiikunn.ezshop.modules.sys.dao;

import cn.hoshiikunn.ezshop.modules.sys.entity.AppMemberReadEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 前台会员只读 DAO
 *
 * @author Hoshiikunn 2026-12-29
 */
@Mapper
public interface AppMemberReadDao extends BaseMapper<AppMemberReadEntity> {
}
