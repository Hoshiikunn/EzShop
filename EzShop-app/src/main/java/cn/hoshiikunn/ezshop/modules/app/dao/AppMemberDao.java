package cn.hoshiikunn.ezshop.modules.app.dao;

import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 会员数据访问层
 *
 * @author Hoshiikunn 2026-12-28
 */
@Mapper
public interface AppMemberDao extends BaseMapper<AppMemberEntity> {
}
