package cn.hoshiikunn.ezshop.modules.member.dto;

import cn.hoshiikunn.ezshop.modules.app.dto.AppMemberNicknameDTO;
import cn.hutool.core.util.StrUtil;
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
 * 校验声明在 DTO（@Valid 于控制层生效），trim 规范化在服务层
 *
 * @author Hoshiikunn 2026-12-30
 */
@DisplayName("会员昵称参数校验")
public class AppMemberNicknameDTOTest {

    private static final String REQUIRED_MSG = "新昵称为必填项";
    private static final String RULE_MSG = "昵称需为 2~16 位中文、英文、数字或下划线，不能以下划线开头或结尾、含连续下划线或为纯数字";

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
    @DisplayName("中文英文数字下划线混合 通过")
    void shouldPassMixed() {
        assertValid("小明abc_123");
    }

    @Test
    @DisplayName("单个居中下划线 通过")
    void shouldPassSingleMiddleUnderscore() {
        assertValid("小_明");
    }

    @Test
    @DisplayName("恰好 16 字 通过")
    void shouldPassMaxLength() {
        assertValid(StrUtil.repeat('a', 16));
    }

    @Test
    @DisplayName("首尾半角空格 容忍 由服务层 trim")
    void shouldTolerateSurroundingSpaces() {
        assertValid(" 小明 ");
    }

    @Test
    @DisplayName("首尾全角空格 容忍 由服务层 trim")
    void shouldTolerateFullWidthSpaces() {
        assertValid("　小明　");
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
    @DisplayName("仅 1 字 拒绝过短")
    void shouldRejectTooShort() {
        assertRejected("a", RULE_MSG);
    }

    @Test
    @DisplayName("超过 16 字 拒绝过长")
    void shouldRejectTooLong() {
        assertRejected(StrUtil.repeat('a', 17), RULE_MSG);
    }

    @Test
    @DisplayName("含 emoji 拒绝")
    void shouldRejectEmoji() {
        assertRejected("小明😀", RULE_MSG);
    }

    @Test
    @DisplayName("含内部空格 拒绝")
    void shouldRejectInternalSpace() {
        assertRejected("小 明", RULE_MSG);
    }

    @Test
    @DisplayName("含间隔号· 拒绝")
    void shouldRejectMiddleDot() {
        assertRejected("阿·明", RULE_MSG);
    }

    @Test
    @DisplayName("含全角字符 拒绝")
    void shouldRejectFullWidthChar() {
        assertRejected("小明１２３", RULE_MSG);
    }

    @Test
    @DisplayName("下划线开头 拒绝")
    void shouldRejectLeadingUnderscore() {
        assertRejected("_小明", RULE_MSG);
    }

    @Test
    @DisplayName("下划线结尾 拒绝")
    void shouldRejectTrailingUnderscore() {
        assertRejected("小明_", RULE_MSG);
    }

    @Test
    @DisplayName("连续下划线 拒绝")
    void shouldRejectConsecutiveUnderscore() {
        assertRejected("小__明", RULE_MSG);
    }

    @Test
    @DisplayName("纯数字 拒绝")
    void shouldRejectAllDigits() {
        assertRejected("123456", RULE_MSG);
    }

    @Test
    @DisplayName("首尾空格包裹的下划线开头 拒绝")
    void shouldRejectLeadingUnderscoreWithSpace() {
        assertRejected(" _小明", RULE_MSG);
    }

    @Test
    @DisplayName("首尾空格包裹的下划线结尾 拒绝")
    void shouldRejectTrailingUnderscoreWithSpace() {
        assertRejected("小明_ ", RULE_MSG);
    }

    @Test
    @DisplayName("首尾空格包裹的纯数字 拒绝")
    void shouldRejectAllDigitsWithSpace() {
        assertRejected(" 123 ", RULE_MSG);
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
