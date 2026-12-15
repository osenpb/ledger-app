package com.osen.ledger.infrastructure.web;

import com.osen.ledger.domain.ConflictException;
import com.osen.ledger.domain.InsufficientFundsException;
import com.osen.ledger.domain.InvalidEntryException;
import com.osen.ledger.domain.LedgerException;
import com.osen.ledger.domain.NotFoundException;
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
