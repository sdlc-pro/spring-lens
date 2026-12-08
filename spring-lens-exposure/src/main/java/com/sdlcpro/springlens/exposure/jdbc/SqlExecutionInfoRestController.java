package com.sdlcpro.springlens.exposure.jdbc;

import com.sdlcpro.springlens.annotation.SpringLensEndpoint;
import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.ApiResponseHandler;
import com.sdlcpro.springlens.exposure.SpringLensMediaType;
import com.sdlcpro.springlens.model.jdbc.sql.SqlCategory;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionStatus;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionType;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.Sort;
import com.sdlcpro.springlens.repository.jdbc.SqlExecutionInfoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.sdlcpro.springlens.query.Filters.*;

@RestController
@SpringLensEndpoint
@SpringLensInternalComponent
@RequestMapping("/spring-lens/api/jdbc/sql-executions")
public class SqlExecutionInfoRestController {
    private static final int MAX_PAGE_SIZE = 500;

    private final SqlExecutionInfoRepository sqlExecutionInfoRepository;

    public SqlExecutionInfoRestController(SqlExecutionInfoRepository sqlExecutionInfoRepository) {
        this.sqlExecutionInfoRepository = sqlExecutionInfoRepository;
    }

    @GetMapping(produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getSqlExecutions(
            @RequestParam(value = "executionType", required = false) String executionType,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "sortDir", required = false, defaultValue = "ASC") String sortDir) {
        var sort = sortBy == null ? Sort.unsorted() : Sort.by(sortBy, sortDir);
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), sort);

        return ApiResponseHandler.handle(() -> {
            var filter = and(
                    eqIfPresent("executionType", executionType, SqlExecutionType::valueOf),
                    eqIfPresent("status", status, SqlExecutionStatus::valueOf),
                    containsIgnoreCaseIfPresent("statements.category", category, SqlCategory::valueOf),
                    orIfPresent(
                            search,
                            containsIgnoreCaseIfPresent("executionId", search),
                            containsIgnoreCaseIfPresent("dataSourceId", search),
                            containsIgnoreCaseIfPresent("statements.sql", search),
                            containsIgnoreCaseIfPresent("executedThread", search)
                    )
            );

            return this.sqlExecutionInfoRepository.findAll(filter, pageRequest);
        });
    }

    @GetMapping(value = "/{executionId}", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getSqlExecution(@PathVariable("executionId") String executionId) {
        return ApiResponseHandler.handle(
                () -> this.sqlExecutionInfoRepository.findById(executionId),
                "No SQL execution info found by sql executionId: '%s'".formatted(executionId)
        );
    }

    @GetMapping(value = "/summary", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getSqlExecutionSummary() {
        return ApiResponseHandler.handle(
                this.sqlExecutionInfoRepository::getSqlExecutionSummary
        );
    }
}
