package com.cartify.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
public class JwtTokens {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public JwtTokens(@Value("${cartify.jwt-secret}") String secret) {
        byte[] raw = Base64.getDecoder().decode(secret);
        if (raw.length < 32) throw new IllegalArgumentException("CARTIFY_JWT_SECRET needs at least 32 random bytes in Base64");
        SecretKey key = new SecretKeySpec(raw, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        var jwtDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("cartify"));
        decoder = jwtDecoder;
    }

    public JwtDecoder decoder() { return decoder; }

    public String issue(UUID account) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("cartify").subject(account.toString())
                .issuedAt(now).expiresAt(now.plus(Duration.ofHours(2))).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
