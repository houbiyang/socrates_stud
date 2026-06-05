package com.zhixueban.socrates.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.zhixueban.socrates.config.JwtProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Date;

/**
 * JWT 令牌工具类。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class JwtTokenProvider {

    /**
     * 学生编号声明字段。
     */
    private static final String STUDENT_ID_CLAIM = "studentId";

    /**
     * JWT 配置。
     */
    private final JwtProperties jwtProperties;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    /**
     * 生成学生令牌。
     *
     * @param studentId 学生编号
     * @return JWT 令牌
     */
    public String generateStudentToken(Long studentId) {
        Instant now = Instant.now();
        Instant expireAt = now.plusSeconds(jwtProperties.getExpireSeconds());
        return JWT.create()
                .withIssuer(jwtProperties.getIssuer())
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expireAt))
                .withClaim(STUDENT_ID_CLAIM, studentId)
                .sign(buildAlgorithm());
    }

    /**
     * 校验并解析令牌。
     *
     * @param token JWT 令牌
     * @return 解析结果
     */
    public DecodedJWT verifyToken(String token) {
        JWTVerifier verifier = JWT.require(buildAlgorithm())
                .withIssuer(jwtProperties.getIssuer())
                .build();
        return verifier.verify(token);
    }

    /**
     * 获取学生编号。
     *
     * @param decodedJwt 已解析令牌
     * @return 学生编号
     */
    public Long getStudentId(DecodedJWT decodedJwt) {
        return decodedJwt.getClaim(STUDENT_ID_CLAIM).asLong();
    }

    /**
     * 构建签名算法。
     *
     * @return 签名算法
     */
    private Algorithm buildAlgorithm() {
        return Algorithm.HMAC256(jwtProperties.getSecret());
    }
}
