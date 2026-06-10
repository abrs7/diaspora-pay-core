package et.safaricom.diaspora_pay.user;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "app_users")
@Getter
@Setter
@NoArgsConstructor
public class AppUser {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true)
    private String phoneNumber;

    @Column(nullable = false)
    private Instant createdAt;

    public static AppUser create(String phoneNumber) {
        AppUser user = new AppUser();
        user.id = UUID.randomUUID().toString();
        user.phoneNumber = phoneNumber;
        user.createdAt = Instant.now();
        return user;
    }
}
