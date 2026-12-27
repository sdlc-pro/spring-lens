package com.sdlcpro.springlens.autoconfigure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.transaction.TransactionInfoRestController;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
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
@ConditionalOnClass({TransactionInfoRestController.class})
class TransactionExecutionInfoHttpExposureConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean({TransactionInfoRepository.class, SqlExecutionInfoRepository.class})
    public TransactionInfoRestController transactionExecutionInfoRestController(
            TransactionInfoRepository transactionInfoRepository) {
        return new TransactionInfoRestController(transactionInfoRepository);
    }
}
