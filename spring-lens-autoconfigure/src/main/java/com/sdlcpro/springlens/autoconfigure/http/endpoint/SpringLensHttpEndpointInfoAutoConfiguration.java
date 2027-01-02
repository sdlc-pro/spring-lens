package com.sdlcpro.springlens.autoconfigure.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Role;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.HandlerMapping;

@AutoConfiguration
@SpringLensInternalComponent
@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
@ConditionalOnClass({DispatcherServlet.class, HandlerMapping.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(SpringLensHttpEndpointProperties.class)
@ConditionalOnProperty(
        prefix = "spring.lens.http.endpoint",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
@Import({
        HttpEndpointInfoCollectorConfiguration.class,
        HttpEndpointInfoStorageConfiguration.class,
        HttpEndpointInfoHttpExposureConfiguration.class
})
public class SpringLensHttpEndpointInfoAutoConfiguration {

}
