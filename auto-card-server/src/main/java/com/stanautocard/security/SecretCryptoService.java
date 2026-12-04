package com.stanautocard.security;

import com.stanautocard.constant.ConfigKeyConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.constant.SecurityConstants;
import com.stanautocard.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 敏感配置字段 AES-256-GCM 对称认证加解密组件。
 * 用于加密落库各代充 Agent 模块的上游 API 密钥与异步回调验签密钥。
 */
@Component
public class SecretCryptoService {

    private final SecretKeySpec secretKeySpec;
    private final byte[] rawMasterKeyBytes;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 从环境变量或配置注入主密钥并派生固定 256 位 AES 密钥。
     *
     * @param masterSecret 原始主密钥字符串
     */
    public SecretCryptoService(@Value(ConfigKeyConstants.PROP_SECRET_KEY) String masterSecret) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance(SecurityConstants.DIGEST_SHA256);
            this.rawMasterKeyBytes = sha256.digest(masterSecret.getBytes(StandardCharsets.UTF_8));
            this.secretKeySpec = new SecretKeySpec(rawMasterKeyBytes, SecurityConstants.KEY_ALGORITHM_AES);
        } catch (Exception ex) {
            throw new IllegalStateException(MessageConstants.ERR_CRYPTO_OPERATION, ex);
        }
    }

    /**
     * 将明文加密为 Base64 编码的 IV+密文+GCM标签 组合串。
     *
     * @param plainText 明文字符串
     * @return Base64 密文（输入为空白时返回 null）
     */
    public String encrypt(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            return null;
        }
        try {
            byte[] iv = new byte[SecurityConstants.GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(SecurityConstants.CIPHER_AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, new GCMParameterSpec(SecurityConstants.GCM_TAG_LENGTH_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherBytes.length);
            buffer.put(iv);
            buffer.put(cipherBytes);
            return Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception ex) {
            throw new BusinessException(HttpHeaderConstants.CODE_INTERNAL_ERROR, MessageConstants.ERR_CRYPTO_OPERATION);
        }
    }

    /**
     * 解密 Base64 密文还原原始明文。
     *
     * @param cipherBase64 Base64 密文字符串
     * @return 明文字符串（密文为空时返回 null）
     */
    public String decrypt(String cipherBase64) {
        if (cipherBase64 == null || cipherBase64.isBlank()) {
            return null;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(cipherBase64);
            ByteBuffer buffer = ByteBuffer.wrap(combined);
            byte[] iv = new byte[SecurityConstants.GCM_IV_LENGTH_BYTES];
            buffer.get(iv);
            byte[] cipherBytes = new byte[buffer.remaining()];
            buffer.get(cipherBytes);

            Cipher cipher = Cipher.getInstance(SecurityConstants.CIPHER_AES_GCM);
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, new GCMParameterSpec(SecurityConstants.GCM_TAG_LENGTH_BITS, iv));
            byte[] plainBytes = cipher.doFinal(cipherBytes);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new BusinessException(HttpHeaderConstants.CODE_INTERNAL_ERROR, MessageConstants.ERR_CRYPTO_OPERATION);
        }
    }

    /**
     * 获取派生后的 256 位主密钥副本，供 HMAC 令牌签名组件复用。
     *
     * @return 32 字节密钥副本
     */
    public byte[] getDerivedKeyBytes() {
        return rawMasterKeyBytes.clone();
    }
}
