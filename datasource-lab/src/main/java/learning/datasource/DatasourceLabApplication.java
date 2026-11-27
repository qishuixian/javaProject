package learning.datasource;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
public class DatasourceLabApplication {
    @Bean
    ApplicationRunner initialize(DataSource datasource) {
        return args -> {
            DynamicRoutingDataSource routing = (DynamicRoutingDataSource) datasource;
            for (String name : new String[]{"master", "archive"}) {
                JdbcTemplate jdbc = new JdbcTemplate(routing.getDataSource(name));
                jdbc.execute("CREATE TABLE marker(id INT PRIMARY KEY, label VARCHAR(20))");
                jdbc.update("INSERT INTO marker VALUES(1, ?)", name);
            }
        };
    }

    public static void main(String[] args) {
        try (ConfigurableApplicationContext context = SpringApplication.run(DatasourceLabApplication.class, args)) {
            RoutingService routing = context.getBean(RoutingService.class);
            ArchiveService archive = context.getBean(ArchiveService.class);
            System.out.println("Day49 默认库：" + routing.primary());
            System.out.println("Day49 跨Bean切库：" + routing.crossCall());
            System.out.println("Day49 同类调用：" + archive.selfCall());
            System.out.println("Day49 外层事务已绑定：" + routing.alreadyBound());
            System.out.println("Day49 新事务切库：" + routing.separateTransaction());
        }
    }
}
