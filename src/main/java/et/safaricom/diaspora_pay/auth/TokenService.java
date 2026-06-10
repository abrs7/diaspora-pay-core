package et.safaricom.diaspora_pay.auth;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import et.safaricom.diaspora_pay.config.AppProperties;
import et.safaricom.diaspora_pay.user.AppUser;

@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final AppProperties.Jwt jwtProperties;

    public TokenService(JwtEncoder jwtEncoder, AppProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = properties.jwt();
    }

    public String issueAccessToken(AppUser user) {
        return issue(user, "access", jwtProperties.accessTokenTtl());
    }

    public String issueRefreshToken(AppUser user) {
        return issue(user, "refresh", jwtProperties.refreshTokenTtl());
    }

    private String issue(AppUser user, String tokenUse, java.time.Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(user.getId())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("phoneNumber", user.getPhoneNumber())
                .claim("token_use", tokenUse)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
