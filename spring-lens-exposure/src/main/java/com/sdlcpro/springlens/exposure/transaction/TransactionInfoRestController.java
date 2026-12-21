package com.sdlcpro.springlens.exposure.transaction;

import com.sdlcpro.springlens.annotation.SpringLensEndpoint;
import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.exposure.ApiResponseHandler;
import com.sdlcpro.springlens.exposure.SpringLensMediaType;
import com.sdlcpro.springlens.model.transaction.IsolationLevel;
import com.sdlcpro.springlens.model.transaction.PropagationBehavior;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionStatus;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.Sort;
import com.sdlcpro.springlens.repository.transaction.TransactionInfoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.sdlcpro.springlens.query.Filters.*;

@RestController
@SpringLensEndpoint
@SpringLensInternalComponent
@RequestMapping("/spring-lens/api/transactions")
public class TransactionInfoRestController {
    private static final int MAX_PAGE_SIZE = 500;

    private final TransactionInfoRepository transactionInfoRepository;

    public TransactionInfoRestController(TransactionInfoRepository transactionInfoRepository) {
        this.transactionInfoRepository = transactionInfoRepository;
    }

    @GetMapping(produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getTransactionInfos(
            @RequestParam(value = "propagation", required = false) String propagation,
            @RequestParam(value = "isolation", required = false) String isolation,
            @RequestParam(value = "readOnly", required = false) Boolean readOnly,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "sortDir", required = false, defaultValue = "ASC") String sortDir) {
        var sort = sortBy == null ? Sort.unsorted() : Sort.by(sortBy, sortDir);
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), sort);

        return ApiResponseHandler.handle(() -> {
            var filter = and(
                    eqIfPresent("propagation", propagation, PropagationBehavior::valueOf),
                    eqIfPresent("isolation", isolation, IsolationLevel::valueOf),
                    eqIfPresent("readOnly", readOnly),
                    eqIfPresent("status", status, TransactionExecutionStatus::valueOf),
                    orIfPresent(
                            search,
                            containsIgnoreCaseIfPresent("id", search),
                            containsIgnoreCaseIfPresent("transactionName", search),
                            containsIgnoreCaseIfPresent("executedThread", search)));

            return this.transactionInfoRepository.findAll(filter, pageRequest);
        });
    }

    @GetMapping(value = "/{id}", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getTransactionInfo(@PathVariable("id") String id) {
        return ApiResponseHandler.handle(
                () -> this.transactionInfoRepository.findById(id),
                "No transaction info found by id: '%s'".formatted(id)
        );
    }

    @GetMapping(value = "/{parentId}/children", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getChildrenTransactionInfos(
            @PathVariable("parentId") String parentId,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), Sort.unsorted());
        return ApiResponseHandler.handle(() -> this.transactionInfoRepository.findChildTransactionInfos(parentId, pageRequest));
    }

    @GetMapping(value = "{id}/sql", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getSqlExecutionInfos(
            @PathVariable("id") String id,
            @RequestParam(value = "postTransaction", defaultValue = "false") boolean postTransaction,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), Sort.unsorted());
        return ApiResponseHandler.handle(() -> this.transactionInfoRepository.findSqlExecutionInfos(id, postTransaction, pageRequest));
    }

    @GetMapping(value = "{transactionInfoId}/events", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getTransactionExecutionEvents(
            @PathVariable("transactionInfoId") String transactionInfoId,
            @RequestParam(value = "pageNumber", defaultValue = "0") int pageNumber,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        var pageRequest = new PageRequest(Math.max(pageNumber, 0), Math.min(pageSize, MAX_PAGE_SIZE), Sort.unsorted());
        return ApiResponseHandler.handle(() -> this.transactionInfoRepository.findTransactionExecutionEvents(transactionInfoId, pageRequest));
    }

    @GetMapping(value = "/summary", produces = SpringLensMediaType.APPLICATION_SPRING_LENS_JSON_VALUE)
    public ResponseEntity<?> getTransactionSummary() {
        return ApiResponseHandler.handle(this.transactionInfoRepository::getTransactionSummary);
    }
}
