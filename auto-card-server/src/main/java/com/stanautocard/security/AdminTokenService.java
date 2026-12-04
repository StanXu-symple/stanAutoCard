package com.stanautocard.security;

import com.stanautocard.constant.SecurityConstants;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * 管理后台无状态紧凑访问令牌（HMAC-SHA256）签发与验签服务。
 * 绑定管理员 tokenVersion，管理员修改密码后历史已签发令牌立即全部失效。
 */
@Component
public class AdminTokenService {

    private final SecretKeySpec hmacKeySpec;

    /**
     * 构造令牌服务实例。
     *
     * @param cryptoService 主密钥派生服务
     */
    public AdminTokenService(SecretCryptoService cryptoService) {
        this.hmacKeySpec = new SecretKeySpec(cryptoService.getDerivedKeyBytes(), SecurityConstants.HMAC_SHA256);
    }

    /**
     * 令牌验签通过后的身份载荷记录。
     *
     * @param username        管理员账号
     * @param tokenVersion    签发时的密码版本号
     * @param expireEpochSecs 过期纪元秒数
     */
    public record VerifiedTokenClaims(
            String username,
            int tokenVersion,
            long expireEpochSecs
    ) {
    }

    /**
     * 为指定管理员签发访问令牌。
     *
     * @param username     管理员账号
     * @param tokenVersion 当前账户令牌版本号
     * @return 紧凑签名令牌字符串
     */
    public String issueToken(String username, int tokenVersion) {
        long expireAt = Instant.now().getEpochSecond() + SecurityConstants.TOKEN_TTL_SECONDS;
        String rawPayload = username
                + SecurityConstants.TOKEN_PAYLOAD_SEP + tokenVersion
                + SecurityConstants.TOKEN_PAYLOAD_SEP + expireAt;
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(rawPayload.getBytes(StandardCharsets.UTF_8));
        String signature = computeHmacBase64Url(encodedPayload);
        return encodedPayload + SecurityConstants.TOKEN_PART_DELIMITER + signature;
    }

    /**
     * 校验客户端携带的访问令牌签名与有效期。
     *
     * @param token 原始令牌字符串
     * @return 验签通过的声明载荷，若伪造或已过期则返回空
     */
    public Optional<VerifiedTokenClaims> verifyToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.trim().split(SecurityConstants.TOKEN_PART_SPLIT_REGEX);
        if (parts.length != 2) {
            return Optional.empty();
        }
        String encodedPayload = parts[0];
        String providedSig = parts[1];
        String expectedSig = computeHmacBase64Url(encodedPayload);

        // 常量时间字节比对，防御计时侧信道攻击
        if (!MessageDigest.isEqual(
                providedSig.getBytes(StandardCharsets.UTF_8),
                expectedSig.getBytes(StandardCharsets.UTF_8))) {
            return Optional.empty();
        }

        try {
            String decoded = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            String[] fields = decoded.split(SecurityConstants.TOKEN_PAYLOAD_SPLIT_REGEX);
            if (fields.length != 3) {
                return Optional.empty();
            }
            String username = fields[0];
            int version = Integer.parseInt(fields[1]);
            long expireAt = Long.parseLong(fields[2]);
            if (Instant.now().getEpochSecond() > expireAt) {
                return Optional.empty();
            }
            return Optional.of(new VerifiedTokenClaims(username, version, expireAt));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String computeHmacBase64Url(String data) {
        try {
            Mac mac = Mac.getInstance(SecurityConstants.HMAC_SHA256);
            mac.init(hmacKeySpec);
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(rawHmac);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
