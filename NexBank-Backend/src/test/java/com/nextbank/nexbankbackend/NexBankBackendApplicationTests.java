package com.nextbank.nexbankbackend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "jwt.secret=test-secret-at-least-32-bytes-long-0123456789",
        "cards.encryption-key=${CARDS_ENCRYPTION_KEY}",
        "cards.hmac-key=${CARDS_HMAC_KEY}"
})
class NexBankBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
