package com.sdlcpro.springlens.autoconfigure.jdbc.datasource;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.jdbc.DataSourceInfoRestController;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;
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
@ConditionalOnClass({DataSourceInfoRestController.class})
class DataSourceInfoHttpExposureConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(DataSourceInfoRepository.class)
    public DataSourceInfoRestController dataSourceInfoRestController(
            DataSourceInfoRepository dataSourceInfoRepository) {
        return new DataSourceInfoRestController(dataSourceInfoRepository);
    }
}
