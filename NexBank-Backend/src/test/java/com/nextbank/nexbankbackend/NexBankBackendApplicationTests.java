package com.nextbank.nexbankbackend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NexBankBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
