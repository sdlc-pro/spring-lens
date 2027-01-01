package com.sdlcpro.springlens.exposure.http;

import com.sdlcpro.springlens.annotation.SpringLensEndpoint;
import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.ApiResponseHandler;
import com.sdlcpro.springlens.exposure.SpringLensMediaType;
import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.Sort;
import com.sdlcpro.springlens.repository.http.HttpEndpointInfoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.sdlcpro.springlens.query.Filters.*;

@RestController
@SpringLensEndpoint
@SpringLensInternalComponent
@RequestMapping("/spring-lens/api/http/endpoints")
public class HttpEndpointInfoRestController {
    private static final int MAX_PAGE_SIZE = 1000;

    private final HttpEndpointInfoRepository httpEndpointInfoRepository;

    public HttpEndpointInfoRestController(HttpEndpointInfoRepository httpEndpointInfoRepository) {
        this.httpEndpointInfoRepository = httpEndpointInfoRepository;
    }

    @GetMapping(produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getHttpEndpointInfo(
            @RequestParam(value = "httpMethod", required = false) String httpMethod,
            @RequestParam(value = "handlerType", required = false) String handlerType,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "sortBy", required = false, defaultValue = "id") String sortBy,
            @RequestParam(value = "sortDir", required = false, defaultValue = "ASC") String sortDir
    ) {
        var sort = Sort.by(sortBy, sortDir);
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), sort);

        return ApiResponseHandler.handle(() -> {
            var filter = and(
                    containsIfPresent("httpMethods", httpMethod, HttpRequestMethod::valueOf),
                    eqIfPresent("handlerType", handlerType, HandlerType::valueOf),
                    orIfPresent(
                            search,
                            containsIgnoreCaseIfPresent("path", search),
                            containsIgnoreCaseIfPresent("handlerClassName", search),
                            containsIgnoreCaseIfPresent("handlerMethodName", search)
                    )
            );

            return this.httpEndpointInfoRepository.findAll(filter, pageRequest);
        });
    }

    @GetMapping(value = "/{id}", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getHttpEndpointInfo(@PathVariable("id") Integer id) {
        return ApiResponseHandler.handle(
                () -> this.httpEndpointInfoRepository.findById(id),
                "No Http Endpoint Info found by id: %d".formatted(id)
        );
    }
}
