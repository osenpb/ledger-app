package com.osen.ledger.infrastructure.web;

import com.osen.ledger.domain.exception.ConflictException;
import com.osen.ledger.domain.exception.InsufficientFundsException;
import com.osen.ledger.domain.exception.InvalidEntryException;
import com.osen.ledger.domain.exception.LedgerException;
import com.osen.ledger.domain.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(LedgerException.class)
    public ProblemDetail handle(LedgerException error) {
        HttpStatus status =
                switch (error) {
                    case InvalidEntryException invalid -> HttpStatus.UNPROCESSABLE_CONTENT;
                    case InsufficientFundsException insufficient -> HttpStatus.UNPROCESSABLE_CONTENT;
                    case NotFoundException notFound -> HttpStatus.NOT_FOUND;
                    case ConflictException conflict -> HttpStatus.CONFLICT;
                };
        return ProblemDetail.forStatusAndDetail(status, error.getMessage());
    }
}
