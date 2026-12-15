package com.sdlcpro.springlens.insight.transaction;

import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.model.transaction.TransactionExecutionStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.UncategorizedDataAccessException;
import org.springframework.transaction.*;
import org.springframework.transaction.support.DefaultTransactionStatus;

final class TransactionManagerInterceptor implements PlatformTransactionManager {
    private final PlatformTransactionManager transactionManager;
    private final ObjectProvider<TransactionPhaseListener> transactionPhoneListenerProvider;

    public TransactionManagerInterceptor(
            PlatformTransactionManager transactionManager,
            ObjectProvider<TransactionPhaseListener> transactionPhoneListenerProvider) {
        this.transactionManager = transactionManager;
        this.transactionPhoneListenerProvider = transactionPhoneListenerProvider;
    }

    @Override
    public TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException {
        this.awareBeforeBegin(definition);
        try {
            var transactionStatus = this.transactionManager.getTransaction(definition);
            this.awareAfterBegin(null);
            return transactionStatus;
        } catch (Throwable throwable) {
            this.awareAfterBegin(throwable);
            throw throwable;
        }
    }

    @Override
    public void commit(TransactionStatus status) throws TransactionException {
        try {
            this.transactionManager.commit(status);
            DefaultTransactionStatus defStatus = (DefaultTransactionStatus) status;
            this.awareAfterComplete(
                    defStatus.isLocalRollbackOnly()
                            ? TransactionExecutionStatus.ROLLED_BACK
                            : TransactionExecutionStatus.COMMITTED,
                    null
            );
        } catch (UnexpectedRollbackException exception) {
            this.awareAfterComplete(TransactionExecutionStatus.ROLLED_BACK, exception);
            throw exception;
        } catch (TransactionException | UncategorizedDataAccessException exception) {
            this.awareAfterComplete(TransactionExecutionStatus.ERRORED, exception);
            throw exception;
        } catch (RuntimeException | Error e) {
            this.awareAfterComplete(TransactionExecutionStatus.ROLLED_BACK, e);
            throw e;
        } catch (Throwable throwable) {
            this.awareAfterComplete(TransactionExecutionStatus.ERRORED, throwable);
            throw throwable;
        }
    }

    @Override
    public void rollback(TransactionStatus status) throws TransactionException {
        try {
            this.transactionManager.rollback(status);
            this.awareAfterComplete(TransactionExecutionStatus.ROLLED_BACK, null);
        } catch (Throwable throwable) {
            this.awareAfterComplete(TransactionExecutionStatus.ERRORED, throwable);
            throw throwable;
        }
    }

    private void awareBeforeBegin(TransactionDefinition definition) {
        SafeListenerInvoker.orderedInvoke(
                this.transactionPhoneListenerProvider,
                definition,
                TransactionPhaseListener::beforeBegin
        );
    }

    private void awareAfterBegin(Throwable throwable) {
        SafeListenerInvoker.orderedInvoke(
                this.transactionPhoneListenerProvider,
                throwable,
                TransactionPhaseListener::afterBegin
        );
    }

    private void awareAfterComplete(TransactionExecutionStatus status, Throwable throwable) {
        SafeListenerInvoker.orderedInvoke(
                this.transactionPhoneListenerProvider,
                status,
                throwable,
                TransactionPhaseListener::afterComplete
        );
    }
}
