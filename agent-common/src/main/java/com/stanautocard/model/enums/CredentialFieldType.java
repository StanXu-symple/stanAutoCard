package com.stanautocard.model.enums;

/**
 * 代充步骤二动态表单凭据字段输入类型枚举。
 * 供前端工作台根据不同 Agent 模块声明动态渲染表单控件。
 */
public enum CredentialFieldType {

    /**
     * 单行文本输入框（如备注账号、邮箱标识）。
     */
    TEXT("单行文本"),

    /**
     * 多行等宽大文本输入框（如取号页面返回的整段 Token 或 Session JSON）。
     */
    TEXTAREA("多行凭据框"),

    /**
     * 密码掩码输入框（敏感临时口令）。
     */
    PASSWORD("掩码输入"),

    /**
     * 下拉单选框（如地区或订阅周期偏好）。
     */
    SELECT("下拉选择");

    /**
     * 字段类型中文标签。
     */
    private final String label;

    CredentialFieldType(String label) {
        this.label = label;
    }

    /**
     * 获取字段类型中文标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
