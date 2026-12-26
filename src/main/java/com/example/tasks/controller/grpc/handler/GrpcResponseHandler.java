package com.example.tasks.controller.grpc.handler;

import com.example.tasks.exceptions.handler.GrpcExceptionHandler;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static com.example.tasks.util.Constants.Logs.GRPC_OPERATION_FAILED;

@Component
@RequiredArgsConstructor
@Slf4j
public class GrpcResponseHandler {

    private final GrpcExceptionHandler exceptionHandler;

    public <T> void execute(StreamObserver<T> responseObserver, GrpcOperation<T> operation) {
        try {
            T response = operation.execute();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error(GRPC_OPERATION_FAILED, e);

            responseObserver.onError(exceptionHandler.toStatusRuntimeException(e));
        }
    }

    @FunctionalInterface
    public interface GrpcOperation<T> {
        T execute();
    }
}
