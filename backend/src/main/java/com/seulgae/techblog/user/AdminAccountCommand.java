package com.seulgae.techblog.user;

import java.io.Console;
import java.util.Arrays;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 관리자 계정 생성 명령입니다. 비밀번호는 콘솔에서 입력받아 기록에 남기지 않습니다.
 * 실행: java -jar techblog.jar --spring.profiles.active=prod,create-admin --admin.username=seulgae
 * @author seulgae
 * @version 1.0, 관리자 계정 생성 명령
 */
@Component
@Profile("create-admin")
public class AdminAccountCommand implements ApplicationRunner {

    private final AdminAccountService adminAccountService;
    private final ConfigurableApplicationContext context;

    public AdminAccountCommand(AdminAccountService adminAccountService, ConfigurableApplicationContext context) {
        this.adminAccountService = adminAccountService;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) {
        var names = args.getOptionValues("admin.username");
        if (names == null || names.size() != 1) {
            throw new IllegalArgumentException("--admin.username=<계정 이름> 을 한 번 지정하세요.");
        }
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("비밀번호 입력을 위해 대화형 터미널(docker run -it)에서 실행하세요.");
        }
        char[] first = console.readPassword("새 비밀번호: ");
        char[] second = console.readPassword("비밀번호 확인: ");
        try {
            if (!Arrays.equals(first, second)) {
                throw new IllegalArgumentException("두 비밀번호가 다릅니다.");
            }
            boolean created = adminAccountService.createOrResetAdmin(names.get(0), new String(first));
            System.out.println(created ? "관리자 계정을 만들었습니다." : "관리자 비밀번호를 바꿨습니다.");
        } finally {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
        context.close();
    }
}
