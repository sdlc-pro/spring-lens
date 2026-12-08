package com.sdlcpro.springlens.autoconfigure.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.jdbc.sql.SqlExecutionInfoCollector;
import com.sdlcpro.springlens.listener.jdbc.SqlExecutionInfoCollectListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
public class SqlExecutionInfoCollectorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(SqlExecutionInfoCollector.class)
    public SqlExecutionInfoCollector sqlQueryExecutionInfoCollector(
            ObjectProvider<SqlExecutionInfoCollectListener> sqlExecutionInfoCollectListenerProvider) {
        return new SqlExecutionInfoCollector(sqlExecutionInfoCollectListenerProvider);
    }
}
