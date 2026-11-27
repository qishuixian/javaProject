package learning.boot.day52;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile("local")
public class ScopeIdentityConfig implements WebMvcConfigurer {
    private final ObjectMapper json;
    public ScopeIdentityConfig(ObjectMapper json) { this.json = json; }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                ScopeIdentity actor = null;
                String credential = request.getHeader("Authorization");
                // 仅本地实验：角色只能来自服务端固定映射。
                if ("Bearer day52-alice".equals(credential)) { actor = new ScopeIdentity(10001L, false); }
                if ("Bearer day52-bob".equals(credential)) { actor = new ScopeIdentity(10002L, false); }
                if ("Bearer day52-admin".equals(credential)) { actor = new ScopeIdentity(0L, true); }
                if (actor == null) {
                    response.setStatus(401); response.setHeader("WWW-Authenticate", "Bearer");
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getWriter(), Collections.singletonMap("code", "UNAUTHENTICATED"));
                    return false;
                }
                request.setAttribute(ScopeIdentity.ATTRIBUTE, actor);
                return true;
            }
        }).addPathPatterns("/api/day52/**", "/api/day53/**", "/api/day55/**");
    }
}
