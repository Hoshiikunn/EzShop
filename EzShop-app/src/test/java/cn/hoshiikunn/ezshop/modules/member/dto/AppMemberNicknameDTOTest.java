package cn.hoshiikunn.ezshop.modules.member.dto;

import cn.hoshiikunn.ezshop.modules.app.dto.AppMemberNicknameDTO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 会员昵称参数校验 测试
 * <p>
 * 生产级宽松口径：字符集放行 emoji/空格/符号，仅黑名单拒控制字符与零宽字符；长度在服务层按码点校验
 *
 * @author Hoshiikunn 2026-12-30
 */
@DisplayName("会员昵称参数校验")
public class AppMemberNicknameDTOTest {

    private static final String REQUIRED_MSG = "新昵称为必填项";
    private static final String BLACKLIST_MSG = "昵称不可含控制字符或零宽字符";

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("纯中文 通过")
    void shouldPassChinese() {
        assertValid("小明");
    }

    @Test
    @DisplayName("含 emoji 通过")
    void shouldPassEmoji() {
        assertValid("小明😀");
    }

    @Test
    @DisplayName("含内部空格 通过")
    void shouldPassInternalSpace() {
        assertValid("微信用户 114514");
    }

    @Test
    @DisplayName("含间隔号· 通过")
    void shouldPassMiddleDot() {
        assertValid("阿·明");
    }

    @Test
    @DisplayName("纯数字 通过")
    void shouldPassAllDigits() {
        assertValid("123456");
    }

    @Test
    @DisplayName("下划线开头 通过")
    void shouldPassLeadingUnderscore() {
        assertValid("_小明");
    }

    @Test
    @DisplayName("首尾空格 容忍 由服务层 trim")
    void shouldTolerateSurroundingSpaces() {
        assertValid(" 小明 ");
    }

    @Test
    @DisplayName("null 拒绝必填")
    void shouldRejectNull() {
        assertRejected(null, REQUIRED_MSG);
    }

    @Test
    @DisplayName("空串 拒绝必填")
    void shouldRejectEmpty() {
        assertRejected("", REQUIRED_MSG);
    }

    @Test
    @DisplayName("纯空白 拒绝必填")
    void shouldRejectBlank() {
        assertRejected("   ", REQUIRED_MSG);
    }

    @Test
    @DisplayName("含控制字符 拒绝")
    void shouldRejectControlChar() {
        assertRejected("小明\u0000", BLACKLIST_MSG);
    }

    @Test
    @DisplayName("含零宽空格 拒绝")
    void shouldRejectZeroWidthSpace() {
        assertRejected("小明\u200B", BLACKLIST_MSG);
    }

    @Test
    @DisplayName("含 BOM 拒绝")
    void shouldRejectBom() {
        assertRejected("\uFEFF小明", BLACKLIST_MSG);
    }

    /**
     * 断言无校验违规
     */
    private void assertValid(String nickname) {
        assertTrue(validate(nickname).isEmpty(), "期望通过校验: " + nickname);
    }

    /**
     * 断言含指定文案的校验违规
     */
    private void assertRejected(String nickname, String expectedMsg) {
        Set<ConstraintViolation<AppMemberNicknameDTO>> violations = validate(nickname);
        assertTrue(violations.stream().anyMatch(v -> expectedMsg.equals(v.getMessage())),
                "期望违规文案: " + expectedMsg);
    }

    /**
     * 校验 DTO
     */
    private Set<ConstraintViolation<AppMemberNicknameDTO>> validate(String nickname) {
        AppMemberNicknameDTO dto = new AppMemberNicknameDTO();
        dto.setNewNickname(nickname);
        return validator.validate(dto);
    }
}
