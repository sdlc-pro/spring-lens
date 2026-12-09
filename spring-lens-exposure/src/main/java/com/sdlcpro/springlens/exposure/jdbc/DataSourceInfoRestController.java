package com.sdlcpro.springlens.exposure.jdbc;

import com.sdlcpro.springlens.annotation.SpringLensEndpoint;
import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.ApiResponseHandler;
import com.sdlcpro.springlens.exposure.SpringLensMediaType;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.Sort;
import com.sdlcpro.springlens.repository.jdbc.DataSourceInfoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@SpringLensEndpoint
@SpringLensInternalComponent
@RequestMapping("/spring-lens/api/jdbc/data-sources")
public class DataSourceInfoRestController {
    private static final int CONNECTION_POOL_SNAPSHOT_MAX_PAGE_SIZE = 500;

    private final DataSourceInfoRepository dataSourceInfoRepository;

    public DataSourceInfoRestController(DataSourceInfoRepository dataSourceInfoRepository) {
        this.dataSourceInfoRepository = dataSourceInfoRepository;
    }

    @GetMapping(produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getDataSources() {
        return ApiResponseHandler.handle(this.dataSourceInfoRepository::findAll);
    }

    @GetMapping(
            value = "/{dataSourceId}/connection-pool-snapshot",
            produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE
    )
    public ResponseEntity<?> getConnectionPoolSnapshot(
            @PathVariable("dataSourceId") String dataSourceId,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "100") int pageSize) {
        var pageRequest = new PageRequest(
                Math.max(pageNumber, 0),
                Math.min(pageSize, CONNECTION_POOL_SNAPSHOT_MAX_PAGE_SIZE), Sort.unsorted()
        );

        return ApiResponseHandler.handle(
                () -> this.dataSourceInfoRepository.findConnectionPoolSnapshot(dataSourceId, pageRequest)
        );
    }
}
