package learning.boot.day54;

import java.util.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component @Profile("local")
public class DemoScopeProvider {
    public Set<Long> allowedIds(String account) {
        switch (account) {
            case "normal": return Collections.singleton(10001L);
            case "empty": return Collections.emptySet();
            case "error": throw new IllegalStateException("DAY54_PROVIDER_INTERNAL_FAILURE");
            case "null": return null;
            case "invalid": return new HashSet<>(Arrays.asList(10001L, null));
            default: throw new IllegalStateException("未知测试账号状态");
        }
    }
}
