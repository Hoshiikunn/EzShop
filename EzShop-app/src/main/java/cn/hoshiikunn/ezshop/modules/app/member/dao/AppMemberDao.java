package cn.hoshiikunn.ezshop.modules.app.member.dao;

import cn.hoshiikunn.ezshop.modules.app.member.entity.AppMemberEntity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 前台会员数据访问层
 *
 * @author Hoshiikunn 2026-12-28
 */
@Mapper
public interface AppMemberDao extends BaseMapper<AppMemberEntity> {
}
