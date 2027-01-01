package com.sdlcpro.springlens.autoconfigure.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.http.HttpEndpointInfoRestController;
import com.sdlcpro.springlens.repository.http.HttpEndpointInfoRepository;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;

@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({
        HttpEndpointInfoRestController.class
})
public class HttpEndpointInfoHttpExposureConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public HttpEndpointInfoRestController endpointInfoRestController(HttpEndpointInfoRepository httpEndpointInfoRepository) {
        return new HttpEndpointInfoRestController(httpEndpointInfoRepository);
    }
}
