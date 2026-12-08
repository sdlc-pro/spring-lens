package com.sdlcpro.springlens.autoconfigure.jdbc.sql;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.jdbc.SqlExecutionInfoRestController;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Configuration(proxyBeanMethods = false)
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({SqlExecutionInfoRestController.class})
class SqlExecutionInfoHttpExposureConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(SqlExecutionInfoRepository.class)
    public SqlExecutionInfoRestController sqlExecutionInfoRestController(
            SqlExecutionInfoRepository sqlExecutionInfoRepository) {
        return new SqlExecutionInfoRestController(sqlExecutionInfoRepository);
    }
}
