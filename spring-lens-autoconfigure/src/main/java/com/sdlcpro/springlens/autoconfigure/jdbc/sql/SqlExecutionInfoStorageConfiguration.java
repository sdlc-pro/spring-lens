package com.sdlcpro.springlens.autoconfigure.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import com.sdlcpro.springlens.storage.jdbc.sql.InMemorySqlExecutionInfoRepository;
import com.sdlcpro.springlens.storage.jdbc.sql.SqlExecutionInfoPersistenceHandler;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@ConditionalOnClass({InMemorySqlExecutionInfoRepository.class})
public class SqlExecutionInfoStorageConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(SqlExecutionInfoRepository.class)
    public SqlExecutionInfoRepository inMemorySqlExecutionInfoRepository(SpringLensJdbcSqlProperties properties) {
        return new InMemorySqlExecutionInfoRepository(properties.getMaxEntries());
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(SqlExecutionInfoRepository.class)
    @ConditionalOnMissingBean(SqlExecutionInfoPersistenceHandler.class)
    public SqlExecutionInfoPersistenceHandler sqlExecutionInfoPersistenceHandler(
            SqlExecutionInfoRepository sqlExecutionInfoRepository) {
        return new SqlExecutionInfoPersistenceHandler(sqlExecutionInfoRepository);
    }
}
