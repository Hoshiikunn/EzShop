package cn.hoshiikunn.ezshop.common.handler;

import cn.hoshiikunn.ezshop.modules.app.security.member.SecurityMember;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 字段自动填充处理器
 *
 * @author Hoshiikunn 2026-12-28
 */
@Component
public class FieldMetaObjectHandler implements MetaObjectHandler {

    private static final String CREATE_TIME = "createTime";
    private static final String UPDATE_TIME = "updateTime";
    private static final String CREATOR = "creator";
    private static final String UPDATER = "updater";

    @Override
    public void insertFill(MetaObject metaObject) {
        strictInsertFill(metaObject, CREATOR, Long.class, SecurityMember.getMemberId());
        strictInsertFill(metaObject, CREATE_TIME, Date.class, new Date());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, UPDATER, Long.class, SecurityMember.getMemberId());
        strictUpdateFill(metaObject, UPDATE_TIME, Date.class, new Date());
    }
}
