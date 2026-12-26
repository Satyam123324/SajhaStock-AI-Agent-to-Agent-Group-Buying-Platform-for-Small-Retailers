package com.sajhastock;

import com.sajhastock.service.AuthService;
import com.sajhastock.util.ApiException;
import com.sajhastock.enums.Role;
import com.sajhastock.dto.AuthDtos.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GoogleAuthTests {
    @Autowired AuthService auth;

    @Test void createsOneShopAndRecognizesReturningSubject() {
        var first = auth.google("sub1","owner@example.org","Owner",null,"Shop",12.0,77.0);
        var next = auth.google("sub1","owner@example.org","Owner",null,null,null,null);
        assertNotNull(first.user().shopId());
        assertEquals(first.user().id(), next.user().id());
    }

    @Test void requiresProofOfExistingAccount() {
        auth.register(new RegisterRequest("existing@example.org","password","Owner",null,Role.SHOP_OWNER,
                "Test shop",null,null,null,12.0,77.0,null,null));
        assertThrows(ApiException.class, () -> auth.google("sub2","existing@example.org","Owner",null,null,null,null));
    }
}
