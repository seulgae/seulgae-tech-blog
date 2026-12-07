package com.seulgae.techblog.member.command;

import com.seulgae.techblog.member.service.MemberService;
import java.io.Console;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 관리자(등급 3·ACTIVE) 계정을 만들거나 갱신하는 명령이다. 비밀번호는 콘솔에서 입력받아 기록에 남기지 않는다.
 * 실행: java -jar techblog.jar --spring.profiles.active=prod,create-admin --admin.username=seulgae
 * --admin.email=me@example.com --admin.name=슬개
 *
 * @author seulgae
 * @version 1.0, member 패키지로 이동, 이메일·이름 인자 추가
 * @see MemberService
 */
@Component
@Profile("create-admin")
public class AdminAccountCommand implements ApplicationRunner {

    private final MemberService memberService;
    private final ConfigurableApplicationContext context;

    /**
     * 의존성을 받아 명령을 만든다.
     *
     * @param memberService 회원 서비스
     * @param context 실행 후 닫을 애플리케이션 컨텍스트
     */
    public AdminAccountCommand(MemberService memberService, ConfigurableApplicationContext context) {
        this.memberService = memberService;
        this.context = context;
    }

    /** {@inheritDoc} */
    @Override
    public void run(ApplicationArguments args) {
        String username = single(args, "admin.username", true);
        String email = single(args, "admin.email", false);
        String name = single(args, "admin.name", false);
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
            boolean created = memberService.createOrResetAdmin(username, email, name, new String(first));
            System.out.println(created ? "관리자 계정을 만들었습니다." : "관리자 계정을 갱신했습니다.");
        } finally {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
        context.close();
    }

    private static String single(ApplicationArguments args, String option, boolean required) {
        List<String> values = args.getOptionValues(option);
        if (values == null) {
            if (required) {
                throw new IllegalArgumentException("--" + option + "=<값> 을 한 번 지정하세요.");
            }
            return null;
        }
        if (values.size() != 1) {
            throw new IllegalArgumentException("--" + option + " 은 한 번만 지정하세요.");
        }
        return values.get(0);
    }
}
