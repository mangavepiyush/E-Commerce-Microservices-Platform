package com.piyushmangave.emailservice.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RetryDto {
    private String originalMessage;
    private Integer retryCount;
    private Long timestamp;
}
