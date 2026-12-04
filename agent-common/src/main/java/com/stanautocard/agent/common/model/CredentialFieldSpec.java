package com.stanautocard.agent.common.model;

import com.stanautocard.model.enums.CredentialFieldType;

/**
 * 代充步骤二动态表单凭据字段规格定义。
 * 由各具体 Agent 模块声明自身所需的账号或授权凭据输入项。
 *
 * @param fieldKey    提交参数键名
 * @param label       前端表单展示中文标题
 * @param fieldType   控件渲染类型
 * @param required    是否必填
 * @param placeholder 输入框占位提示
 * @param helperText  输入框下方辅助安全说明
 * @param monospace   是否使用等宽字体展示输入内容
 */
public record CredentialFieldSpec(
        String fieldKey,
        String label,
        CredentialFieldType fieldType,
        boolean required,
        String placeholder,
        String helperText,
        boolean monospace
) {
}
