package com.sdlcpro.springlens.autoconfigure.http.endpoint;


import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.repository.http.HttpEndpointInfoRepository;
import com.sdlcpro.springlens.storage.http.endpoint.HttpEndpointInfoPersistenceHandler;
import com.sdlcpro.springlens.storage.http.endpoint.InMemoryHttpEndpointInfoRepository;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass({InMemoryHttpEndpointInfoRepository.class})
class HttpEndpointInfoStorageConfiguration {

    @Bean("springLensInMemoryEndpointInfoRepository")
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnMissingBean(HttpEndpointInfoRepository.class)
    public HttpEndpointInfoRepository inMemoryEndpointInfoRepository() {
        return new InMemoryHttpEndpointInfoRepository();
    }

    @Bean("springLensEndpointInfoPersistenceHandler")
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    @ConditionalOnBean(HttpEndpointInfoRepository.class)
    public HttpEndpointInfoPersistenceHandler endpointInfoPersistenceHandler(HttpEndpointInfoRepository httpEndpointInfoRepository) {
        return new HttpEndpointInfoPersistenceHandler(httpEndpointInfoRepository);
    }
}
