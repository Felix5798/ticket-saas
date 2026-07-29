package org.example.config;

import org.example.entity.UserEntity;
import org.example.repository.UserRepository;
import org.example.service.AuthService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DemoUserInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AuthService authService;

    public DemoUserInitializer(UserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        // 租户=卖家公司，与现有 merchant_id 对齐：2001 优衣仓 / 2002 潮流服饰
        save("boss@youyicang.com", "123456", 2001L, "优衣仓商户", "MAIN", "优衣仓-主账号");
        save("staff@youyicang.com", "123456", 2001L, "优衣仓商户", "SUB", "优衣仓-客服小王");
        save("boss@chaoliu.com", "123456", 2002L, "潮流服饰商户", "MAIN", "潮流服饰-主账号");
        save("staff@chaoliu.com", "123456", 2002L, "潮流服饰商户", "SUB", "潮流服饰-客服小李");
        System.out.println("[info] demo users initialized, default password=123456");
    }

    private void save(String email, String password, Long tenantId, String tenantName,
                      String accountType, String displayName) {
        UserEntity user = new UserEntity();
        user.setEmail(email.toLowerCase());
        user.setPasswordHash(authService.encodePassword(password));
        user.setTenantId(tenantId);
        user.setTenantName(tenantName);
        user.setAccountType(accountType);
        user.setDisplayName(displayName);
        user.setStatus("ACTIVE");
        userRepository.save(user);
    }
}
