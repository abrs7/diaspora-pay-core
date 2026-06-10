package et.safaricom.diaspora_pay.auth;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import et.safaricom.diaspora_pay.user.AppUser;
import et.safaricom.diaspora_pay.user.AppUserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/auth/otp")
public class AuthController {

    public record OtpRequest(
            @NotBlank @Pattern(regexp = "\\+?[0-9]{9,15}", message = "must be a valid phone number") String phoneNumber) {
    }

    public record OtpVerifyRequest(
            @NotBlank @Pattern(regexp = "\\+?[0-9]{9,15}", message = "must be a valid phone number") String phoneNumber,
            @NotBlank String code) {
    }

    public record TokenResponse(String accessToken, String refreshToken, boolean isNewUser) {
    }

    private final OtpService otpService;
    private final TokenService tokenService;
    private final AppUserRepository userRepository;

    public AuthController(OtpService otpService, TokenService tokenService, AppUserRepository userRepository) {
        this.otpService = otpService;
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    /**
     * Doubles as signup and login: no typed password, accessible for blind
     * users. The OTP is delivered audibly (mocked in the demo, see OtpService).
     */
    @PostMapping("/request")
    public ResponseEntity<Map<String, Object>> requestOtp(@Valid @RequestBody OtpRequest request) {
        otpService.requestOtp(normalize(request.phoneNumber()));
        return ResponseEntity.ok(Map.of("message", "OTP sent"));
    }

    @PostMapping("/verify")
    @Transactional
    public TokenResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        String phoneNumber = normalize(request.phoneNumber());
        otpService.verifyOtp(phoneNumber, request.code());

        boolean[] isNewUser = {false};
        AppUser user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseGet(() -> {
                    isNewUser[0] = true;
                    return userRepository.save(AppUser.create(phoneNumber));
                });

        return new TokenResponse(
                tokenService.issueAccessToken(user),
                tokenService.issueRefreshToken(user),
                isNewUser[0]);
    }

    private String normalize(String phoneNumber) {
        return phoneNumber.replaceAll("\\s+", "");
    }
}
