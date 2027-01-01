package com.sdlcpro.springlens.autoconfigure.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.http.endpoint.CompositeHttpHttpEndpointInfoCollector;
import com.sdlcpro.springlens.insight.http.endpoint.HttpEndpointInfoCollectorSettings;
import com.sdlcpro.springlens.listener.http.endpoint.HttpEndpointInfoCollectionListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SpringLensHttpEndpointProperties.class)
class HttpEndpointInfoCollectorConfiguration {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    public CompositeHttpHttpEndpointInfoCollector simpleEndpointInfoCollector(
            SpringLensHttpEndpointProperties properties,
            List<HandlerMapping> handlerMappings,
            ObjectProvider<HttpEndpointInfoCollectionListener> endpointInfoListenerProvider) {

        var exclude = properties.getExclude();

        var settings = new HttpEndpointInfoCollectorSettings(
                properties.getInclude().isToolInternal(),
                exclude.getUriPatterns(),
                exclude.getMethods(),
                exclude.getHandlerTypes()
        );

        return new CompositeHttpHttpEndpointInfoCollector(settings, handlerMappings, endpointInfoListenerProvider);
    }
}
