package learning.boot.day54;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import javax.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

@Configuration @Profile("local")
public class FailureIdentityConfig implements WebMvcConfigurer {
    public static final String ATTRIBUTE = "learning.boot.day54.account";
    private final ObjectMapper json;
    public FailureIdentityConfig(ObjectMapper json) { this.json = json; }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String account = null;
                String token = request.getHeader("Authorization");
                // 本地固定账号状态，不能通过查询参数设置故障或启用账号。
                for (String name : Arrays.asList("normal", "empty", "error", "null", "invalid", "disabled")) {
                    if (("Bearer day54-" + name).equals(token)) { account = name; break; }
                }
                if (account == null || "disabled".equals(account)) {
                    response.setStatus(account == null ? 401 : 403);
                    if (account == null) { response.setHeader("WWW-Authenticate", "Bearer"); }
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getWriter(), Collections.singletonMap("code",
                            account == null ? "UNAUTHENTICATED" : "ACCOUNT_DISABLED"));
                    return false;
                }
                request.setAttribute(ATTRIBUTE, account);
                return true;
            }
        }).addPathPatterns("/api/day54/**");
    }
}
