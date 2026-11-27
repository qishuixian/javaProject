package learning.boot.day51;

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
public class LocalIdentityConfig implements WebMvcConfigurer {
    private final ObjectMapper json;
    public LocalIdentityConfig(ObjectMapper json) { this.json = json; }

    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws Exception {
                String authorization = request.getHeader("Authorization");
                Long teacherId = null;
                // 公开的本地实验凭据，仅用于测试，不是生产登录方案。
                if ("Bearer day51-alice".equals(authorization)) { teacherId = 10001L; }
                if ("Bearer day51-bob".equals(authorization)) { teacherId = 10002L; }
                if (teacherId == null) {
                    response.setStatus(401);
                    response.setHeader("WWW-Authenticate", "Bearer");
                    response.setContentType("application/json;charset=UTF-8");
                    json.writeValue(response.getWriter(), Collections.singletonMap("code", "UNAUTHENTICATED"));
                    return false;
                }
                request.setAttribute(LessonIdentity.ATTRIBUTE, new LessonIdentity(teacherId));
                return true;
            }
        }).addPathPatterns("/api/day51/**");
    }
}
